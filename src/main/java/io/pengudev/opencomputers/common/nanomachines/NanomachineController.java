package io.pengudev.opencomputers.common.nanomachines;

import io.pengudev.opencomputers.api.nanomachines.Behavior;
import io.pengudev.opencomputers.api.nanomachines.Controller;
import io.pengudev.opencomputers.api.nanomachines.DisableReason;
import io.pengudev.opencomputers.api.network.Packet;
import io.pengudev.opencomputers.api.network.WirelessEndpoint;
import io.pengudev.opencomputers.common.item.NanomachinesItem;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.common.network.packet.NanomachinesInputsPacket;
import io.pengudev.opencomputers.common.network.packet.NanomachinesPowerPacket;
import io.pengudev.opencomputers.common.network.packet.NanomachinesSyncPacket;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.NanomachinesConfig;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.server.network.WirelessNetwork;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;

import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

/**
 * The nanomachines in a player: their {@link NeuralNetwork wiring}, energy, and the behaviors switched on. On the
 * server they're also a wireless endpoint, taking commands from wireless network cards close by, sent as
 * {@code "nanomachines", command, args...} and answered on the response port the same way, after a delay.
 */
public final class NanomachineController implements Controller, WirelessEndpoint {

    private static final String TAG_UUID = "uuid";
    private static final String TAG_PORT = "port";
    private static final String TAG_ENERGY = "energy";
    private static final String TAG_CONFIGURATION = "configuration";

    private final Player player;
    private final NeuralNetwork network = new NeuralNetwork();
    private String uuid = UUID.randomUUID().toString();
    private int responsePort;
    private double energy;

    private List<Behavior> activeBehaviors = List.of();
    private boolean activeDirty = true;
    private boolean hadPower = true;

    private final AtomicReference<Command> command = new AtomicReference<>();
    private LazyOptional<IEnergyStorage> energyCapability = newEnergyCapability();
    private @Nullable Runnable response;
    private int responseDelay;

    private @Nullable ResourceKey<Level> joinedDimension;

    private boolean configurationDirty = true;
    private boolean inputsDirty;
    private double sentEnergy = Double.NaN;

    private record Command(Object[] arguments) {}

    NanomachineController(Player player) {
        this.player = player;
    }

    public Player player() {
        return player;
    }

    public String uuid() {
        return uuid;
    }

    private boolean isServer() {
        return !player.level().isClientSide();
    }

    private static NanomachinesConfig config() {
        return ConfigModules.get(NanomachinesConfig.class);
    }

    // ----------------------------------------------------------------------- //

    @Override
    public synchronized Controller reconfigure() {
        if (isServer()) {
            network.reconfigure(candidates(), player.getRandom(), config());
            activeDirty = true;
            if (player instanceof ServerPlayer serverPlayer && serverPlayer.connection != null) {
                player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100));
                player.addEffect(new MobEffectInstance(MobEffects.POISON, 150));
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200));
                changeBuffer(-config().reconfigureCost);
            }
            configurationDirty = true;
        }
        return this;
    }

    private List<NeuralNetwork.Node> candidates() {
        List<NeuralNetwork.Node> candidates = new ArrayList<>();
        for (var provider : NanomachinesAPIImpl.INSTANCE.getProviders()) {
            Iterable<Behavior> behaviors = provider.createBehaviors(player);
            if (behaviors != null) {
                for (Behavior behavior : behaviors) {
                    if (behavior != null) {
                        candidates.add(new NeuralNetwork.Node(provider, behavior, new int[0], new int[0]));
                    }
                }
            }
        }
        return candidates;
    }

    @Override
    public synchronized int getTotalInputCount() {
        return network.triggerCount();
    }

    @Override
    public int getSafeActiveInputs() {
        return config().safeInputsActive;
    }

    @Override
    public int getMaxActiveInputs() {
        return config().maxInputsActive;
    }

    @Override
    public synchronized boolean getInput(int index) {
        return network.trigger(index);
    }

    @Override
    public synchronized boolean setInput(int index, boolean value) {
        if (!isServer() || value && network.activeTriggers() >= getMaxActiveInputs()) {
            return false;
        }
        if (network.trigger(index) != value) {
            network.setTrigger(index, value);
            activeDirty = true;
            inputsDirty = true;
        }
        return true;
    }

    @Override
    public synchronized Iterable<Behavior> getActiveBehaviors() {
        refreshActive(DisableReason.InputChanged);
        return activeBehaviors;
    }

    @Override
    public synchronized int getInputCount(Behavior behavior) {
        return network.inputCount(behavior);
    }

    private void refreshActive(DisableReason reason) {
        if (!activeDirty) {
            return;
        }
        activeDirty = false;
        List<Behavior> next = network.activeBehaviors();
        Set<Behavior> previous = Collections.newSetFromMap(new IdentityHashMap<>());
        previous.addAll(activeBehaviors);
        Set<Behavior> current = Collections.newSetFromMap(new IdentityHashMap<>());
        current.addAll(next);
        activeBehaviors = List.copyOf(next);
        for (Behavior behavior : next) {
            if (!previous.contains(behavior)) {
                behavior.onEnable();
            }
        }
        for (Behavior behavior : previous) {
            if (!current.contains(behavior)) {
                behavior.onDisable(reason);
            }
        }
    }

    // ----------------------------------------------------------------------- //

    @Override
    public double getLocalBuffer() {
        return energy;
    }

    @Override
    public double getLocalBufferSize() {
        return config().buffer;
    }

    @Override
    public synchronized double changeBuffer(double delta) {
        if (!isServer()) {
            return delta;
        }
        if (delta < 0 && (ConfigModules.get(PowerConfig.class).ignorePower || player.isCreative())) {
            return 0;
        }
        double target = energy + delta;
        energy = Math.max(0, Math.min(getLocalBufferSize(), target));
        return target - energy;
    }

    synchronized void drain() {
        energy = 0;
        reset();
    }

    // ----------------------------------------------------------------------- //

    @Override
    public int x() {
        return player.getBlockX();
    }

    @Override
    public int y() {
        return player.getBlockY();
    }

    @Override
    public int z() {
        return player.getBlockZ();
    }

    @Override
    public Level level() {
        return player.level();
    }

    @Override
    public void receivePacket(Packet packet, WirelessEndpoint sender) {
        Object[] data = packet.data();
        if (energy <= 0 || !player.isAlive() || data.length == 0 || !"nanomachines".equals(string(data[0]))) {
            return;
        }
        double range = config().commandDistance;
        if (player.position().distanceToSqr(sender.x() + 0.5, sender.y() + 0.5, sender.z() + 0.5) > range * range) {
            return;
        }
        Object[] arguments = new Object[data.length - 1];
        for (int i = 1; i < data.length; i++) {
            arguments[i - 1] = data[i] instanceof byte[] bytes ? new String(bytes, StandardCharsets.UTF_8) : data[i];
        }
        command.compareAndSet(null, new Command(arguments));
    }

    private static @Nullable String string(Object value) {
        return value instanceof byte[] bytes ? new String(bytes, StandardCharsets.UTF_8) :
                value instanceof String s ? s : null;
    }

    private void processCommands() {
        if (response != null) {
            if (--responseDelay <= 0) {
                Runnable send = response;
                response = null;
                send.run();
                command.set(null);
            }
            return;
        }
        Command received = command.get();
        if (received == null) {
            return;
        }
        Object[] answer = execute(received.arguments());
        if (answer == null) {
            command.set(null);
            return;
        }
        response = () -> respond(answer);
        responseDelay = (int) (config().commandDelay * 20);
        if (responseDelay <= 0) {
            processCommands();
        }
    }

    private void respond(Object[] answer) {
        if (responsePort <= 0) {
            return;
        }
        double range = config().commandDistance;
        double cost = ConfigModules.get(PowerConfig.class).wirelessCostPerRange(1) * range;
        if (changeBuffer(-cost) > -0.1) {
            Object[] data = new Object[answer.length + 1];
            data[0] = "nanomachines";
            System.arraycopy(answer, 0, data, 1, answer.length);
            Packet packet = NetworkAPIImpl.INSTANCE.newPacket(uuid, null, responsePort, data);
            for (WirelessEndpoint endpoint : WirelessNetwork.computeWithin(this, player.position(), range)) {
                endpoint.receivePacket(packet, this);
            }
        }
    }

    private synchronized Object @Nullable [] execute(Object[] args) {
        String name = args.length > 0 ? string(args[0]) : null;
        if (name == null) {
            return null;
        }
        return switch (name) {
            case "setResponsePort" -> {
                if (args.length < 2 || !(args[1] instanceof Number port)) {
                    yield null;
                }
                responsePort = Math.max(0, Math.min(0xFFFF, port.intValue()));
                yield new Object[] { "port", responsePort };
            }
            case "getPowerState" -> new Object[] { "power", getLocalBuffer(), getLocalBufferSize() };
            case "saveConfiguration" -> saveConfiguration();
            case "getHealth" -> new Object[] { "health", player.getHealth(), player.getMaxHealth() };
            case "getHunger" -> new Object[] { "hunger", player.getFoodData().getFoodLevel(),
                    player.getFoodData().getSaturationLevel() };
            case "getAge" -> new Object[] { "age", player.tickCount / 20 };
            case "getName" -> new Object[] { "name", player.getDisplayName().getString() };
            case "getExperience" -> new Object[] { "experience", player.experienceLevel };
            case "getTotalInputCount" -> new Object[] { "totalInputCount", getTotalInputCount() };
            case "getSafeActiveInputs" -> new Object[] { "safeActiveInputs", getSafeActiveInputs() };
            case "getMaxActiveInputs" -> new Object[] { "maxActiveInputs", getMaxActiveInputs() };
            case "getInput" -> {
                int index = args.length > 1 && args[1] instanceof Number n ? n.intValue() : 0;
                yield index >= 1 && index <= getTotalInputCount() ?
                        new Object[] { "input", index, getInput(index - 1) } : new Object[] { "input", "error" };
            }
            case "setInput" -> {
                int index = args.length > 1 && args[1] instanceof Number n ? n.intValue() : 0;
                if (index < 1 || index > getTotalInputCount() || args.length < 3 ||
                        !(args[2] instanceof Boolean value)) {
                    yield new Object[] { "input", "error" };
                }
                yield setInput(index - 1, value) ? new Object[] { "input", index, getInput(index - 1) } :
                        new Object[] { "input", "too many active inputs" };
            }
            case "getActiveEffects" -> {
                refreshActive(DisableReason.InputChanged);
                yield new Object[] { "effects", "{" + activeBehaviors.stream()
                        .map(Behavior::getNameHint)
                        .filter(hint -> hint != null && !hint.isEmpty())
                        .map(hint -> hint.replace(',', '_').replace('"', '_'))
                        .collect(Collectors.joining(",")) + "}" };
            }
            default -> null;
        };
    }

    private Object[] saveConfiguration() {
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.items.size(); slot++) {
            ItemStack stack = inventory.items.get(slot);
            if (stack.is(OCItems.NANOMACHINES.get()) && !NanomachinesItem.hasConfiguration(stack)) {
                ItemStack saved = stack.split(1);
                NanomachinesItem.setConfiguration(saved, uuid, network.save(true));
                if (!player.addItem(saved)) {
                    player.drop(saved, false);
                }
                return new Object[] { "saved", true };
            }
        }
        return new Object[] { "saved", false, "no nanomachines" };
    }

    // ----------------------------------------------------------------------- //

    public void tick() {
        if (!player.isAlive()) {
            return;
        }
        boolean server = isServer();
        if (server) {
            updateWirelessMembership();
            processCommands();
        }
        boolean ignorePower = ConfigModules.get(PowerConfig.class).ignorePower;
        boolean hasPower = energy > 0 || ignorePower;
        List<Behavior> active;
        int activeInputs;
        synchronized (this) {
            refreshActive(DisableReason.InputChanged);
            active = activeBehaviors;
            activeInputs = network.activeTriggers();
        }
        if (hasPower != hadPower) {
            if (!hasPower) {
                active.forEach(behavior -> behavior.onDisable(DisableReason.OutOfEnergy));
                hasPower = energy > 0 || ignorePower;
            } else {
                active.forEach(Behavior::onEnable);
            }
        }
        if (hasPower) {
            active.forEach(Behavior::update);
            long time = player.level().getGameTime();
            if (server) {
                long frequency = (long) ConfigModules.get(PowerConfig.class).tickFrequency;
                if (time % frequency == 0) {
                    changeBuffer(-config().inputCost * frequency * (activeInputs + 0.5));
                }
                int overload = activeInputs - getSafeActiveInputs();
                if (overload > 0 && !player.isCreative() && time % 20 == 0) {
                    player.hurt(NanomachineDamage.source(player.level(), NanomachineDamage.OVERLOAD), overload);
                }
            } else if (config().particles) {
                double energyRatio = energy / (getLocalBufferSize() + 1);
                double inputRatio = activeInputs / (double) (getTotalInputCount() + 1);
                spawnParticles(player, net.minecraft.core.particles.ParticleTypes.PORTAL,
                        (energyRatio + inputRatio) * 0.25);
            }
        }
        if (server) {
            sync(hasPower != hadPower);
        }
        hadPower = hasPower;
    }

    public static void spawnParticles(Player player, ParticleOptions particle, double chance) {
        var random = player.getRandom();
        if (chance < 1 && random.nextDouble() >= chance) {
            return;
        }
        AABB bounds = player.getBoundingBox();
        double x = bounds.getCenter().x + (random.nextDouble() - 0.5) * bounds.getXsize() * 1.5;
        double y = bounds.minY + bounds.getYsize() * random.nextDouble() * 0.5;
        double z = bounds.getCenter().z + (random.nextDouble() - 0.5) * bounds.getZsize() * 1.5;
        player.level().addParticle(particle, x, y, z, 0, 0, 0);
    }

    private void updateWirelessMembership() {
        ResourceKey<Level> dimension = player.level().dimension();
        if (dimension != joinedDimension) {
            if (joinedDimension != null) {
                WirelessNetwork.remove(this, joinedDimension);
            }
            WirelessNetwork.add(this);
            joinedDimension = dimension;
        }
    }

    private void sync(boolean powerChanged) {
        if (configurationDirty) {
            configurationDirty = false;
            inputsDirty = false;
            sentEnergy = energy;
            send(new NanomachinesSyncPacket(player.getId(), save()));
            return;
        }
        if (inputsDirty) {
            inputsDirty = false;
            send(new NanomachinesInputsPacket(player.getId(), triggers()));
        }
        if (powerChanged || Double.isNaN(sentEnergy) ||
                Math.abs(energy - sentEnergy) >= getLocalBufferSize() / 1000) {
            sentEnergy = energy;
            send(new NanomachinesPowerPacket(player.getId(), energy));
        }
    }

    private void send(NetworkService.NetPacket packet) {
        NetworkService.sendToAllPlayersTrackingEntity(player, true, packet);
    }

    public void sendTo(ServerPlayer target) {
        NetworkService.sendToPlayer(target, new NanomachinesSyncPacket(player.getId(), save()));
    }

    synchronized boolean[] triggers() {
        boolean[] triggers = new boolean[network.triggerCount()];
        for (int i = 0; i < triggers.length; i++) {
            triggers[i] = network.trigger(i);
        }
        return triggers;
    }

    public synchronized void applyTriggers(boolean[] triggers) {
        for (int i = 0; i < triggers.length && i < network.triggerCount(); i++) {
            network.setTrigger(i, triggers[i]);
        }
        activeDirty = true;
    }

    public void applyEnergy(double energy) {
        this.energy = energy;
    }

    // ----------------------------------------------------------------------- //

    synchronized void reset() {
        network.resetTriggers();
        activeDirty = true;
        inputsDirty = true;
        refreshActive(DisableReason.Default);
    }

    void dispose() {
        reset();
        leaveWireless();
        invalidateEnergyCapability();
    }

    /** The nanomachines as RF storage; see {@link NanomachineEnergy}. */
    public LazyOptional<IEnergyStorage> energyCapability() {
        return energyCapability;
    }

    private LazyOptional<IEnergyStorage> newEnergyCapability() {
        return LazyOptional.of(() -> new NanomachineEnergy(this));
    }

    /**
     * Invalidates handles others may have cached, and hands out a new one from then on: the player's capabilities
     * are invalidated whenever it changes dimension, but the controller stays in use.
     */
    void invalidateEnergyCapability() {
        energyCapability.invalidate();
        energyCapability = newEnergyCapability();
    }

    /**
     * Sends the whole state again on the next tick. Needed after changing dimension: the player keeps this
     * controller, but its client gets a new player entity without nanomachines.
     */
    void resync() {
        configurationDirty = true;
    }

    void leaveWireless() {
        if (joinedDimension != null) {
            WirelessNetwork.remove(this, joinedDimension);
            joinedDimension = null;
        }
    }

    public synchronized List<Component> debug() {
        activeBehaviors.forEach(behavior -> behavior.onDisable(DisableReason.Default));
        activeBehaviors = List.of();
        network.debug(candidates());
        activeDirty = true;
        configurationDirty = true;
        List<Component> lines = new ArrayList<>();
        var behaviors = network.behaviors();
        for (int i = 0; i < behaviors.size(); i++) {
            Behavior behavior = behaviors.get(i).behavior();
            lines.add(Component.literal((i + 1) + " -> " + behavior.getNameHint() + " (" +
                    behavior.getClass().getSimpleName() + ")"));
        }
        return lines;
    }

    public synchronized List<Component> describe() {
        return network.describe();
    }

    public synchronized void loadSaved(@Nullable String uuid, CompoundTag configuration) {
        if (uuid != null && !uuid.isEmpty()) {
            this.uuid = uuid;
        }
        activeBehaviors.forEach(behavior -> behavior.onDisable(DisableReason.Default));
        activeBehaviors = List.of();
        network.load(configuration, player, NanomachinesAPIImpl.INSTANCE.getProviders());
        activeDirty = true;
        configurationDirty = true;
    }

    public synchronized CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString(TAG_UUID, uuid);
        tag.putInt(TAG_PORT, responsePort);
        tag.putDouble(TAG_ENERGY, energy);
        tag.put(TAG_CONFIGURATION, network.save(false));
        return tag;
    }

    public synchronized void load(CompoundTag tag) {
        uuid = tag.getString(TAG_UUID);
        if (uuid.isEmpty()) {
            uuid = UUID.randomUUID().toString();
        }
        responsePort = tag.getInt(TAG_PORT);
        energy = tag.getDouble(TAG_ENERGY);
        activeBehaviors.forEach(behavior -> behavior.onDisable(DisableReason.Default));
        activeBehaviors = List.of();
        network.load(tag.getCompound(TAG_CONFIGURATION), player, NanomachinesAPIImpl.INSTANCE.getProviders());
        activeDirty = true;
        configurationDirty = true;
    }

    void initializeEnergy() {
        energy = getLocalBufferSize() * 0.25;
    }
}
