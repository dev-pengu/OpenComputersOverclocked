package io.pengudev.opencomputers.common.robot;

import io.pengudev.opencomputers.api.driver.Item;
import io.pengudev.opencomputers.api.driver.item.Container;
import io.pengudev.opencomputers.api.driver.item.Inventory;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.event.RobotMoveEvent;
import io.pengudev.opencomputers.api.internal.MultiTank;
import io.pengudev.opencomputers.api.machine.Machine;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.common.agent.AgentHost;
import io.pengudev.opencomputers.common.agent.AgentInventory;
import io.pengudev.opencomputers.common.agent.AgentPlayer;
import io.pengudev.opencomputers.common.agent.BlockBreaking;
import io.pengudev.opencomputers.common.blockentity.ComputerUsers;
import io.pengudev.opencomputers.common.blockentity.RobotBlockEntity;
import io.pengudev.opencomputers.common.inventory.ItemComponents;
import io.pengudev.opencomputers.common.item.ClientItemData;
import io.pengudev.opencomputers.common.item.data.RobotData;
import io.pengudev.opencomputers.common.redstone.RedstoneAware;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.IntegrationConfig;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.config.module.RobotConfig;
import io.pengudev.opencomputers.server.component.Keyboard;
import io.pengudev.opencomputers.server.component.RobotComponent;
import io.pengudev.opencomputers.server.component.ScreenTextBuffer;
import io.pengudev.opencomputers.server.driver.DriverRegistry;
import io.pengudev.opencomputers.server.driver.item.DriverKeyboard;
import io.pengudev.opencomputers.server.driver.item.DriverRedstoneCard;
import io.pengudev.opencomputers.server.driver.item.DriverScreen;
import io.pengudev.opencomputers.server.machine.MachineSupport;
import io.pengudev.opencomputers.util.ItemStacks;
import io.pengudev.opencomputers.util.Reach;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidTank;
import net.minecraftforge.fluids.capability.IFluidHandler;

import lombok.Getter;
import lombok.Setter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * A robot: a computer that moves. Its state lives here rather than in its block entity, since a robot gets a new
 * block entity each time it moves, see {@link RobotBlockEntity}; this object is handed over, so its computer keeps
 * running. Its computer is in a network of its own, with its components and its {@code robot} component; the block
 * entity is its presence in the world's network.
 * <p>
 * Its inventory: slot 0 is the tool, 1-3 what's in its containers, then its main inventory, as
 * large as its inventory upgrades allow (up to 64 slots). Its components are fixed when it's assembled.
 */
public final class Robot implements io.pengudev.opencomputers.api.internal.Robot, AgentHost, RedstoneAware,
                         ComputerUsers.Host {

    public static final int EQUIPMENT_SLOTS = 4;
    public static final int MAX_INVENTORY = 64;
    public static final int SIZE = EQUIPMENT_SLOTS + MAX_INVENTORY;

    private static final String TAG_DATA = "oc:info";
    private static final String TAG_INVENTORY = "oc:inventory";
    private static final String TAG_ROBOT = "oc:robot";
    private static final String TAG_COMPUTER = "oc:computer";
    private static final String TAG_OWNER = "oc:owner";
    private static final String TAG_OWNER_UUID = "oc:ownerUuid";
    private static final String TAG_SELECTED_SLOT = "oc:selectedSlot";
    private static final String TAG_SELECTED_TANK = "oc:selectedTank";
    private static final String TAG_FACING = "oc:facing";
    private static final String TAG_RUNNING = "oc:running";
    private static final String TAG_ERROR = "oc:error";
    private static final String TAG_ANIMATION = "oc:animation";

    @Setter
    private RobotBlockEntity proxy;
    private RobotData data = new RobotData();

    private final MachineSupport support = new MachineSupport(this, TAG_COMPUTER)
            .costPerTick(power -> power.robotCost)
            .ownsNoEnergy();
    private final ComputerUsers users = new ComputerUsers();
    private @Nullable RobotComponent bot;
    private @Nullable ItemComponents components;
    private @Nullable AgentPlayer player;
    private final BlockBreaking breaking = new BlockBreaking(this);
    private @Nullable CompoundTag pendingBotNbt;

    private final AgentInventory inventory = new AgentInventory(new InventoryListener(), EQUIPMENT_SLOTS,
            MAX_INVENTORY);

    private Direction facing = Direction.SOUTH;
    private int selectedTank;
    private String ownerName;
    private UUID ownerUUID;

    @Getter
    private boolean running;
    private boolean errored;
    private double globalBuffer;
    private double globalBufferSize;

    private final Animation animation = new Animation();
    private UUID id = UUID.randomUUID();
    private boolean clientTicked;

    public Robot(RobotBlockEntity proxy) {
        this.proxy = proxy;
        IntegrationConfig integration = ConfigModules.get(IntegrationConfig.class);
        ownerName = integration.fakePlayerName;
        ownerUUID = integration.fakePlayerProfile().getId();
    }

    // ----------------------------------------------------------------------- //

    public RobotBlockEntity proxy() {
        return proxy;
    }

    /** The users as known on the client. */
    public ComputerUsers users() {
        return users;
    }

    @Override
    public void onUsersChanged() {
        Machine machine = support.machine();
        if (machine != null) {
            ComputerUsers.send(proxy.getLevel(), proxy.getBlockPos(), machine);
        }
    }

    @Override
    public BlockPos pos() {
        return proxy.getBlockPos();
    }

    @Override
    public Level level() {
        return proxy.getLevel();
    }

    private boolean isServer() {
        return level() != null && !level().isClientSide();
    }

    @Override
    public double xPosition() {
        return pos().getX() + 0.5;
    }

    @Override
    public double yPosition() {
        return pos().getY() + 0.5;
    }

    @Override
    public double zPosition() {
        return pos().getZ() + 0.5;
    }

    @Override
    public void markDirty() {
        proxy.markChanged();
    }

    public RobotData data() {
        return data;
    }

    public Animation animation() {
        return animation;
    }

    public boolean hasErrored() {
        return errored;
    }

    public double globalBuffer() {
        return globalBuffer;
    }

    public double globalBufferSize() {
        return globalBufferSize;
    }

    public boolean isCreative() {
        return data.tier == 3;
    }

    // ----------------------------------------------------------------------- //

    private @Nullable Machine ensureMachine() {
        if (!isServer()) {
            return support.machine();
        }
        if (bot == null) {
            bot = new RobotComponent(this);
            if (pendingBotNbt != null) {
                bot.load(pendingBotNbt);
                pendingBotNbt = null;
            }
        }
        return support.create();
    }

    private ItemComponents components() {
        if (components == null) {
            components = new ItemComponents(this, io.pengudev.opencomputers.api.internal.Robot.class,
                    support::node, 3 + data.components.size());
            for (int i = 0; i < 3; i++) {
                components.items().set(i, inventory.getItem(i + 1));
            }
            for (int i = 0; i < data.components.size(); i++) {
                components.items().set(3 + i, data.components.get(i));
            }
        }
        return components;
    }

    public @Nullable RobotComponent bot() {
        return bot;
    }

    public void ensureNetwork() {
        ensureMachine();
        support.joinNetwork();
    }

    // ----------------------------------------------------------------------- //

    public void serverTick() {
        animation.tick();
        ensureNetwork();
        Level level = level();
        PowerConfig power = ConfigModules.get(PowerConfig.class);
        if (level.getGameTime() % (long) power.tickFrequency == 0 && bot != null &&
                bot.node() instanceof Connector connector) {
            if (isCreative()) {
                connector.changeBuffer(Double.POSITIVE_INFINITY);
            }
            globalBuffer = connector.globalBuffer();
            globalBufferSize = connector.globalBufferSize();
            data.totalEnergy = (int) globalBuffer;
            data.robotEnergy = (int) connector.localBuffer();
        }
        boolean changed = support.update();
        components().update();
        breaking.tick();
        if (changed && (support.isRunning() != running || support.hasErrored() != errored)) {
            running = support.isRunning();
            errored = support.hasErrored();
            sync();
        }
        RobotScreens.update(this);
    }

    public void clientTick() {
        animation.tick();
        if (running) {
            net.minecraft.world.phys.Vec3 at = net.minecraft.world.phys.Vec3.atCenterOf(pos());
            BlockPos from = animation.moveFrom();
            if (animation.isMoving() && from != null) {
                float remaining = animation.remaining(0);
                at = at.add((from.getX() - pos().getX()) * remaining, (from.getY() - pos().getY()) * remaining,
                        (from.getZ() - pos().getZ()) * remaining);
            }
            net.minecraft.world.phys.Vec3 position = at;
            boolean justLoaded = !clientTicked;
            net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> io.pengudev.opencomputers.client.audio.RunningSounds.keepAlive(id, position,
                            justLoaded));
        }
        clientTicked = true;
    }

    public void sync() {
        Level level = level();
        if (level != null && !level.isClientSide()) {
            proxy.setChanged();
            level.sendBlockUpdated(pos(), proxy.getBlockState(), proxy.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    // ----------------------------------------------------------------------- //

    public boolean move(Direction direction) {
        Level level = level();
        BlockPos oldPos = pos();
        BlockPos newPos = oldPos.relative(direction);
        if (!level.isLoaded(newPos)) {
            return false;
        }
        if (MinecraftForge.EVENT_BUS.post(new RobotMoveEvent.Pre(this, direction))) {
            return false;
        }
        BlockState replaced = level.getBlockState(newPos);
        RobotBlockEntity oldProxy = proxy;
        CompoundTag redstone = new CompoundTag();
        oldProxy.redstone().save(redstone);
        RobotBlockEntity.MOVING.set(this);
        try {
            if (!level.setBlock(newPos, OCBlocks.ROBOT.get().defaultBlockState(), Block.UPDATE_ALL) ||
                    proxy == oldProxy) {
                return false;
            }
        } finally {
            RobotBlockEntity.MOVING.remove();
        }
        proxy.redstone().load(redstone);
        oldProxy.setMovedAway();
        level.setBlock(oldPos, OCBlocks.ROBOT_AFTERIMAGE.get().defaultBlockState(), Block.UPDATE_ALL);
        if (!replaced.isAir() && replaced.getFluidState().isEmpty()) {
            level.levelEvent(2001, newPos, Block.getId(replaced));
        }
        int ticks = Math.max((int) (RobotConfig.delay(ConfigModules.get(RobotConfig.class).moveDelay) * 20), 1);
        animation.move(oldPos, ticks);
        sync();
        proxy.redstone().checkInputChanged();
        MinecraftForge.EVENT_BUS.post(new RobotMoveEvent.Post(this, direction));
        return true;
    }

    public void turn(boolean clockwise) {
        facing = clockwise ? facing.getClockWise() : facing.getCounterClockWise();
        animation.turn(clockwise ? 1 : -1,
                (int) (RobotConfig.delay(ConfigModules.get(RobotConfig.class).turnDelay) * 20));
        sync();
    }

    @Override
    public void animateSwing(double seconds) {
        if (!inventory.tool().isEmpty()) {
            animation.swing((int) (seconds * 20));
            sync();
        }
    }

    public void setFacing(Direction facing) {
        if (facing.getAxis().isHorizontal()) {
            this.facing = facing;
        }
    }

    @Override
    public Direction facing() {
        return facing;
    }

    @Override
    public Direction toGlobal(Direction value) {
        return io.pengudev.opencomputers.common.blockentity.Rotation.toGlobal(facing, value);
    }

    @Override
    public Direction toLocal(Direction value) {
        return io.pengudev.opencomputers.common.blockentity.Rotation.toLocal(facing, value);
    }

    public void setLightColor(int color) {
        data.lightColor = color & 0xFFFFFF;
        sync();
    }

    // ----------------------------------------------------------------------- //
    // Inventory

    @Override
    public AgentInventory inventory() {
        return inventory;
    }

    @Override
    public BlockBreaking breaking() {
        return breaking;
    }

    public @Nullable Slot containerSlotType(int slot) {
        ItemStack container = slot >= 1 && slot <= data.containers.size() ? data.containers.get(slot - 1) :
                ItemStack.EMPTY;
        return installedDriverFor(container) instanceof Container driver ? driver.providedSlot(container) : null;
    }

    public int containerSlotTier(int slot) {
        ItemStack container = slot >= 1 && slot <= data.containers.size() ? data.containers.get(slot - 1) :
                ItemStack.EMPTY;
        return installedDriverFor(container) instanceof Container driver ? driver.providedTier(container) : -1;
    }

    private static @Nullable Item installedDriverFor(ItemStack stack) {
        return stack.isEmpty() ? null :
                DriverRegistry.INSTANCE.installedDriverFor(stack, io.pengudev.opencomputers.api.internal.Robot.class);
    }

    private static @Nullable Item driverFor(ItemStack stack) {
        return stack.isEmpty() ? null :
                DriverRegistry.INSTANCE.driverFor(stack, io.pengudev.opencomputers.api.internal.Robot.class);
    }

    public void updateInventorySize() {
        int size = 0;
        for (int slot = 1; slot < EQUIPMENT_SLOTS; slot++) {
            size += inventoryCapacity(inventory.getItem(slot));
        }
        for (ItemStack part : data.components) {
            size += inventoryCapacity(part);
        }
        inventory.setInventorySize(size);
    }

    private static int inventoryCapacity(ItemStack part) {
        return installedDriverFor(part) instanceof Inventory driver ? driver.inventoryCapacity(part) : 0;
    }

    @Override
    public void spawnStack(ItemStack stack, @Nullable Direction direction) {
        Level level = level();
        if (stack.isEmpty() || level == null) {
            return;
        }
        BlockPos at = direction == null ? pos() : pos().relative(direction);
        ItemEntity entity = new ItemEntity(level, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, stack.copy());
        if (direction != null) {
            entity.setDeltaMovement(direction.getStepX() * 0.1, direction.getStepY() * 0.1, direction.getStepZ() * 0.1);
        }
        entity.setPickUpDelay(10);
        level.addFreshEntity(entity);
    }

    /** What its inventory's changes mean to a robot: container slots hold components, the tool is drawn. */
    private final class InventoryListener implements AgentInventory.Listener {

        @Override
        public boolean canEquip(int slot, ItemStack stack) {
            if (slot == AgentInventory.TOOL_SLOT) {
                return true;
            }
            Slot type = containerSlotType(slot);
            Item driver = driverFor(stack);
            return type != null && driver != null && driver != DriverScreen.INSTANCE &&
                    driver != DriverKeyboard.INSTANCE && driver.slot(stack) == type &&
                    driver.tier(stack) <= containerSlotTier(slot);
        }

        @Override
        public void onEquipmentChanged(int slot, ItemStack old, ItemStack stack) {
            if (slot == AgentInventory.TOOL_SLOT) {
                sync();
                return;
            }
            if (!isServer()) {
                return;
            }
            if (containerSlotType(slot) == Slot.OCSlot.Floppy && old.isEmpty() != stack.isEmpty()) {
                level().playSound(null, pos(), stack.isEmpty() ?
                        io.pengudev.opencomputers.common.registry.OCSounds.FLOPPY_EJECT.get() :
                        io.pengudev.opencomputers.common.registry.OCSounds.FLOPPY_INSERT.get(),
                        net.minecraft.sounds.SoundSource.BLOCKS, 1, 1);
            }
            boolean existed = components != null;
            ItemComponents components = components();
            if (existed) {
                if (!old.isEmpty()) {
                    components.removed(slot - 1, old);
                }
                if (!stack.isEmpty()) {
                    linkScreen(components.added(slot - 1, stack));
                }
            }
            Machine machine = support.machine();
            if (machine != null) {
                machine.onHostChanged();
            }
            updateInventorySize();
        }

        @Override
        public void onInventoryChanged(int slot) {
            Machine machine = support.machine();
            if (machine != null && isServer()) {
                machine.signal("inventory_changed", slot + 1);
            }
        }

        @Override
        public void onOverflow(ItemStack stack) {
            if (isServer()) {
                spawnStack(stack, null);
            }
        }

        @Override
        public boolean stillValid(Player player) {
            return Robot.this.stillValid(player);
        }

        @Override
        public void markDirty() {
            Robot.this.markDirty();
        }
    }

    // ----------------------------------------------------------------------- //
    // Agent

    @Override
    public MultiTank tank() {
        return new MultiTank() {

            @Override
            public int tankCount() {
                return tanks().size();
            }

            @Override
            public IFluidTank getFluidTank(int index) {
                List<IFluidTank> tanks = tanks();
                return index >= 0 && index < tanks.size() ? tanks.get(index) : null;
            }
        };
    }

    private List<IFluidTank> tanks() {
        List<IFluidTank> result = new ArrayList<>();
        if (components != null) {
            for (ManagedEnvironment component : components.components()) {
                if (component instanceof IFluidTank tank) {
                    result.add(tank);
                }
            }
        }
        return result;
    }

    @Override
    public int selectedTank() {
        return selectedTank;
    }

    @Override
    public void setSelectedTank(int index) {
        selectedTank = index;
    }

    @Override
    public FakePlayer player() {
        if (player == null) {
            player = new AgentPlayer((ServerLevel) level(), this);
        }
        player.updatePosition(facing, facing);
        return player;
    }

    @Override
    public String name() {
        return data.name;
    }

    @Override
    public void setName(String name) {
        data.name = name;
        markDirty();
    }

    @Override
    public String ownerName() {
        return ownerName;
    }

    @Override
    public UUID ownerUUID() {
        return ownerUUID;
    }

    public void setOwner(Player placer) {
        if (placer instanceof AgentPlayer agent) {
            ownerName = agent.agent().ownerName();
            ownerUUID = agent.agent().ownerUUID();
        } else {
            ownerName = placer.getName().getString();
            ownerUUID = placer.getUUID();
        }
        player = null;
    }

    @Override
    public int tier() {
        return data.tier;
    }

    // ----------------------------------------------------------------------- //
    // MachineHost

    @Override
    public @Nullable Machine machine() {
        return support.machine();
    }

    @Override
    public Iterable<ItemStack> internalComponents() {
        return ItemStacks.copyNonEmpty(components().items());
    }

    @Override
    public int componentSlot(String address) {
        int index = components == null ? -1 : components.componentSlot(address);
        return index < 0 ? -1 : index < 3 ? index + 1 : SIZE + index - 3;
    }

    @Override
    public void onMachineConnect(Node node) {
        if (!support.onMachineConnect(node)) {
            return;
        }
        if (bot != null) {
            bot.connectTo(node);
        }
        ItemComponents components = components();
        components.connect();
        for (ManagedEnvironment component : components.components()) {
            linkScreen(component);
        }
    }

    @Override
    public void onMachineDisconnect(Node node) {
        if (support.isMachineNode(node)) {
            if (bot != null) {
                bot.disconnect();
            }
            if (components != null) {
                components.disconnect();
            }
        }
    }

    private void linkScreen(@Nullable ManagedEnvironment added) {
        if (!(added instanceof ScreenTextBuffer) && !(added instanceof Keyboard) || components == null) {
            return;
        }
        for (ManagedEnvironment other : components.components()) {
            if (other != added && added.node() != null && other.node() != null &&
                    (other instanceof ScreenTextBuffer || other instanceof Keyboard) &&
                    other.getClass() != added.getClass()) {
                added.node().connect(other.node());
            }
        }
    }

    public @Nullable ScreenTextBuffer screen() {
        if (components != null) {
            for (ManagedEnvironment component : components.components()) {
                if (component instanceof ScreenTextBuffer buffer) {
                    return buffer;
                }
            }
        }
        return null;
    }

    public boolean hasKeyboard() {
        return ItemStacks.anyWorksWith(components().items(), DriverKeyboard.INSTANCE);
    }

    public boolean hasRedstoneCard() {
        return ItemStacks.anyWorksWith(components().items(), DriverRedstoneCard.INSTANCE);
    }

    // ----------------------------------------------------------------------- //
    // Redstone, for redstone cards: that of its block entity.

    @Override
    public int getInput(Direction side) {
        return proxy.redstone().getInput(side);
    }

    @Override
    public int getOutput(Direction side) {
        return proxy.redstone().getOutput(side);
    }

    @Override
    public boolean setOutput(Direction side, int value) {
        return proxy.redstone().setOutput(side, value);
    }

    @Override
    public int getBundledInput(Direction side, int color) {
        return proxy.redstone().getBundledInput(side, color);
    }

    @Override
    public int getBundledOutput(Direction side, int color) {
        return proxy.redstone().getBundledOutput(side, color);
    }

    @Override
    public boolean setBundledOutput(Direction side, int[] values) {
        return proxy.redstone().setBundledOutput(side, values);
    }

    @Override
    public BlockPos redstonePosition() {
        return pos();
    }

    // ----------------------------------------------------------------------- //
    // Environment (its computer's node) and api.internal.Robot

    @Override
    public @Nullable Node node() {
        return support.node();
    }

    @Override
    public void onConnect(Node node) {}

    @Override
    public void onDisconnect(Node node) {}

    @Override
    public void onMessage(Message message) {}

    @Override
    public int componentCount() {
        return data.components.size();
    }

    @Override
    public io.pengudev.opencomputers.api.network.Environment getComponentInSlot(int index) {
        return components == null ? null : components.component(index);
    }

    @Override
    public void synchronizeSlot(int slot) {
        if (components != null && isServer()) {
            components.saveAll();
        }
        markDirty();
        sync();
    }

    public java.util.List<ItemStack> upgradeStacks() {
        java.util.List<ItemStack> stacks = new java.util.ArrayList<>(data.components);
        for (int slot = 1; slot < EQUIPMENT_SLOTS; slot++) {
            stacks.add(inventory.getItem(slot));
        }
        return stacks;
    }

    @Override
    public boolean shouldAnimate() {
        return running;
    }

    // ----------------------------------------------------------------------- //
    // WorldlyContainer: the tool from its left, containers from its right, else its inventory. The slots are its
    // inventory's.

    @Override
    public int @NotNull [] getSlotsForFace(Direction side) {
        Direction local = toLocal(side);
        if (local == Direction.WEST) {
            return new int[] { AgentInventory.TOOL_SLOT };
        }
        if (local == Direction.EAST) {
            return new int[] { 1, 2, 3 };
        }
        int size = inventory.inventorySize();
        int[] slots = new int[size];
        for (int i = 0; i < size; i++) {
            slots[i] = EQUIPMENT_SLOTS + i;
        }
        return slots;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, @NotNull ItemStack stack, @Nullable Direction side) {
        return inventory.canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return true;
    }

    @Override
    public int getContainerSize() {
        return inventory.getContainerSize();
    }

    @Override
    public boolean isEmpty() {
        return inventory.isEmpty();
    }

    @Override
    public @NotNull ItemStack getItem(int slot) {
        return inventory.getItem(slot);
    }

    @Override
    public void setItem(int slot, @NotNull ItemStack stack) {
        inventory.setItem(slot, stack);
    }

    @Override
    public @NotNull ItemStack removeItem(int slot, int amount) {
        return inventory.removeItem(slot, amount);
    }

    @Override
    public @NotNull ItemStack removeItemNoUpdate(int slot) {
        return inventory.removeItemNoUpdate(slot);
    }

    @Override
    public boolean canPlaceItem(int slot, @NotNull ItemStack stack) {
        return inventory.canPlaceItem(slot, stack);
    }

    @Override
    public void setChanged() {
        markDirty();
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return !proxy.isRemoved() && Reach.canReach(player, pos()) &&
                (!isCreative() || player.isCreative()) &&
                (support.machine() == null || support.machine().canInteract(player.getName().getString()));
    }

    @Override
    public void clearContent() {
        inventory.clearContent();
    }

    // ----------------------------------------------------------------------- //
    // IFluidHandler: the selected tank.

    private @Nullable IFluidTank selected() {
        List<IFluidTank> tanks = tanks();
        return selectedTank >= 0 && selectedTank < tanks.size() ? tanks.get(selectedTank) : null;
    }

    @Override
    public int getTanks() {
        return tanks().size();
    }

    @Override
    public @NotNull FluidStack getFluidInTank(int tank) {
        List<IFluidTank> tanks = tanks();
        return tank >= 0 && tank < tanks.size() ? tanks.get(tank).getFluid() : FluidStack.EMPTY;
    }

    @Override
    public int getTankCapacity(int tank) {
        List<IFluidTank> tanks = tanks();
        return tank >= 0 && tank < tanks.size() ? tanks.get(tank).getCapacity() : 0;
    }

    @Override
    public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
        List<IFluidTank> tanks = tanks();
        return tank >= 0 && tank < tanks.size() && tanks.get(tank).isFluidValid(stack);
    }

    @Override
    public int fill(FluidStack resource, IFluidHandler.FluidAction action) {
        IFluidTank tank = selected();
        return tank == null ? 0 : tank.fill(resource, action);
    }

    @Override
    public @NotNull FluidStack drain(FluidStack resource, IFluidHandler.FluidAction action) {
        IFluidTank tank = selected();
        return tank == null ? FluidStack.EMPTY : tank.drain(resource, action);
    }

    @Override
    public @NotNull FluidStack drain(int maxDrain, IFluidHandler.FluidAction action) {
        IFluidTank tank = selected();
        return tank == null ? FluidStack.EMPTY : tank.drain(maxDrain, action);
    }

    // ----------------------------------------------------------------------- //
    // Lifecycle

    public void loadFromStack(ItemStack stack) {
        data = new RobotData(stack);
        components = null;
        Machine machine = ensureMachine();
        if (bot != null && bot.node() instanceof Connector connector) {
            connector.changeBuffer(data.robotEnergy - connector.localBuffer());
        }
        updateInventorySize();
        if (machine != null) {
            machine.onHostChanged();
        }
        markDirty();
    }

    public ItemStack createItemStack() {
        if (components != null && isServer()) {
            components.saveAll();
            data.components.clear();
            data.components.addAll(components.items().subList(3, components.items().size()));
        }
        if (bot != null && bot.node() instanceof Connector connector) {
            data.robotEnergy = (int) connector.localBuffer();
        }
        return data.createItemStack();
    }

    public void dispose(boolean stop) {
        Machine machine = support.machine();
        if (machine != null && stop) {
            machine.stop();
        }
        removeNodes();
        RobotScreens.closeAll(this);
    }

    public void removeNodes() {
        support.removeNetwork();
    }

    public void load(CompoundTag tag) {
        data = new RobotData();
        data.load(tag.getCompound(TAG_DATA));
        data.name = tag.getCompound(TAG_DATA).getString("oc:name");
        components = null;
        inventory.load(tag.getCompound(TAG_INVENTORY));
        if (tag.contains(TAG_OWNER)) {
            ownerName = tag.getString(TAG_OWNER);
        }
        if (tag.hasUUID(TAG_OWNER_UUID)) {
            ownerUUID = tag.getUUID(TAG_OWNER_UUID);
        }
        facing = Direction.from3DDataValue(tag.getByte(TAG_FACING));
        if (!facing.getAxis().isHorizontal()) {
            facing = Direction.SOUTH;
        }
        selectedTank = tag.getInt(TAG_SELECTED_TANK);
        if (tag.hasUUID("oc:id")) {
            id = tag.getUUID("oc:id");
        }
        running = tag.getBoolean(TAG_RUNNING);
        errored = tag.getBoolean(TAG_ERROR);
        animation.load(tag.getCompound(TAG_ANIMATION));
        if (bot != null) {
            bot.load(tag.getCompound(TAG_ROBOT));
        } else {
            pendingBotNbt = tag.getCompound(TAG_ROBOT);
        }
        support.load(tag);
        updateInventorySize();
        inventory.setSelectedSlot(tag.getInt(TAG_SELECTED_SLOT));
    }

    public void save(CompoundTag tag) {
        if (components != null && isServer()) {
            components.saveAll();
        }
        CompoundTag info = new CompoundTag();
        data.save(info);
        info.putString("oc:name", data.name);
        tag.put(TAG_DATA, info);
        tag.put(TAG_INVENTORY, inventory.save());
        tag.putString(TAG_OWNER, ownerName);
        tag.putUUID(TAG_OWNER_UUID, ownerUUID);
        tag.putByte(TAG_FACING, (byte) facing.get3DDataValue());
        tag.putUUID("oc:id", id);
        tag.putInt(TAG_SELECTED_SLOT, inventory.selectedSlot());
        tag.putInt(TAG_SELECTED_TANK, selectedTank);
        tag.putBoolean(TAG_RUNNING, running);
        tag.putBoolean(TAG_ERROR, errored);
        tag.put(TAG_ANIMATION, animation.save());
        if (bot != null) {
            CompoundTag botTag = new CompoundTag();
            bot.save(botTag);
            tag.put(TAG_ROBOT, botTag);
        } else if (pendingBotNbt != null) {
            tag.put(TAG_ROBOT, pendingBotNbt);
        }
        support.save(tag);
    }

    public CompoundTag saveClient() {
        CompoundTag tag = new CompoundTag();
        CompoundTag info = new CompoundTag();
        data.save(info);
        info.putString("oc:name", data.name);
        tag.put(TAG_DATA, info);
        tag.put("oc:tool", inventory.tool().save(new CompoundTag()));
        for (int i = 1; i < EQUIPMENT_SLOTS; i++) {
            tag.put("oc:container" + i, inventory.getItem(i).save(new CompoundTag()));
        }
        tag.putByte(TAG_FACING, (byte) facing.get3DDataValue());
        tag.putBoolean(TAG_RUNNING, running);
        tag.putBoolean(TAG_ERROR, errored);
        tag.putInt("oc:inventorySize", inventory.inventorySize());
        tag.putUUID("oc:id", id);
        tag.put(TAG_ANIMATION, animation.save());
        ComputerUsers.save(tag, support.machine());
        ClientItemData.strip(tag);
        return tag;
    }

    public void loadClient(CompoundTag tag) {
        users.load(tag);
        data = new RobotData();
        data.load(tag.getCompound(TAG_DATA));
        data.name = tag.getCompound(TAG_DATA).getString("oc:name");
        inventory.setItemSilently(AgentInventory.TOOL_SLOT, ItemStack.of(tag.getCompound("oc:tool")));
        for (int i = 1; i < EQUIPMENT_SLOTS; i++) {
            inventory.setItemSilently(i, ItemStack.of(tag.getCompound("oc:container" + i)));
        }
        facing = Direction.from3DDataValue(tag.getByte(TAG_FACING));
        if (!facing.getAxis().isHorizontal()) {
            facing = Direction.SOUTH;
        }
        running = tag.getBoolean(TAG_RUNNING);
        errored = tag.getBoolean(TAG_ERROR);
        inventory.setInventorySize(tag.getInt("oc:inventorySize"));
        if (tag.hasUUID("oc:id")) {
            id = tag.getUUID("oc:id");
        }
        animation.load(tag.getCompound(TAG_ANIMATION));
    }

    // ----------------------------------------------------------------------- //

    public static final class Animation {

        private int ticksLeft;
        private int ticksTotal;
        private @Nullable BlockPos moveFrom;
        private int turnAxis;
        private boolean swinging;

        void tick() {
            if (ticksLeft > 0 && --ticksLeft == 0) {
                moveFrom = null;
                turnAxis = 0;
                swinging = false;
            }
        }

        private void start(int ticks) {
            ticksTotal = Math.max(1, ticks);
            ticksLeft = ticksTotal;
            moveFrom = null;
            turnAxis = 0;
            swinging = false;
        }

        void move(BlockPos from, int ticks) {
            start(ticks + 2);
            moveFrom = from;
        }

        void turn(int axis, int ticks) {
            start(ticks);
            turnAxis = axis;
        }

        void swing(int ticks) {
            start(Math.max(ticks, 5));
            swinging = true;
        }

        public boolean isMoving() {
            return ticksLeft > 0 && moveFrom != null;
        }

        public boolean isTurning() {
            return ticksLeft > 0 && turnAxis != 0;
        }

        public boolean isSwinging() {
            return ticksLeft > 0 && swinging;
        }

        public @Nullable BlockPos moveFrom() {
            return moveFrom;
        }

        public int turnAxis() {
            return turnAxis;
        }

        public float remaining(float partialTick) {
            return ticksTotal <= 0 ? 0 : Math.max(0, (ticksLeft - partialTick) / ticksTotal);
        }

        public int ticksTotal() {
            return ticksTotal;
        }

        public int ticksLeft() {
            return ticksLeft;
        }

        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            if (ticksLeft > 0) {
                tag.putInt("left", ticksLeft);
                tag.putInt("total", ticksTotal);
                if (moveFrom != null) {
                    tag.put("from", NbtUtils.writeBlockPos(moveFrom));
                }
                tag.putInt("turn", turnAxis);
                tag.putBoolean("swing", swinging);
            }
            return tag;
        }

        void load(CompoundTag tag) {
            ticksLeft = tag.getInt("left");
            ticksTotal = tag.getInt("total");
            moveFrom = tag.contains("from", Tag.TAG_COMPOUND) ? NbtUtils.readBlockPos(tag.getCompound("from")) : null;
            turnAxis = tag.getInt("turn");
            swinging = tag.getBoolean("swing");
        }
    }
}
