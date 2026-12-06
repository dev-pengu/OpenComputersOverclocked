package io.pengudev.opencomputers.common.blockentity;

import io.pengudev.opencomputers.api.driver.Item;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Analyzable;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Packet;
import io.pengudev.opencomputers.api.network.SidedEnvironment;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.network.WirelessEndpoint;
import io.pengudev.opencomputers.common.item.AnalyzerItem;
import io.pengudev.opencomputers.common.item.MemoryItem;
import io.pengudev.opencomputers.common.menu.RelayMenu;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.common.network.packet.BlockActivityPacket;
import io.pengudev.opencomputers.common.power.RfAcceptor;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.NetworkConfig;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.component.LinkedCard;
import io.pengudev.opencomputers.server.driver.item.DriverLinkedCard;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.server.network.QuantumNetwork;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.network.PacketDistributor;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * The relay: connects networks, passing only network messages between them, so their components stay separate.
 * Like a hub, with a node on each side. Its upgrades make it faster (CPU), relay more at once (RAM) and queue
 * more (hard drive); a wireless network card makes it an access point, a linked card tunnels to its twins.
 * Each side's network also has a {@code relay} component, for the wireless settings.
 */
public class RelayBlockEntity extends ComponentInventoryBlockEntity implements SidedEnvironment, Hub.Owner,
                              Analyzable, WirelessEndpoint, QuantumNetwork.QuantumNode, MenuProvider, ActivityLight {

    public static final int CPU_SLOT = 0;
    public static final int MEMORY_SLOT = 1;
    public static final int HDD_SLOT = 2;
    public static final int CARD_SLOT = 3;

    private static final String TAG_STRENGTH = "oc:strength";
    private static final String TAG_REPEATER = "oc:isRepeater";
    private static final String TAG_COMPONENT_NODES = "oc:componentNodes";

    private final Hub hub;
    private final Node[] componentNodes = new Node[6];
    private final List<Consumer<Packet>> packetListeners = new CopyOnWriteArrayList<>();

    private int wirelessTier = -1;
    private double strength;
    private boolean repeater = true;
    private @Nullable String tunnel;

    public volatile long lastMessage;

    private final io.pengudev.opencomputers.common.power.RfAcceptor rfAcceptor = new RfAcceptor(
            side -> side == null ? null : sidedNode(side), this::getLevel,
            () -> ConfigModules.get(PowerConfig.class).relayRate);

    @Override
    public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> capability, @Nullable Direction side) {
        LazyOptional<T> energy = rfAcceptor.capability(capability, side);
        if (energy != null) {
            return energy;
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        rfAcceptor.invalidate();
    }

    public RelayBlockEntity(BlockPos pos, BlockState state) {
        super(OCBlockEntities.RELAY.get(), pos, state, 4);
        NetworkConfig network = ConfigModules.get(NetworkConfig.class);
        hub = new Hub(this, side -> true, ConfigModules.get(PowerConfig.class).accessPointBuffer,
                network.relayDelay, network.relayAmount, network.relayMaxQueueSize);
        for (Direction side : Direction.values()) {
            componentNodes[side.get3DDataValue()] = NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network)
                    .withComponent("relay")
                    .create();
        }
    }

    public Hub hub() {
        return hub;
    }

    @Override
    public void serverTick() {
        super.serverTick();
        hub.tick(level.getGameTime());
    }

    // ----------------------------------------------------------------------- //
    // Upgrades

    public boolean isWirelessEnabled() {
        return wirelessTier >= 0;
    }

    public double strength() {
        return strength;
    }

    public boolean isLinkedEnabled() {
        return tunnel != null;
    }

    private double maxWirelessRange() {
        return isWirelessEnabled() ? ConfigModules.get(NetworkConfig.class).maxWirelessRange(wirelessTier) : 0;
    }

    private double wirelessCostPerRange() {
        return isWirelessEnabled() ? ConfigModules.get(PowerConfig.class).wirelessCostPerRange(wirelessTier) : 0;
    }

    @Override
    protected boolean isComponentSlot(int slot, ItemStack stack) {
        return false;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        Item driver = driverFor(stack);
        if (driver == null || slot < 0 || slot > CARD_SLOT) {
            return false;
        }
        Slot type = switch (slot) {
            case CPU_SLOT -> Slot.OCSlot.CPU;
            case MEMORY_SLOT -> Slot.OCSlot.Memory;
            case HDD_SLOT -> Slot.OCSlot.HDD;
            default -> Slot.OCSlot.Card;
        };
        boolean card = slot != CARD_SLOT || stack.is(OCItems.WIRELESS_NETWORK_CARD_0.get()) ||
                stack.is(OCItems.WIRELESS_NETWORK_CARD_1.get()) || stack.is(OCItems.LINKED_CARD.get());
        return driver.slot(stack) == type && driver.tier(stack) <= 2 && card;
    }

    @Override
    protected void onItemAdded(int slot, ItemStack stack) {
        super.onItemAdded(slot, stack);
        updateLimits();
    }

    @Override
    protected void onItemRemoved(int slot, ItemStack stack) {
        super.onItemRemoved(slot, stack);
        updateLimits();
    }

    private void updateLimits() {
        NetworkConfig config = ConfigModules.get(NetworkConfig.class);
        hub.relayDelay = config.relayDelay;
        hub.relayAmount = config.relayAmount;
        hub.maxQueueSize = config.relayMaxQueueSize;
        ItemStack cpu = getItem(CPU_SLOT);
        Item cpuDriver = cpu.isEmpty() ? null : driverFor(cpu);
        if (cpuDriver != null) {
            hub.relayDelay = Math.max(1,
                    config.relayDelay - (int) ((cpuDriver.tier(cpu) + 1) * config.relayDelayUpgrade));
        }
        ItemStack memory = getItem(MEMORY_SLOT);
        if (memory.getItem() instanceof MemoryItem ram) {
            hub.relayAmount = Math.max(1,
                    config.relayAmount + (ram.tier() + 1) * config.relayAmountUpgrade);
        }
        ItemStack hdd = getItem(HDD_SLOT);
        Item hddDriver = hdd.isEmpty() ? null : driverFor(hdd);
        if (hddDriver != null) {
            hub.maxQueueSize = Math.max(1,
                    config.relayMaxQueueSize + (hddDriver.tier(hdd) + 1) * config.relayQueueSizeUpgrade);
        }
        ItemStack card = getItem(CARD_SLOT);
        int oldTier = wirelessTier;
        wirelessTier = card.is(OCItems.WIRELESS_NETWORK_CARD_0.get()) ? 0 :
                card.is(OCItems.WIRELESS_NETWORK_CARD_1.get()) ? 1 : -1;
        if (oldTier != wirelessTier) {
            strength = maxWirelessRange();
        }
        String newTunnel = null;
        if (card.is(OCItems.LINKED_CARD.get())) {
            CompoundTag data = DriverLinkedCard.INSTANCE.dataTag(card);
            newTunnel = data.contains(LinkedCard.TAG_TUNNEL, Tag.TAG_STRING) ? data.getString(LinkedCard.TAG_TUNNEL) :
                    null;
        }
        if (tunnel != null && !tunnel.equals(newTunnel)) {
            QuantumNetwork.remove(this);
        }
        boolean joinTunnel = newTunnel != null && !newTunnel.equals(tunnel);
        tunnel = newTunnel;
        if (joinTunnel && level != null && !level.isClientSide()) {
            QuantumNetwork.add(this);
        }
    }

    // ----------------------------------------------------------------------- //
    // SidedEnvironment and Hub.Owner

    @Override
    public @Nullable Node sidedNode(Direction side) {
        return hub.sidedNode(side);
    }

    @Override
    public boolean canConnect(Direction side) {
        return true;
    }

    @Override
    public void onPlugConnected(Hub.Plug plug) {
        NetworkAPIImpl.INSTANCE.joinWirelessNetwork(this);
        if (tunnel != null) {
            QuantumNetwork.add(this);
        }
        Node component = componentNodes[plug.side.get3DDataValue()];
        if (plug.isPrimary()) {
            plug.node.connect(component);
        } else {
            component.remove();
        }
    }

    @Override
    public void onPlugDisconnected(Hub.Plug plug, Node node) {
        Node component = componentNodes[plug.side.get3DDataValue()];
        if (node == plug.node) {
            component.remove();
        } else if (plug.isPrimary()) {
            plug.node.connect(component);
        }
    }

    @Override
    public void onPacket(Hub.Plug plug, Packet packet) {
        notifyListeners(packet);
        hub.tryEnqueue(plug.side, packet);
    }

    @Override
    public void relay(@Nullable Direction source, Packet packet) {
        hub.relayToOtherSides(source, packet);
        if (isWirelessEnabled() && strength > 0 && (source != null || repeater) &&
                pay(source, strength * wirelessCostPerRange())) {
            NetworkAPIImpl.INSTANCE.sendWirelessPacket(this, strength, packet);
        }
        if (isLinkedEnabled() && source != null &&
                pay(source, packet.size() / 32.0 + wirelessCostPerRange() * maxWirelessRange() * 5)) {
            for (QuantumNetwork.QuantumNode endpoint : QuantumNetwork.endpoints(tunnel)) {
                if (endpoint != this) {
                    endpoint.receivePacket(packet);
                }
            }
        }
        onSwitchActivity();
    }

    private boolean pay(@Nullable Direction source, double cost) {
        if (cost <= 0) {
            return true;
        }
        if (source != null) {
            return hub.sidedNode(source) instanceof Connector connector && connector.tryChangeBuffer(-cost);
        }
        for (Connector connector : hub.connectors()) {
            if (connector.tryChangeBuffer(-cost)) {
                return true;
            }
        }
        return false;
    }

    private void onSwitchActivity() {
        long now = System.currentTimeMillis();
        if (now - lastMessage >= (hub.relayDelay - 1) * 50L && level != null) {
            lastMessage = now;
            Vec3 center = Vec3.atCenterOf(worldPosition);
            NetworkService.sendToPlayersNearPoint(new PacketDistributor.TargetPoint(center.x, center.y, center.z,
                    ConfigModules.get(NetworkConfig.class).maxNetworkClientEffectPacketDistance, level.dimension()),
                    new BlockActivityPacket(worldPosition));
        }
    }

    @Override
    public void onActivity() {
        lastMessage = System.currentTimeMillis();
    }

    // ----------------------------------------------------------------------- //
    // Wireless and linked

    @Override
    public int x() {
        return worldPosition.getX();
    }

    @Override
    public int y() {
        return worldPosition.getY();
    }

    @Override
    public int z() {
        return worldPosition.getZ();
    }

    @Override
    public Level level() {
        return level;
    }

    @Override
    public void receivePacket(Packet packet, WirelessEndpoint sender) {
        if (isWirelessEnabled()) {
            notifyListeners(packet);
            hub.tryEnqueue(null, packet);
        }
    }

    @Override
    public String tunnel() {
        return tunnel == null ? "" : tunnel;
    }

    @Override
    public void receivePacket(Packet packet) {
        if (isLinkedEnabled()) {
            notifyListeners(packet);
            hub.tryEnqueue(null, packet);
        }
    }

    // ----------------------------------------------------------------------- //

    public boolean send(Packet packet) {
        notifyListeners(packet);
        return hub.tryEnqueue(null, packet);
    }

    public void addPacketListener(Consumer<Packet> listener) {
        packetListeners.add(listener);
    }

    public void removePacketListener(Consumer<Packet> listener) {
        packetListeners.remove(listener);
    }

    private void notifyListeners(Packet packet) {
        for (Consumer<Packet> listener : packetListeners) {
            listener.accept(packet);
        }
    }

    // ----------------------------------------------------------------------- //
    // The relay component

    @Callback(direct = true, doc = "function():number -- Get the signal strength (range) used when relaying messages.")
    public synchronized Object[] getStrength(Context context, Arguments args) {
        return new Object[] { strength };
    }

    @Callback(doc = "function(strength:number):number -- Set the signal strength (range) used when relaying messages.")
    public synchronized Object[] setStrength(Context context, Arguments args) {
        strength = Math.max(0, Math.min(args.checkDouble(0), maxWirelessRange()));
        return new Object[] { strength };
    }

    @Callback(direct = true,
              doc = "function():boolean -- Get whether the access point currently acts as a repeater (resend received wireless packets wirelessly).")
    public synchronized Object[] isRepeater(Context context, Arguments args) {
        return new Object[] { repeater };
    }

    @Callback(doc = "function(enabled:boolean):boolean -- Set whether the access point should act as a repeater.")
    public synchronized Object[] setRepeater(Context context, Arguments args) {
        repeater = args.checkBoolean(0);
        return new Object[] { repeater };
    }

    @Override
    public Node[] onAnalyze(ItemStack analyzer, UseOnContext context) {
        if (!isWirelessEnabled()) {
            return new Node[0];
        }
        if (context.getPlayer() != null && !context.getLevel().isClientSide()) {
            context.getPlayer().sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                    AnalyzerItem.WIRELESS_STRENGTH, String.format(Locale.ROOT, "%.0f", strength))
                    .withStyle(ChatFormatting.GOLD));
        }
        return new Node[] { componentNodes[context.getClickedFace().get3DDataValue()] };
    }

    // ----------------------------------------------------------------------- //
    // Lifecycle and saving

    private void removeNodes() {
        hub.remove();
        for (Node node : componentNodes) {
            if (node != null) {
                node.remove();
            }
        }
        NetworkAPIImpl.INSTANCE.leaveWirelessNetwork(this);
        if (tunnel != null) {
            QuantumNetwork.remove(this);
        }
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        removeNodes();
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        removeNodes();
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        hub.load(tag);
        updateLimits();
        if (tag.contains(TAG_STRENGTH)) {
            strength = Math.max(0, Math.min(tag.getDouble(TAG_STRENGTH), maxWirelessRange()));
        }
        if (tag.contains(TAG_REPEATER)) {
            repeater = tag.getBoolean(TAG_REPEATER);
        }
        ListTag nodes = tag.getList(TAG_COMPONENT_NODES, Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(nodes.size(), componentNodes.length); i++) {
            if (componentNodes[i] != null) {
                componentNodes[i].load(nodes.getCompound(i));
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        hub.save(tag);
        tag.putDouble(TAG_STRENGTH, strength);
        tag.putBoolean(TAG_REPEATER, repeater);
        ListTag nodes = new ListTag();
        for (Node node : componentNodes) {
            CompoundTag nodeTag = new CompoundTag();
            if (node != null) {
                node.save(nodeTag);
            }
            nodes.add(nodeTag);
        }
        tag.put(TAG_COMPONENT_NODES, nodes);
    }

    @Override
    public net.minecraft.network.chat.Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RelayMenu(id, inventory, this);
    }
}
