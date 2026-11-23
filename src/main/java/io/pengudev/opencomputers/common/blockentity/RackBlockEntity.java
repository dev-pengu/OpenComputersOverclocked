package io.pengudev.opencomputers.common.blockentity;

import io.pengudev.opencomputers.api.component.RackBusConnectable;
import io.pengudev.opencomputers.api.component.RackMountable;
import io.pengudev.opencomputers.api.driver.Item;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.event.FileSystemAccessEvent;
import io.pengudev.opencomputers.api.event.NetworkActivityEvent;
import io.pengudev.opencomputers.api.internal.Rack;
import io.pengudev.opencomputers.api.network.Analyzable;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.Environment;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Packet;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.common.menu.RackMenu;
import io.pengudev.opencomputers.common.redstone.RedstoneSides;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.NetworkConfig;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.component.DiskDriveMountable;
import io.pengudev.opencomputers.server.component.RackServer;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;

/**
 * The rack: holds up to four mountables, like servers. Like a hub, it has a node on each side but its front, and
 * mountables are wired to sides in its GUI: a mountable's own node (the primary connection) joins the side's
 * network, so its components are accessible there; its bus connectables, like network cards, only exchange
 * packets with the side. In relay mode, it also relays packets between its sides, like a switch.
 * <p>
 * Sides in the wiring are local: the front is south and never used.
 */
public class RackBlockEntity extends ComponentInventoryBlockEntity implements Rack, Analyzable, MenuProvider {

    public static final int SLOTS = 4;
    public static final int CONNECTIONS = 4;

    private static final String TAG_PLUGS = "oc:plugs";
    private static final String TAG_RELAY = "oc:isRelayEnabled";
    private static final String TAG_MAPPING = "oc:nodeMapping";
    private static final String TAG_LAST_DATA = "oc:lastData";
    private static final String TAG_PRESENCE = "oc:nodePresence";
    private static final String TAG_ITEMS = "oc:rackItems";

    private final Plug[] plugs = new Plug[6];
    /** Slot -> connection (0 primary, 1-3 connectables) -> local side, or null. */
    private final Direction[][] nodeMapping = new Direction[SLOTS][CONNECTIONS];
    private final Sniffer[][] sniffers = new Sniffer[SLOTS][CONNECTIONS - 1];
    private final CompoundTag[] lastData = new CompoundTag[SLOTS];
    private final boolean[] hasChanged = new boolean[SLOTS];
    private final boolean[][] nodePresence = new boolean[SLOTS][CONNECTIONS];
    private boolean relayEnabled;

    private final Deque<QueuedPacket> queue = new ArrayDeque<>();
    private int relayCooldown = -1;

    private final RedstoneSides redstone = new RedstoneSides(this, this::toGlobal, this::toLocal, change -> {
        for (int slot = 0; slot < SLOTS; slot++) {
            RackMountable mountable = getMountable(slot);
            if (mountable != null && mountable.node() != null) {
                mountable.node().sendToNeighbors("redstone.changed", change);
            }
        }
    });

    private record QueuedPacket(@Nullable Direction side, Packet packet) {}

    public RackBlockEntity(BlockPos pos, BlockState state) {
        super(OCBlockEntities.RACK.get(), pos, state, SLOTS);
        double buffer = ConfigModules.get(PowerConfig.class).distributorBuffer;
        for (Direction side : Direction.values()) {
            plugs[side.get3DDataValue()] = new Plug(side, buffer);
        }
        for (int slot = 0; slot < SLOTS; slot++) {
            for (int i = 0; i < CONNECTIONS - 1; i++) {
                sniffers[slot][i] = new Sniffer(slot, i);
            }
        }
        Arrays.fill(hasChanged, true);
    }

    // ----------------------------------------------------------------------- //
    // Facing

    @Override
    public Direction facing() {
        return Rotation.facing(getBlockState());
    }

    @Override
    public Direction toGlobal(Direction value) {
        return Rotation.toGlobal(facing(), value);
    }

    @Override
    public Direction toLocal(Direction value) {
        return Rotation.toLocal(facing(), value);
    }

    public RedstoneSides redstone() {
        return redstone;
    }

    // ----------------------------------------------------------------------- //
    // SidedEnvironment: a node on each side but the front

    @Override
    public @Nullable Node sidedNode(Direction side) {
        return side == facing() ? null : plugs[side.get3DDataValue()].node;
    }

    @Override
    public boolean canConnect(Direction side) {
        return side != facing();
    }

    private boolean isConnected() {
        for (Plug plug : plugs) {
            if (plug.node.network() != null) {
                return true;
            }
        }
        return false;
    }

    private final class Plug implements Environment {

        final Direction side;
        final Node node;

        Plug(Direction side, double buffer) {
            this.side = side;
            node = NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network).withConnector(buffer).create();
        }

        @Override
        public Node node() {
            return node;
        }

        boolean isPrimary() {
            for (Plug plug : plugs) {
                if (plug.node.network() == node.network()) {
                    return plug == this;
                }
            }
            return false;
        }

        @Override
        public void onMessage(Message message) {
            if (isPrimary()) {
                onPlugMessage(this, message);
            }
        }

        @Override
        public void onConnect(Node other) {
            if (other == node) {
                connectComponents();
                reconnect(side);
            }
        }

        @Override
        public void onDisconnect(Node other) {}
    }

    private final class Sniffer implements Environment {

        final int slot;
        final int index;
        final Node node;

        Sniffer(int slot, int index) {
            this.slot = slot;
            this.index = index;
            node = NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Neighbors).create();
        }

        @Override
        public Node node() {
            return node;
        }

        @Override
        public void onMessage(Message message) {
            if (message.name().equals("network.message") && message.data().length == 1 &&
                    message.data()[0] instanceof Packet packet) {
                relayIfMessageFromConnectable(slot, index, message, packet);
            }
        }

        @Override
        public void onConnect(Node other) {}

        @Override
        public void onDisconnect(Node other) {}
    }

    // ----------------------------------------------------------------------- //
    // Wiring

    public @Nullable Direction mapping(int slot, int connection) {
        return nodeMapping[slot][connection];
    }

    public boolean hasConnection(int slot, int connection) {
        return nodePresence[slot][connection];
    }

    public boolean isRelayEnabled() {
        return relayEnabled;
    }

    public void setRelayEnabled(boolean value) {
        relayEnabled = value;
        setChanged();
        sync();
    }

    private @Nullable RackBusConnectable connectable(RackMountable mountable, int index) {
        return index < mountable.getConnectableCount() ? mountable.getConnectableAt(index) : null;
    }

    public void connect(int slot, int connection, @Nullable Direction side) {
        Direction newSide = side == Direction.SOUTH ? null : side;
        Direction oldSide = nodeMapping[slot][connection];
        if (oldSide == newSide) {
            return;
        }
        RackMountable mountable = getMountable(slot);
        if (mountable != null && oldSide != null) {
            if (connection == 0) {
                Node plug = sidedNode(toGlobal(oldSide));
                if (mountable.node() != null && plug != null) {
                    mountable.node().disconnect(plug);
                }
            } else {
                sniffers[slot][connection - 1].node.remove();
            }
        }
        nodeMapping[slot][connection] = newSide;
        if (mountable != null && newSide != null) {
            wire(slot, connection, mountable);
        }
        setChanged();
        sync();
    }

    private void wire(int slot, int connection, RackMountable mountable) {
        Direction side = nodeMapping[slot][connection];
        if (side == null) {
            return;
        }
        if (connection == 0) {
            Node plug = sidedNode(toGlobal(side));
            if (mountable.node() != null && plug != null && plug != mountable.node()) {
                if (mountable.node().network() == null) {
                    NetworkAPIImpl.INSTANCE.joinNewNetwork(mountable.node());
                }
                plug.connect(mountable.node());
            }
        } else {
            RackBusConnectable connectable = connectable(mountable, connection - 1);
            if (connectable != null && connectable.node() != null) {
                if (connectable.node().network() == null) {
                    NetworkAPIImpl.INSTANCE.joinNewNetwork(connectable.node());
                }
                connectable.node().connect(sniffers[slot][connection - 1].node);
            }
        }
    }

    private void reconnect(Direction plugSide) {
        for (int slot = 0; slot < SLOTS; slot++) {
            RackMountable mountable = getMountable(slot);
            if (mountable == null) {
                continue;
            }
            for (int connection = 0; connection < CONNECTIONS; connection++) {
                Direction side = nodeMapping[slot][connection];
                if (side != null && toGlobal(side) == plugSide) {
                    wire(slot, connection, mountable);
                }
            }
        }
    }

    @Override
    protected boolean canConnectComponents() {
        return level != null && !level.isClientSide();
    }

    @Override
    protected void connectItemNode(Node node) {
        if (node.network() == null) {
            NetworkAPIImpl.INSTANCE.joinNewNetwork(node);
        }
        for (int slot = 0; slot < SLOTS; slot++) {
            RackMountable mountable = getMountable(slot);
            if (mountable != null && mountable.node() == node) {
                for (int connection = 0; connection < CONNECTIONS; connection++) {
                    wire(slot, connection, mountable);
                }
            }
        }
    }

    // ----------------------------------------------------------------------- //
    // Packets

    private void onPlugMessage(Plug plug, Message message) {
        if (!message.name().equals("network.message") || message.data().length != 1 ||
                !(message.data()[0] instanceof Packet packet)) {
            return;
        }
        for (Plug other : plugs) {
            if (other.node == message.source()) {
                return;
            }
        }
        sendPacketToMountables(plug.side, packet);
        if (relayEnabled) {
            tryEnqueuePacket(plug.side, packet);
        }
    }

    private void sendPacketToMountables(Direction globalSide, Packet packet) {
        for (int slot = 0; slot < SLOTS; slot++) {
            RackMountable mountable = getMountable(slot);
            if (mountable == null) {
                continue;
            }
            for (int connection = 1; connection < CONNECTIONS; connection++) {
                Direction side = nodeMapping[slot][connection];
                if (side != null && toGlobal(side) == globalSide) {
                    RackBusConnectable connectable = connectable(mountable, connection - 1);
                    if (connectable != null) {
                        connectable.receivePacket(packet);
                    }
                }
            }
        }
    }

    private void relayIfMessageFromConnectable(int slot, int index, Message message, Packet packet) {
        RackMountable mountable = getMountable(slot);
        Direction side = nodeMapping[slot][index + 1];
        RackBusConnectable connectable = mountable == null ? null : connectable(mountable, index);
        if (side == null || connectable == null || connectable.node() != message.source()) {
            return;
        }
        Node plug = sidedNode(toGlobal(side));
        if (plug != null) {
            plug.sendToReachable("network.message", packet);
        }
        for (int otherSlot = 0; otherSlot < SLOTS; otherSlot++) {
            RackMountable other = getMountable(otherSlot);
            if (other == null) {
                continue;
            }
            for (int connection = 1; connection < CONNECTIONS; connection++) {
                RackBusConnectable otherConnectable = connectable(other, connection - 1);
                if (nodeMapping[otherSlot][connection] == side && otherConnectable != null &&
                        otherConnectable.node() != message.source()) {
                    sniffers[otherSlot][connection - 1].node.sendToNeighbors("network.message", packet);
                }
            }
        }
    }

    private void tryEnqueuePacket(Direction side, Packet packet) {
        synchronized (queue) {
            if (packet.ttl() > 0 && queue.size() < ConfigModules.get(NetworkConfig.class).switchMaxQueueSize) {
                queue.add(new QueuedPacket(side, packet.hop()));
                if (relayCooldown < 0) {
                    relayCooldown = ConfigModules.get(NetworkConfig.class).switchRelayDelay - 1;
                }
            }
        }
    }

    private void relayQueuedPackets() {
        if (relayCooldown > 0) {
            relayCooldown--;
            return;
        }
        relayCooldown = -1;
        synchronized (queue) {
            if (queue.isEmpty()) {
                return;
            }
            NetworkConfig config = ConfigModules.get(NetworkConfig.class);
            for (int i = 0; i < config.switchRelayAmount && !queue.isEmpty(); i++) {
                QueuedPacket queued = queue.poll();
                if (relayEnabled) {
                    for (Direction side : Direction.values()) {
                        Node node = sidedNode(side);
                        if (side != queued.side() && node != null) {
                            node.sendToReachable("network.message", queued.packet());
                        }
                    }
                }
            }
            if (!queue.isEmpty()) {
                relayCooldown = config.switchRelayDelay - 1;
            }
        }
    }

    // ----------------------------------------------------------------------- //
    // Rack

    @Override
    public int indexOfMountable(RackMountable mountable) {
        for (int slot = 0; slot < SLOTS; slot++) {
            if (component(slot) == mountable) {
                return slot;
            }
        }
        return -1;
    }

    @Override
    public @Nullable RackMountable getMountable(int slot) {
        return component(slot) instanceof RackMountable mountable ? mountable : null;
    }

    @Override
    public @Nullable CompoundTag getMountableData(int slot) {
        return slot >= 0 && slot < SLOTS ? lastData[slot] : null;
    }

    @Override
    public void markChanged(int slot) {
        synchronized (hasChanged) {
            if (slot >= 0 && slot < SLOTS) {
                hasChanged[slot] = true;
            }
        }
    }

    public int slotOf(ItemStack stack) {
        for (int slot = 0; slot < SLOTS; slot++) {
            if (getItem(slot) == stack) {
                return slot;
            }
        }
        return -1;
    }

    // ----------------------------------------------------------------------- //
    // Ticking

    @Override
    public void serverTick() {
        super.serverTick();
        redstone.tick();
        if (!isConnected()) {
            return;
        }
        relayQueuedPackets();
        boolean synced = false;
        boolean redstoneOutput = false;
        Connector[] connectors = connectors();
        double rate = ConfigModules.get(PowerConfig.class).serverRackRate;
        for (int slot = 0; slot < SLOTS; slot++) {
            RackMountable mountable = getMountable(slot);
            if (mountable == null) {
                continue;
            }
            boolean changed;
            synchronized (hasChanged) {
                changed = hasChanged[slot];
                hasChanged[slot] = false;
            }
            if (changed) {
                lastData[slot] = mountable.getData();
                updatePresence(slot, mountable);
                synced = true;
            }
            if (mountable instanceof RackServer server && server.machine().isRunning() && server.hasRedstoneCard()) {
                redstoneOutput = true;
            }
            if (mountable.node() instanceof Connector connector) {
                double remaining = rate;
                for (Connector outside : connectors) {
                    if (remaining <= 0) {
                        break;
                    }
                    double received = remaining + outside.changeBuffer(-remaining);
                    double rejected = connector.changeBuffer(received);
                    outside.changeBuffer(rejected);
                    remaining -= received - rejected;
                }
            }
        }
        redstone.setOutputEnabled(redstoneOutput);
        balancePower(connectors);
        updateComponents();
        if (synced) {
            sync();
        }
    }

    private Connector[] connectors() {
        return Arrays.stream(Direction.values())
                .map(this::sidedNode)
                .filter(node -> node instanceof Connector connector && connector.network() != null)
                .map(node -> (Connector) node)
                .toArray(Connector[]::new);
    }

    private void balancePower(Connector[] connectors) {
        if (level.getGameTime() % (long) ConfigModules.get(PowerConfig.class).tickFrequency != 0) {
            return;
        }
        double sumBuffer = 0;
        double sumSize = 0;
        java.util.List<Connector> primaries = new java.util.ArrayList<>();
        for (Connector connector : connectors) {
            if (primaries.stream().noneMatch(other -> other.network() == connector.network())) {
                primaries.add(connector);
                sumBuffer += connector.globalBuffer();
                sumSize += connector.globalBufferSize();
            }
        }
        if (primaries.size() > 1 && sumSize > 0) {
            double ratio = sumBuffer / sumSize;
            for (Connector connector : primaries) {
                connector.changeBuffer(connector.globalBufferSize() * ratio - connector.globalBuffer());
            }
        }
    }

    private void updatePresence(int slot, @Nullable RackMountable mountable) {
        Arrays.fill(nodePresence[slot], false);
        if (mountable != null) {
            nodePresence[slot][0] = true;
            for (int i = 0; i < Math.min(CONNECTIONS - 1, mountable.getConnectableCount()); i++) {
                nodePresence[slot][i + 1] = mountable.getConnectableAt(i) != null;
            }
        }
    }

    // ----------------------------------------------------------------------- //
    // Inventory

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        Item driver = driverFor(stack);
        return slot >= 0 && slot < SLOTS && driver != null && driver.slot(stack) == Slot.OCSlot.RackMountable;
    }

    @Override
    protected void onItemAdded(int slot, ItemStack stack) {
        if (level != null && !level.isClientSide()) {
            Arrays.fill(nodeMapping[slot], null);
            lastData[slot] = null;
        }
        super.onItemAdded(slot, stack);
        if (level != null && !level.isClientSide()) {
            markChanged(slot);
            updatePresence(slot, getMountable(slot));
            sync();
        }
    }

    @Override
    protected void onItemRemoved(int slot, ItemStack stack) {
        RackMountable mountable = getMountable(slot);
        if (mountable instanceof RackServer server) {
            server.dispose();
        }
        if (level != null && !level.isClientSide()) {
            for (Sniffer sniffer : sniffers[slot]) {
                sniffer.node.remove();
            }
            Arrays.fill(nodeMapping[slot], null);
            lastData[slot] = null;
        }
        super.onItemRemoved(slot, stack);
        if (level != null && !level.isClientSide()) {
            updatePresence(slot, null);
            sync();
        }
    }

    // ----------------------------------------------------------------------- //
    // Lifecycle

    private void removeNodes() {
        for (Plug plug : plugs) {
            plug.node.remove();
        }
        for (Sniffer[] slot : sniffers) {
            for (Sniffer sniffer : slot) {
                sniffer.node.remove();
            }
        }
        disconnectComponents();
    }

    private boolean unloading;

    @Override
    public void onChunkUnloaded() {
        unloading = true;
        super.onChunkUnloaded();
        removeNodes();
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (!unloading) {
            for (int slot = 0; slot < SLOTS; slot++) {
                if (getMountable(slot) instanceof RackServer server) {
                    server.dispose();
                }
            }
        }
        removeNodes();
    }

    // ----------------------------------------------------------------------- //
    // Saving and syncing

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        ListTag plugsTag = tag.getList(TAG_PLUGS, Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(plugsTag.size(), plugs.length); i++) {
            plugs[i].node.load(plugsTag.getCompound(i));
        }
        relayEnabled = tag.getBoolean(TAG_RELAY);
        loadMapping(tag);
        redstone.load(tag);
    }

    private void loadMapping(CompoundTag tag) {
        ListTag mapping = tag.getList(TAG_MAPPING, Tag.TAG_INT_ARRAY);
        for (int slot = 0; slot < Math.min(SLOTS, mapping.size()); slot++) {
            int[] sides = mapping.getIntArray(slot);
            for (int i = 0; i < Math.min(CONNECTIONS, sides.length); i++) {
                nodeMapping[slot][i] = sides[i] < 0 || sides[i] > 5 || sides[i] == Direction.SOUTH.get3DDataValue() ?
                        null : Direction.from3DDataValue(sides[i]);
            }
        }
    }

    private ListTag saveMapping() {
        ListTag mapping = new ListTag();
        for (Direction[] sides : nodeMapping) {
            mapping.add(new IntArrayTag(Arrays.stream(sides).mapToInt(side -> side == null ? -1 :
                    side.get3DDataValue()).toArray()));
        }
        return mapping;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ListTag plugsTag = new ListTag();
        for (Plug plug : plugs) {
            CompoundTag plugTag = new CompoundTag();
            plug.node.save(plugTag);
            plugsTag.add(plugTag);
        }
        tag.put(TAG_PLUGS, plugsTag);
        tag.putBoolean(TAG_RELAY, relayEnabled);
        tag.put(TAG_MAPPING, saveMapping());
        redstone.save(tag);
    }

    private void sync() {
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        ListTag items = new ListTag();
        ListTag data = new ListTag();
        ListTag presence = new ListTag();
        for (int slot = 0; slot < SLOTS; slot++) {
            items.add(getItem(slot).save(new CompoundTag()));
            data.add(lastData[slot] == null ? new CompoundTag() : lastData[slot]);
            int[] flags = new int[CONNECTIONS];
            for (int i = 0; i < CONNECTIONS; i++) {
                flags[i] = nodePresence[slot][i] ? 1 : 0;
            }
            presence.add(new IntArrayTag(flags));
        }
        tag.put(TAG_ITEMS, items);
        tag.put(TAG_LAST_DATA, data);
        tag.put(TAG_PRESENCE, presence);
        tag.put(TAG_MAPPING, saveMapping());
        tag.putBoolean(TAG_RELAY, relayEnabled);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        ListTag items = tag.getList(TAG_ITEMS, Tag.TAG_COMPOUND);
        ListTag data = tag.getList(TAG_LAST_DATA, Tag.TAG_COMPOUND);
        ListTag presence = tag.getList(TAG_PRESENCE, Tag.TAG_INT_ARRAY);
        for (int slot = 0; slot < SLOTS; slot++) {
            items().set(slot, slot < items.size() ? ItemStack.of(items.getCompound(slot)) : ItemStack.EMPTY);
            lastData[slot] = slot < data.size() ? data.getCompound(slot) : null;
            int[] flags = slot < presence.size() ? presence.getIntArray(slot) : new int[0];
            for (int i = 0; i < CONNECTIONS; i++) {
                nodePresence[slot][i] = i < flags.length && flags[i] != 0;
            }
        }
        loadMapping(tag);
        relayEnabled = tag.getBoolean(TAG_RELAY);
    }

    @Override
    public @Nullable net.minecraft.network.protocol.Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet) {
        handleUpdateTag(packet.getTag() == null ? new CompoundTag() : packet.getTag());
    }

    // ----------------------------------------------------------------------- //
    // Interaction

    public int slotAt(Direction face, Vec3 hit) {
        if (face != facing()) {
            return -1;
        }
        double y = hit.y - worldPosition.getY();
        int pixel = (int) (y * 16);
        int slot = ((15 - pixel) - 2) * SLOTS / 12;
        return Math.max(0, Math.min(SLOTS - 1, slot));
    }

    @Override
    public Node[] onAnalyze(ItemStack analyzer, UseOnContext context) {
        int slot = slotAt(context.getClickedFace(), context.getClickLocation());
        if (slot >= 0) {
            return getMountable(slot) instanceof Analyzable analyzable ?
                    analyzable.onAnalyze(analyzer, context) : new Node[0];
        }
        return new Node[] { sidedNode(context.getClickedFace()) };
    }

    @Override
    public net.minecraft.network.chat.Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RackMenu(id, inventory, this);
    }

    // ----------------------------------------------------------------------- //
    // Activity of servers' components, reported as the rack's, see FileSystemComponent and NetworkCard.

    @SubscribeEvent
    public static void onFileSystemAccess(FileSystemAccessEvent.Server e) {
        if (e.getBlockEntity() instanceof RackBlockEntity rack && e.getNode() != null) {
            for (int slot = 0; slot < SLOTS; slot++) {
                if (rack.getMountable(slot) instanceof RackServer server &&
                        server.componentSlot(e.getNode().address()) >= 0) {
                    server.lastFileSystemAccess = System.currentTimeMillis();
                    rack.markChanged(slot);
                } else if (rack.getMountable(slot) instanceof DiskDriveMountable drive && drive.isFloppy(e.getNode())) {
                    drive.lastAccess = System.currentTimeMillis();
                    rack.markChanged(slot);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onNetworkActivity(NetworkActivityEvent.Server e) {
        if (e.getBlockEntity() instanceof RackBlockEntity rack && e.getNode() != null) {
            for (int slot = 0; slot < SLOTS; slot++) {
                if (rack.getMountable(slot) instanceof RackServer server &&
                        server.componentSlot(e.getNode().address()) >= 0) {
                    server.lastNetworkActivity = System.currentTimeMillis();
                    rack.markChanged(slot);
                }
            }
        }
    }
}
