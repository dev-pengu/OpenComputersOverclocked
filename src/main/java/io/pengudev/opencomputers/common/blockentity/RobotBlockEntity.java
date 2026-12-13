package io.pengudev.opencomputers.common.blockentity;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.event.RobotAnalyzeEvent;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.machine.Machine;
import io.pengudev.opencomputers.api.network.Analyzable;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Packet;
import io.pengudev.opencomputers.api.network.SidedEnvironment;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.BlockEntityEnvironment;
import io.pengudev.opencomputers.common.item.AnalyzerItem;
import io.pengudev.opencomputers.common.menu.RobotMenu;
import io.pengudev.opencomputers.common.redstone.RedstoneSides;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.common.robot.Robot;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.capability.IFluidHandler;

import lombok.Getter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Where a robot is: its presence in the world's network (its {@code robot} component there, to start and stop it
 * and name it, with the address of its computer), its inventory for hoppers and pipes, and its GUI. The robot itself
 * is a {@link Robot}, handed from block entity to block entity as it moves: the one at its new position gets it via
 * {@link #MOVING} when it's created.
 */
public class RobotBlockEntity extends BlockEntityEnvironment implements SidedEnvironment, WorldlyContainer,
                              MenuProvider, Analyzable, RedstoneSides.Holder, ComputerUsers.Holder {

    public static final ThreadLocal<Robot> MOVING = new ThreadLocal<>();

    private final Robot robot;
    private final ChangeTracker changes = new ChangeTracker(this);
    private final RedstoneSides redstone;
    /** The robot moved on, leaving this one behind. */
    @Getter
    private boolean movedAway;
    private boolean unloading;

    public RobotBlockEntity(BlockPos pos, BlockState state) {
        super(OCBlockEntities.ROBOT.get(), pos, state);
        Robot moving = MOVING.get();
        if (moving != null) {
            robot = moving;
            robot.setProxy(this);
        } else {
            robot = new Robot(this);
        }
        node = NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network)
                .withComponent("robot", Visibility.Neighbors)
                .create();
        redstone = new RedstoneSides(this, robot::toGlobal, robot::toLocal, change -> {
            Machine machine = robot.machine();
            if (machine != null && machine.node() != null) {
                machine.node().sendToNeighbors("redstone.changed", change);
            }
        });
    }

    public Robot robot() {
        return robot;
    }

    @Override
    public ComputerUsers users() {
        return robot.users();
    }

    @Override
    public @Nullable Machine machine() {
        return robot.machine();
    }

    @Override
    public RedstoneSides redstone() {
        return redstone;
    }

    public void markChanged() {
        changes.markChanged();
    }

    /** The robot moved on: this one must not stop it when removed. */
    public void setMovedAway() {
        movedAway = true;
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void serverTick() {
        changes.apply();
        robot.ensureNetwork();
        if (!addedToNetwork && node != null && node.address() == null && robot.node() != null &&
                robot.node().address() != null) {
            CompoundTag address = new CompoundTag();
            address.putString("address", robot.node().address());
            node.load(address);
        }
        super.serverTick();
        robot.serverTick();
        redstone.tick();
        redstone.setOutputEnabled(robot.isRunning() && robot.hasRedstoneCard());
    }

    public void clientTick() {
        robot.clientTick();
    }

    @Override
    public @Nullable Node sidedNode(Direction side) {
        return node;
    }

    @Override
    public boolean canConnect(Direction side) {
        return true;
    }

    // ----------------------------------------------------------------------- //
    // The robot component in the world's network

    @Callback(doc = "function():boolean -- Starts the robot. Returns true if the state changed.")
    public Object[] start(Context context, Arguments args) {
        Machine machine = robot.machine();
        return new Object[] { machine != null && !machine.isPaused() && machine.start() };
    }

    @Callback(doc = "function():boolean -- Stops the robot. Returns true if the state changed.")
    public Object[] stop(Context context, Arguments args) {
        Machine machine = robot.machine();
        return new Object[] { machine != null && machine.stop() };
    }

    @Callback(direct = true, doc = "function():boolean -- Returns whether the robot is running.")
    public Object[] isRunning(Context context, Arguments args) {
        Machine machine = robot.machine();
        return new Object[] { machine != null && machine.isRunning() };
    }

    @Callback(doc = "function(name: string):string -- Sets a new name and returns the old name. Robot must not be running")
    public Object[] setName(Context context, Arguments args) {
        String old = robot.name();
        String name = args.checkString(0);
        if (robot.isRunning()) {
            return new Object[] { null, ErrorMessage.IS_RUNNING };
        }
        robot.setName(name);
        robot.sync();
        return new Object[] { old };
    }

    @Callback(doc = "function():string -- Returns the robot name.")
    public Object[] getName(Context context, Arguments args) {
        return new Object[] { robot.name() };
    }

    @Override
    public void onMessage(Message message) {
        super.onMessage(message);
        if (message.name().equals("network.message") && message.source() != node && message.data().length == 1 &&
                message.data()[0] instanceof Packet packet && robot.bot() != null && robot.bot().node() != null) {
            robot.bot().node().sendToReachable(message.name(), packet);
        }
    }

    @Override
    public Node[] onAnalyze(ItemStack analyzer, UseOnContext context) {
        if (context.getPlayer() instanceof net.minecraft.server.level.ServerPlayer player) {
            player.sendSystemMessage(AnalyzerItem.line(AnalyzerItem.ROBOT_OWNER, robot.ownerName()));
            player.sendSystemMessage(AnalyzerItem.line(AnalyzerItem.ROBOT_NAME, robot.name()));
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new RobotAnalyzeEvent(robot, player));
        }
        return robot.node() == null ? new Node[0] : new Node[] { robot.node() };
    }

    // ----------------------------------------------------------------------- //
    // Its inventory

    @Override
    public int getContainerSize() {
        return robot.getContainerSize();
    }

    @Override
    public boolean isEmpty() {
        return robot.isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return robot.getItem(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        return robot.removeItem(slot, amount);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return robot.removeItemNoUpdate(slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        robot.setItem(slot, stack);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return robot.canPlaceItem(slot, stack);
    }

    @Override
    public boolean stillValid(Player player) {
        return robot.stillValid(player);
    }

    @Override
    public void clearContent() {
        robot.clearContent();
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return robot.getSlotsForFace(side);
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return robot.canPlaceItemThroughFace(slot, stack, side);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return robot.canTakeItemThroughFace(slot, stack, side);
    }

    private LazyOptional<IFluidHandler> fluidHandler = LazyOptional
            .of(this::robot);

    @Override
    public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> capability, @Nullable Direction side) {
        if (capability == ForgeCapabilities.FLUID_HANDLER) {
            return fluidHandler.cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        fluidHandler.invalidate();
    }

    @Override
    public @NotNull Component getDisplayName() {
        return Component.literal(robot.name());
    }

    @Override
    public AbstractContainerMenu createMenu(int id, @NotNull Inventory inventory, @NotNull Player player) {
        return new RobotMenu(id, inventory, this);
    }

    // ----------------------------------------------------------------------- //
    // Lifecycle

    @Override
    public void onChunkUnloaded() {
        unloading = true;
        super.onChunkUnloaded();
        if (robot.proxy() == this) {
            robot.removeNodes();
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (!movedAway && !unloading && robot.proxy() == this && level != null && !level.isClientSide()) {
            robot.dispose(true);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        robot.load(tag);
        redstone.load(tag);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        robot.save(tag);
        redstone.save(tag);
    }

    @Override
    public @NotNull CompoundTag getUpdateTag() {
        return robot.saveClient();
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        robot.loadClient(tag);
    }

    @Override
    public @Nullable net.minecraft.network.protocol.Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet) {
        handleUpdateTag(packet.getTag() == null ? new CompoundTag() : packet.getTag());
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).inflate(1.5);
    }
}
