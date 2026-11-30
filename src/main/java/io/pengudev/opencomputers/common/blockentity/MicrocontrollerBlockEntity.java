package io.pengudev.opencomputers.common.blockentity;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.internal.Microcontroller;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.machine.Machine;
import io.pengudev.opencomputers.api.network.Analyzable;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Packet;
import io.pengudev.opencomputers.api.network.SidedEnvironment;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.common.inventory.ItemComponents;
import io.pengudev.opencomputers.common.item.data.MicrocontrollerData;
import io.pengudev.opencomputers.common.power.RfAcceptor;
import io.pengudev.opencomputers.common.redstone.RedstoneAware;
import io.pengudev.opencomputers.common.redstone.RedstoneSides;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.driver.item.DriverRedstoneCard;
import io.pengudev.opencomputers.server.machine.MachineAPIImpl;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The microcontroller: a computer with its components built in, by the assembler. Its computer is in a network of
 * its own, with its components and a "snooper" node; the networks around it only exchange network messages with
 * it, through the sides opened for that, and see a {@code microcontroller} component to control it. It draws
 * energy from them into its own buffer. Its front connects to nothing.
 */
public class MicrocontrollerBlockEntity extends BlockEntity implements Microcontroller, SidedEnvironment,
                                        Hub.Owner, Analyzable, DeviceInfo, RedstoneAware, RedstoneSides.Holder {

    private static final String TAG_INFO = "oc:info";
    private static final String TAG_OUTPUTS = "oc:outputs";
    private static final String TAG_COMPONENT_NODES = "oc:componentNodes";
    private static final String TAG_SNOOPER = "oc:snooper";
    private static final String TAG_COMPUTER = "oc:computer";
    private static final String TAG_RUNNING = "oc:running";
    private static final String TAG_ERROR = "oc:error";

    private MicrocontrollerData data = new MicrocontrollerData();
    private @Nullable ItemComponents components;
    private @Nullable Machine machine;
    private @Nullable CompoundTag pendingMachineNbt;

    private final Hub hub;
    private final Node snooper;
    private final Node[] componentNodes = new Node[6];
    private final boolean[] outputSides = { true, true, true, true, true, true };
    private final RedstoneSides redstone = new RedstoneSides(this, this::toGlobal, this::toLocal, change -> {
        if (machine != null && machine.node() != null) {
            machine.node().sendToNeighbors("redstone.changed", change);
        }
    });

    private boolean addedToNetwork;
    private boolean unloading;
    private boolean running;
    private boolean errored;

    private final RfAcceptor rfAcceptor = new RfAcceptor(
            side -> machine == null ? null : machine.node(), this::getLevel,
            () -> ConfigModules.get(PowerConfig.class).caseRate(0));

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

    public MicrocontrollerBlockEntity(BlockPos pos, BlockState state) {
        super(OCBlockEntities.MICROCONTROLLER.get(), pos, state);
        hub = new Hub(this, side -> side != facing(), 0, 1, 1, 1);
        snooper = NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network)
                .withComponent("microcontroller")
                .withConnector(ConfigModules.get(PowerConfig.class).microcontrollerBuffer)
                .create();
        for (Direction side : Direction.values()) {
            componentNodes[side.get3DDataValue()] = NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network)
                    .withComponent("microcontroller")
                    .create();
        }
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return Map.of(
                DeviceAttribute.Class, DeviceClass.System,
                DeviceAttribute.Description, "Microcontroller",
                DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                DeviceAttribute.Product, "Cubicle",
                DeviceAttribute.Capacity, String.valueOf(data.components.size()));
    }

    public MicrocontrollerData data() {
        return data;
    }

    public boolean isRunning() {
        return running;
    }

    public boolean hasErrored() {
        return errored;
    }

    private boolean isServer() {
        return level != null && !level.isClientSide();
    }

    private ItemComponents components() {
        if (components == null) {
            components = new ItemComponents(this, Microcontroller.class,
                    () -> machine == null ? null : machine.node(), data.components.size());
            for (int i = 0; i < data.components.size(); i++) {
                components.items().set(i, data.components.get(i));
            }
        }
        return components;
    }

    private @Nullable Machine ensureMachine() {
        if (machine == null && isServer()) {
            machine = MachineAPIImpl.INSTANCE.create(this);
            if (machine.node() instanceof Connector connector) {
                connector.setLocalBufferSize(0);
            }
            machine.setCostPerTick(ConfigModules.get(PowerConfig.class).microcontrollerCost);
            if (pendingMachineNbt != null) {
                machine.load(pendingMachineNbt);
                pendingMachineNbt = null;
            }
        }
        return machine;
    }

    public void loadFromStack(ItemStack stack) {
        data = new MicrocontrollerData(stack);
        components = null;
        if (snooper instanceof Connector connector) {
            connector.changeBuffer(data.storedEnergy - connector.localBuffer());
        }
        setChanged();
    }

    public ItemStack createItemStack() {
        if (components != null && isServer()) {
            components.saveAll();
        }
        if (snooper instanceof Connector connector) {
            data.storedEnergy = (int) connector.localBuffer();
        }
        return data.createItemStack();
    }

    // ----------------------------------------------------------------------- //
    // Ticking

    public void serverTick() {
        Machine machine = ensureMachine();
        if (!addedToNetwork) {
            addedToNetwork = true;
            ensureInternalNetwork();
            NetworkAPIImpl.INSTANCE.joinOrCreateNetwork(this);
        }
        redstone.tick();
        PowerConfig power = ConfigModules.get(PowerConfig.class);
        if (level.getGameTime() % (long) power.tickFrequency == 0 && snooper instanceof Connector internal) {
            for (Connector outside : hub.connectors()) {
                double demand = internal.globalBufferSize() - internal.globalBuffer();
                if (demand <= 0) {
                    break;
                }
                double available = demand + outside.changeBuffer(-demand);
                double rejected = internal.changeBuffer(available);
                outside.changeBuffer(rejected);
            }
        }
        machine.update();
        boolean nowRunning = machine.isRunning();
        boolean nowErrored = machine.lastError() != null;
        if (nowRunning != running || nowErrored != errored) {
            running = nowRunning;
            errored = nowErrored;
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
        redstone.setOutputEnabled(nowRunning && hasRedstoneCard());
        components().update();
    }

    private boolean hasRedstoneCard() {
        return data.components.stream().anyMatch(DriverRedstoneCard.INSTANCE::worksWith);
    }

    private void ensureInternalNetwork() {
        Machine machine = ensureMachine();
        if (machine != null && machine.node() != null && machine.node().network() == null) {
            NetworkAPIImpl.INSTANCE.joinNewNetwork(machine.node());
            machine.node().connect(snooper);
        }
    }

    // ----------------------------------------------------------------------- //
    // Network messages between the internal network and the ones around

    @Override
    public void onPlugConnected(Hub.Plug plug) {
        ensureInternalNetwork();
        Node component = componentNodes[plug.side.get3DDataValue()];
        if (plug.isPrimary()) {
            plug.node.connect(component);
        } else if (component != null) {
            component.remove();
        }
    }

    @Override
    public void onPlugDisconnected(Hub.Plug plug, Node node) {
        Node component = componentNodes[plug.side.get3DDataValue()];
        if (node == plug.node) {
            if (component != null) {
                component.remove();
            }
        } else if (plug.isPrimary()) {
            plug.node.connect(component);
        }
    }

    @Override
    public void onPacket(Hub.Plug plug, Packet packet) {
        snooper.sendToReachable("network.message", packet);
    }

    @Override
    public void relay(@Nullable Direction source, Packet packet) {}

    @Override
    public void onMessage(Message message) {
        if (message.name().equals("network.message") && message.source().network() == snooper.network()) {
            for (Direction side : Direction.values()) {
                Node node = sidedNode(side);
                if (outputSides[side.get3DDataValue()] && node != null) {
                    node.sendToReachable(message.name(), message.data());
                }
            }
        }
    }

    @Override
    public @Nullable Node node() {
        return null;
    }

    @Override
    public @Nullable Node sidedNode(Direction side) {
        return hub.sidedNode(side);
    }

    @Override
    public boolean canConnect(Direction side) {
        return side != facing();
    }

    @Override
    public void onConnect(Node node) {}

    @Override
    public void onDisconnect(Node node) {}

    // ----------------------------------------------------------------------- //
    // The microcontroller component

    @Callback(doc = "function():boolean -- Starts the microcontroller. Returns true if the state changed.")
    public Object[] start(Context context, Arguments args) {
        Machine machine = ensureMachine();
        return new Object[] { machine != null && !machine.isPaused() && machine.start() };
    }

    @Callback(doc = "function():boolean -- Stops the microcontroller. Returns true if the state changed.")
    public Object[] stop(Context context, Arguments args) {
        Machine machine = ensureMachine();
        return new Object[] { machine != null && machine.stop() };
    }

    @Callback(direct = true, doc = "function():boolean -- Returns whether the microcontroller is running.")
    public Object[] isRunning(Context context, Arguments args) {
        return new Object[] { machine != null && machine.isRunning() };
    }

    @Callback(direct = true,
              doc = "function():string -- Returns the reason the microcontroller crashed, if applicable.")
    public Object[] lastError(Context context, Arguments args) {
        return new Object[] { machine == null ? null : machine.lastError() };
    }

    private Direction checkSide(Arguments args) {
        int side = args.checkInteger(0);
        if (side < 0 || side > 5 || Direction.from3DDataValue(side) == facing()) {
            throw new IllegalArgumentException("invalid side");
        }
        return Direction.from3DDataValue(side);
    }

    @Callback(direct = true,
              doc = "function(side:number):boolean -- Get whether network messages are sent via the specified side.")
    public synchronized Object[] isSideOpen(Context context, Arguments args) {
        return new Object[] { outputSides[checkSide(args).get3DDataValue()] };
    }

    @Callback(doc = "function(side:number, open:boolean):boolean -- Set whether network messages are sent via the specified side.")
    public synchronized Object[] setSideOpen(Context context, Arguments args) {
        Direction side = checkSide(args);
        boolean old = outputSides[side.get3DDataValue()];
        outputSides[side.get3DDataValue()] = args.checkBoolean(1);
        setChanged();
        return new Object[] { old };
    }

    // ----------------------------------------------------------------------- //
    // Hot-swapping the EEPROM

    public ItemStack changeEEPROM(ItemStack eeprom) {
        int index = -1;
        for (int i = 0; i < data.components.size(); i++) {
            if (data.components.get(i).is(eeprom.getItem())) {
                index = i;
            }
        }
        if (index < 0) {
            index = data.components.size() - 1;
        }
        ItemStack old = data.components.get(index);
        ItemComponents components = components();
        if (!old.isEmpty()) {
            components.removed(index, old);
        }
        data.components.set(index, eeprom);
        components.added(index, eeprom);
        if (machine != null) {
            machine.onHostChanged();
        }
        setChanged();
        return old;
    }

    // ----------------------------------------------------------------------- //
    // MachineHost, EnvironmentHost, Rotatable, Tiered

    @Override
    public @Nullable Machine machine() {
        return machine;
    }

    @Override
    public Iterable<ItemStack> internalComponents() {
        List<ItemStack> result = new ArrayList<>();
        for (ItemStack stack : data.components) {
            if (!stack.isEmpty()) {
                result.add(stack);
            }
        }
        return result;
    }

    @Override
    public int componentSlot(String address) {
        return components == null ? -1 : components.componentSlot(address);
    }

    @Override
    public void onMachineConnect(Node node) {
        if (machine != null && node == machine.node()) {
            components().connect();
        }
    }

    @Override
    public void onMachineDisconnect(Node node) {
        if (machine != null && node == machine.node() && components != null) {
            components.disconnect();
        }
    }

    @Override
    public Level level() {
        return level;
    }

    @Override
    public double xPosition() {
        return worldPosition.getX() + 0.5;
    }

    @Override
    public double yPosition() {
        return worldPosition.getY() + 0.5;
    }

    @Override
    public double zPosition() {
        return worldPosition.getZ() + 0.5;
    }

    @Override
    public void markDirty() {
        if (level != null && level.getServer() != null) {
            level.getServer().execute(this::setChanged);
        }
    }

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

    @Override
    public int tier() {
        return data.tier;
    }

    // ----------------------------------------------------------------------- //
    // RedstoneAware, for redstone cards

    @Override
    public RedstoneSides redstone() {
        return redstone;
    }

    @Override
    public int getInput(Direction side) {
        return redstone.getInput(side);
    }

    @Override
    public int getOutput(Direction side) {
        return redstone.getOutput(side);
    }

    @Override
    public boolean setOutput(Direction side, int value) {
        return redstone.setOutput(side, value);
    }

    @Override
    public int getBundledInput(Direction side, int color) {
        return redstone.getBundledInput(side, color);
    }

    @Override
    public int getBundledOutput(Direction side, int color) {
        return redstone.getBundledOutput(side, color);
    }

    @Override
    public boolean setBundledOutput(Direction side, int[] values) {
        return redstone.setBundledOutput(side, values);
    }

    @Override
    public BlockPos redstonePosition() {
        return worldPosition;
    }

    // ----------------------------------------------------------------------- //

    @Override
    public Node[] onAnalyze(ItemStack analyzer, UseOnContext context) {
        Direction side = context.getClickedFace();
        if (side != facing()) {
            return new Node[] { componentNodes[side.get3DDataValue()] };
        }
        return machine == null ? new Node[0] : new Node[] { machine.node() };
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
        if (snooper != null) {
            snooper.remove();
        }
        if (machine != null && machine.node() != null) {
            machine.node().remove();
        }
    }

    @Override
    public void onChunkUnloaded() {
        unloading = true;
        super.onChunkUnloaded();
        removeNodes();
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (machine != null && !unloading) {
            machine.stop();
        }
        removeNodes();
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        data = new MicrocontrollerData();
        data.load(tag.getCompound(TAG_INFO));
        components = null;
        byte outputs = tag.contains(TAG_OUTPUTS) ? tag.getByte(TAG_OUTPUTS) : (byte) 0x3F;
        for (int i = 0; i < 6; i++) {
            outputSides[i] = (outputs & (1 << i)) != 0;
        }
        ListTag nodes = tag.getList(TAG_COMPONENT_NODES, Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(nodes.size(), componentNodes.length); i++) {
            if (componentNodes[i] != null) {
                componentNodes[i].load(nodes.getCompound(i));
            }
        }
        if (snooper != null) {
            snooper.load(tag.getCompound(TAG_SNOOPER));
        }
        hub.load(tag);
        redstone.load(tag);
        if (machine != null) {
            machine.load(tag.getCompound(TAG_COMPUTER));
        } else {
            pendingMachineNbt = tag.getCompound(TAG_COMPUTER);
        }
        running = tag.getBoolean(TAG_RUNNING);
        errored = tag.getBoolean(TAG_ERROR);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (components != null && isServer()) {
            components.saveAll();
        }
        CompoundTag info = new CompoundTag();
        data.save(info);
        tag.put(TAG_INFO, info);
        byte outputs = 0;
        for (int i = 0; i < 6; i++) {
            if (outputSides[i]) {
                outputs |= (byte) (1 << i);
            }
        }
        tag.putByte(TAG_OUTPUTS, outputs);
        ListTag nodes = new ListTag();
        for (Node node : componentNodes) {
            CompoundTag nodeTag = new CompoundTag();
            if (node != null) {
                node.save(nodeTag);
            }
            nodes.add(nodeTag);
        }
        tag.put(TAG_COMPONENT_NODES, nodes);
        if (snooper != null) {
            CompoundTag snooperTag = new CompoundTag();
            snooper.save(snooperTag);
            tag.put(TAG_SNOOPER, snooperTag);
        }
        hub.save(tag);
        redstone.save(tag);
        if (machine != null) {
            CompoundTag machineTag = new CompoundTag();
            machine.save(machineTag);
            tag.put(TAG_COMPUTER, machineTag);
        } else if (pendingMachineNbt != null) {
            tag.put(TAG_COMPUTER, pendingMachineNbt);
        }
        tag.putBoolean(TAG_RUNNING, running);
        tag.putBoolean(TAG_ERROR, errored);
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        CompoundTag info = new CompoundTag();
        data.save(info);
        tag.put(TAG_INFO, info);
        tag.putBoolean(TAG_RUNNING, running);
        tag.putBoolean(TAG_ERROR, errored);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        data = new MicrocontrollerData();
        data.load(tag.getCompound(TAG_INFO));
        running = tag.getBoolean(TAG_RUNNING);
        errored = tag.getBoolean(TAG_ERROR);
    }

    @Override
    public @Nullable net.minecraft.network.protocol.Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet) {
        handleUpdateTag(packet.getTag() == null ? new CompoundTag() : packet.getTag());
    }
}
