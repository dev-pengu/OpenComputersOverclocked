package io.pengudev.opencomputers.server.tablet;

import io.pengudev.opencomputers.api.internal.Tablet;
import io.pengudev.opencomputers.api.internal.TextBuffer;
import io.pengudev.opencomputers.api.machine.Machine;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.common.inventory.ItemComponents;
import io.pengudev.opencomputers.common.item.data.TabletData;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.component.Keyboard;
import io.pengudev.opencomputers.server.component.ScreenTextBuffer;
import io.pengudev.opencomputers.server.component.TabletComponent;
import io.pengudev.opencomputers.server.machine.MachineAPIImpl;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A tablet that's in a player's inventory, on the server: its computer, in a network of its own with its
 * components and its {@code tablet} component. It lives while its item is ticked, see {@link Tablets}, and keeps
 * its state in its item.
 */
public final class TabletWrapper implements Tablet {

    private static final String TAG_COMPONENT = "oc:component";
    private static final String TAG_MACHINE = "oc:data";

    final String id;
    final Level level;
    ItemStack stack;
    private ServerPlayer player;

    private final TabletData data;
    private final Machine machine;
    private final TabletComponent tablet;
    private final ItemComponents components;

    private boolean lastRunning;
    private long lastTick = -1;
    private int ticksSinceSync;
    private int ticksSinceSave;

    TabletWrapper(String id, ItemStack stack, ServerPlayer player) {
        this.id = id;
        this.stack = stack;
        this.player = player;
        this.level = player.level();
        this.data = new TabletData(stack);
        this.tablet = new TabletComponent(this);
        this.components = new ItemComponents(this, Tablet.class, this::machineNode, data.items.size() + 1);
        for (int i = 0; i < data.items.size(); i++) {
            components.items().set(i, data.items.get(i));
        }
        components.items().set(containerIndex(), data.containerContent);
        this.machine = MachineAPIImpl.INSTANCE.create(this);
        CompoundTag tag = stack.getOrCreateTag();
        if (tablet.node() != null) {
            tablet.load(tag.getCompound(TAG_COMPONENT));
        }
        machine.load(tag.getCompound(TAG_MACHINE));
        NetworkAPIImpl.INSTANCE.joinNewNetwork(machine.node());
        if (tablet.node() instanceof Connector connector) {
            connector.changeBuffer(Math.max(0, data.energy - connector.globalBuffer()));
        }
        lastRunning = machine.isRunning();
        writeToStack();
    }

    private int containerIndex() {
        return components.items().size() - 1;
    }

    public ItemStack containerContent() {
        return components.items().get(containerIndex());
    }

    public void setContainerContent(ItemStack stack) {
        int index = containerIndex();
        ItemStack old = components.items().get(index);
        if (!old.isEmpty()) {
            components.removed(index, old);
        }
        if (!stack.isEmpty() && components.added(index, stack) instanceof Keyboard keyboard) {
            ScreenTextBuffer buffer = buffer();
            if (buffer != null && buffer.node() != null && keyboard.node() != null) {
                buffer.node().connect(keyboard.node());
            }
        }
        data.containerContent = stack;
        machine.onHostChanged();
        saveComponents();
    }

    private @Nullable Node machineNode() {
        return machine == null ? null : machine.node();
    }

    public TabletData data() {
        return data;
    }

    public @Nullable ScreenTextBuffer buffer() {
        for (ManagedEnvironment component : components.components()) {
            if (component instanceof ScreenTextBuffer buffer) {
                return buffer;
            }
        }
        return null;
    }

    public boolean isCreative() {
        return data.tier == 3;
    }

    // ----------------------------------------------------------------------- //

    void update(ServerPlayer player, ItemStack stack) {
        this.player = player;
        this.stack = stack;
        long now = player.level().getGameTime();
        if (now == lastTick) {
            return;
        }
        lastTick = now;
        PowerConfig power = ConfigModules.get(PowerConfig.class);
        if (isCreative() && now % (long) power.tickFrequency == 0 && machine.node() instanceof Connector connector) {
            connector.changeBuffer(Double.POSITIVE_INFINITY);
        }
        machine.update();
        components.update();
        Tablets.sendScreen(this, player);
        boolean running = machine.isRunning();
        if (tablet.node() instanceof Connector connector) {
            data.energy = connector.globalBuffer();
            data.maxEnergy = connector.globalBufferSize();
        }
        data.isRunning = running;
        if (running != lastRunning) {
            lastRunning = running;
            if (running) {
                ScreenTextBuffer buffer = buffer();
                if (buffer != null) {
                    buffer.setPowerState(true);
                }
            }
            syncToStack();
        } else if (++ticksSinceSync >= 20) {
            syncToStack();
        }
        if (++ticksSinceSave >= 100) {
            ticksSinceSave = 0;
            saveComponents();
        }
    }

    private void syncToStack() {
        ticksSinceSync = 0;
        CompoundTag tag = stack.getOrCreateTag();
        tag.putBoolean(TabletData.TAG_RUNNING, data.isRunning);
        tag.putDouble(TabletData.TAG_ENERGY, data.energy);
        tag.putDouble(TabletData.TAG_MAX_ENERGY, data.maxEnergy);
    }

    private void saveComponents() {
        components.saveAll();
        data.containerContent = containerContent();
        if (tablet.node() instanceof Connector connector && tablet.node().network() != null) {
            data.energy = connector.globalBuffer();
            data.maxEnergy = connector.globalBufferSize();
        }
        CompoundTag tag = stack.getOrCreateTag();
        data.save(tag);
        CompoundTag tabletTag = new CompoundTag();
        tablet.save(tabletTag);
        tag.put(TAG_COMPONENT, tabletTag);
    }

    void writeToStack() {
        saveComponents();
        CompoundTag tag = stack.getOrCreateTag();
        CompoundTag machineTag = new CompoundTag();
        machine.save(machineTag);
        machineTag.remove("state");
        tag.put(TAG_MACHINE, machineTag);
    }

    void dispose() {
        machine.stop();
        data.isRunning = false;
        writeToStack();
        Node node = machine.node();
        if (node != null && node.network() != null) {
            List<Node> nodes = new ArrayList<>();
            node.network().nodes().forEach(nodes::add);
            nodes.forEach(Node::remove);
        }
    }

    public double charge(double amount) {
        if (tablet.node() instanceof Connector connector) {
            return connector.changeBuffer(amount);
        }
        return amount;
    }

    // ----------------------------------------------------------------------- //
    // MachineHost, EnvironmentHost

    @Override
    public Machine machine() {
        return machine;
    }

    @Override
    public Iterable<ItemStack> internalComponents() {
        List<ItemStack> result = new ArrayList<>();
        for (ItemStack item : components.items()) {
            if (!item.isEmpty()) {
                result.add(item);
            }
        }
        return result;
    }

    @Override
    public int componentSlot(String address) {
        return components.componentSlot(address);
    }

    @Override
    public void onMachineConnect(Node node) {
        if (node != machine.node()) {
            return;
        }
        components.connect();
        if (tablet.node() != null) {
            node.connect(tablet.node());
        }
        ScreenTextBuffer buffer = buffer();
        if (buffer != null) {
            buffer.setMaximumColorDepth(TextBuffer.ColorDepth.FourBit);
            buffer.setMaximumResolution(80, 25);
            for (ManagedEnvironment component : components.components()) {
                if (component instanceof Keyboard keyboard && keyboard.node() != null && buffer.node() != null) {
                    buffer.node().connect(keyboard.node());
                }
            }
        }
    }

    @Override
    public void onMachineDisconnect(Node node) {
        if (node == machine.node()) {
            components.disconnect();
            if (tablet.node() != null) {
                tablet.node().remove();
            }
        }
    }

    @Override
    public Level level() {
        return player.level();
    }

    @Override
    public double xPosition() {
        return player.getX();
    }

    @Override
    public double yPosition() {
        return player.getY() + player.getEyeHeight();
    }

    @Override
    public double zPosition() {
        return player.getZ();
    }

    @Override
    public void markDirty() {}

    @Override
    public Player player() {
        return player;
    }

    // ----------------------------------------------------------------------- //
    // Rotatable: the way the holder is looking.

    @Override
    public Direction facing() {
        return player.getDirection();
    }

    @Override
    public Direction toGlobal(Direction value) {
        return io.pengudev.opencomputers.common.blockentity.Rotation.toGlobal(facing(), value);
    }

    @Override
    public Direction toLocal(Direction value) {
        return io.pengudev.opencomputers.common.blockentity.Rotation.toLocal(facing(), value);
    }
}
