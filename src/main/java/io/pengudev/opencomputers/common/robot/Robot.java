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
import io.pengudev.opencomputers.server.machine.MachineAPIImpl;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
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
import java.util.function.Consumer;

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
    private static final String TAG_EQUIPMENT = "oc:equipment";
    private static final String TAG_MAIN = "oc:main";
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

    private @Nullable Machine machine;
    private final ComputerUsers users = new ComputerUsers();
    private @Nullable RobotComponent bot;
    private @Nullable ItemComponents components;
    private @Nullable AgentPlayer player;
    private final BlockBreaking breaking = new BlockBreaking(this);
    private @Nullable CompoundTag pendingMachineNbt;
    private @Nullable CompoundTag pendingBotNbt;

    private final NonNullList<ItemStack> equipment = NonNullList.withSize(EQUIPMENT_SLOTS, ItemStack.EMPTY);
    private final NonNullList<ItemStack> main = NonNullList.withSize(MAX_INVENTORY, ItemStack.EMPTY);
    private int inventorySize;

    private Direction facing = Direction.SOUTH;
    private int selectedSlot;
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
        if (machine == null && isServer()) {
            machine = MachineAPIImpl.INSTANCE.create(this);
            machine.setCostPerTick(ConfigModules.get(PowerConfig.class).robotCost);
            bot = new RobotComponent(this);
            if (pendingBotNbt != null) {
                bot.load(pendingBotNbt);
                pendingBotNbt = null;
            }
            if (pendingMachineNbt != null) {
                machine.load(pendingMachineNbt);
                pendingMachineNbt = null;
            }
        }
        return machine;
    }

    private ItemComponents components() {
        if (components == null) {
            components = new ItemComponents(this, io.pengudev.opencomputers.api.internal.Robot.class,
                    () -> machine == null ? null : machine.node(), 3 + data.components.size());
            for (int i = 0; i < 3; i++) {
                components.items().set(i, equipment.get(i + 1));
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
        Machine machine = ensureMachine();
        if (machine != null && machine.node() != null && machine.node().network() == null) {
            NetworkAPIImpl.INSTANCE.joinNewNetwork(machine.node());
        }
    }

    // ----------------------------------------------------------------------- //

    public void serverTick() {
        animation.tick();
        Machine machine = ensureMachine();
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
        machine.update();
        components().update();
        breaking.tick();
        boolean nowRunning = machine.isRunning();
        boolean nowErrored = machine.lastError() != null;
        if (nowRunning != running || nowErrored != errored) {
            running = nowRunning;
            errored = nowErrored;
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
        if (!equipment.get(0).isEmpty()) {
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

    public NonNullList<ItemStack> equipment() {
        return equipment;
    }

    public NonNullList<ItemStack> main() {
        return main;
    }

    @Override
    public int inventorySize() {
        return inventorySize;
    }

    @Override
    public ItemStack tool() {
        return equipment.get(0);
    }

    @Override
    public void setTool(ItemStack stack) {
        setItem(0, stack);
    }

    @Override
    public ItemStack inventoryItem(int slot) {
        return slot >= 0 && slot < inventorySize ? main.get(slot) : ItemStack.EMPTY;
    }

    @Override
    public void setInventoryItem(int slot, ItemStack stack) {
        setItem(EQUIPMENT_SLOTS + slot, stack.isEmpty() ? ItemStack.EMPTY : stack);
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

    public boolean canPlace(int slot, ItemStack stack) {
        if (slot == 0) {
            return true;
        }
        if (slot < EQUIPMENT_SLOTS) {
            Slot type = containerSlotType(slot);
            Item driver = driverFor(stack);
            return type != null && driver != null && driver != DriverScreen.INSTANCE &&
                    driver != DriverKeyboard.INSTANCE && driver.slot(stack) == type &&
                    driver.tier(stack) <= containerSlotTier(slot);
        }
        return slot - EQUIPMENT_SLOTS < inventorySize;
    }

    public @NotNull ItemStack getItem(int slot) {
        if (slot < EQUIPMENT_SLOTS) {
            return equipment.get(slot);
        }
        int index = slot - EQUIPMENT_SLOTS;
        return index < MAX_INVENTORY ? main.get(index) : ItemStack.EMPTY;
    }

    public void setItem(int slot, @NotNull ItemStack stack) {
        if (slot < EQUIPMENT_SLOTS) {
            ItemStack old = equipment.get(slot);
            if (old == stack) {
                return;
            }
            if (slot > 0 && isServer()) {
                ItemComponents components = components();
                if (containerSlotType(slot) == Slot.OCSlot.Floppy && old.isEmpty() != stack.isEmpty()) {
                    level().playSound(null, pos(), stack.isEmpty() ?
                            io.pengudev.opencomputers.common.registry.OCSounds.FLOPPY_EJECT.get() :
                            io.pengudev.opencomputers.common.registry.OCSounds.FLOPPY_INSERT.get(),
                            net.minecraft.sounds.SoundSource.BLOCKS, 1, 1);
                }
                if (!old.isEmpty()) {
                    components.removed(slot - 1, old);
                }
                equipment.set(slot, stack);
                if (!stack.isEmpty()) {
                    linkScreen(components.added(slot - 1, stack));
                }
                if (machine != null) {
                    machine.onHostChanged();
                }
                updateInventorySize();
            } else {
                equipment.set(slot, stack);
            }
            if (slot == 0) {
                sync();
            }
        } else {
            main.set(slot - EQUIPMENT_SLOTS, stack);
            if (machine != null && isServer()) {
                machine.signal("inventory_changed", slot - EQUIPMENT_SLOTS + 1);
            }
        }
        markDirty();
    }

    public void updateInventorySize() {
        int size = 0;
        List<ItemStack> parts = new ArrayList<>(equipment.subList(1, EQUIPMENT_SLOTS));
        parts.addAll(data.components);
        for (ItemStack part : parts) {
            if (installedDriverFor(part) instanceof Inventory driver) {
                size += driver.inventoryCapacity(part);
            }
        }
        size = Math.min(MAX_INVENTORY, size);
        if (size == inventorySize) {
            return;
        }
        inventorySize = size;
        if (isServer()) {
            for (int i = size; i < MAX_INVENTORY; i++) {
                if (!main.get(i).isEmpty()) {
                    spawnStack(main.get(i), null);
                    main.set(i, ItemStack.EMPTY);
                }
            }
        }
        setSelectedSlot(selectedSlot);
        markDirty();
    }

    @Override
    public ItemStack insert(ItemStack stack) {
        if (stack.isEmpty() || inventorySize == 0) {
            return stack;
        }
        for (int pass = 0; pass < 2 && !stack.isEmpty(); pass++) {
            for (int i = 0; i < inventorySize && !stack.isEmpty(); i++) {
                int slot = (selectedSlot + i) % inventorySize;
                ItemStack existing = main.get(slot);
                if (pass == 0 && !existing.isEmpty() && ItemStack.isSameItemSameTags(existing, stack)) {
                    int moved = Math.min(stack.getCount(), existing.getMaxStackSize() - existing.getCount());
                    if (moved > 0) {
                        existing.grow(moved);
                        stack.shrink(moved);
                        setItem(EQUIPMENT_SLOTS + slot, existing);
                    }
                } else if (pass == 1 && existing.isEmpty()) {
                    setItem(EQUIPMENT_SLOTS + slot, stack.copy());
                    stack.setCount(0);
                }
            }
        }
        return stack;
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

    public List<ItemStack> allItems() {
        List<ItemStack> result = new ArrayList<>(equipment);
        result.addAll(main);
        return result;
    }

    // ----------------------------------------------------------------------- //
    // Agent

    private final net.minecraft.world.Container equipmentView = new RobotInventoryView(this, 0, EQUIPMENT_SLOTS);
    private final net.minecraft.world.Container mainView = new RobotInventoryView(this, EQUIPMENT_SLOTS, -1);

    @Override
    public net.minecraft.world.Container equipmentInventory() {
        return equipmentView;
    }

    @Override
    public net.minecraft.world.Container mainInventory() {
        return mainView;
    }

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
    public int selectedSlot() {
        return selectedSlot;
    }

    @Override
    public void setSelectedSlot(int index) {
        selectedSlot = Math.max(0, Math.min(Math.max(0, inventorySize - 1), index));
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
        return machine;
    }

    @Override
    public Iterable<ItemStack> internalComponents() {
        List<ItemStack> result = new ArrayList<>();
        for (ItemStack stack : components().items()) {
            if (!stack.isEmpty()) {
                result.add(stack);
            }
        }
        return result;
    }

    @Override
    public int componentSlot(String address) {
        int index = components == null ? -1 : components.componentSlot(address);
        return index < 0 ? -1 : index < 3 ? index + 1 : SIZE + index - 3;
    }

    @Override
    public void onMachineConnect(Node node) {
        if (machine == null || node != machine.node()) {
            return;
        }
        if (node instanceof Connector connector) {
            connector.setLocalBufferSize(0);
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
        if (machine != null && node == machine.node()) {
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
        for (ItemStack stack : internalComponents()) {
            if (DriverKeyboard.INSTANCE.worksWith(stack)) {
                return true;
            }
        }
        return false;
    }

    public boolean hasRedstoneCard() {
        for (ItemStack stack : internalComponents()) {
            if (DriverRedstoneCard.INSTANCE.worksWith(stack)) {
                return true;
            }
        }
        return false;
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
        return machine == null ? null : machine.node();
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
        stacks.addAll(equipment.subList(1, EQUIPMENT_SLOTS));
        return stacks;
    }

    @Override
    public boolean shouldAnimate() {
        return running;
    }

    // ----------------------------------------------------------------------- //
    // WorldlyContainer: the tool from its left, containers from its right, else its inventory.

    @Override
    public int @NotNull [] getSlotsForFace(Direction side) {
        Direction local = toLocal(side);
        if (local == Direction.WEST) {
            return new int[] { 0 };
        }
        if (local == Direction.EAST) {
            return new int[] { 1, 2, 3 };
        }
        int[] slots = new int[inventorySize];
        for (int i = 0; i < inventorySize; i++) {
            slots[i] = EQUIPMENT_SLOTS + i;
        }
        return slots;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, @NotNull ItemStack stack, @Nullable Direction side) {
        return canPlace(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return true;
    }

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    @Override
    public boolean isEmpty() {
        return equipment.stream().allMatch(ItemStack::isEmpty) && main.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public @NotNull ItemStack removeItem(int slot, int amount) {
        ItemStack stack = getItem(slot);
        if (stack.isEmpty() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        if (slot > 0 && slot < EQUIPMENT_SLOTS || amount >= stack.getCount()) {
            setItem(slot, ItemStack.EMPTY);
            return stack;
        }
        ItemStack result = stack.split(amount);
        setItem(slot, stack);
        return result;
    }

    @Override
    public @NotNull ItemStack removeItemNoUpdate(int slot) {
        ItemStack stack = getItem(slot);
        setItem(slot, ItemStack.EMPTY);
        return stack;
    }

    @Override
    public void setChanged() {
        markDirty();
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return !proxy.isRemoved() && player.distanceToSqr(xPosition(), yPosition(), zPosition()) <= 64 &&
                (!isCreative() || player.isCreative()) &&
                (machine == null || machine.canInteract(player.getName().getString()));
    }

    @Override
    public void clearContent() {
        for (int i = 0; i < SIZE; i++) {
            setItem(i, ItemStack.EMPTY);
        }
    }

    @Override
    public int getMaxStackSize() {
        return 64;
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
        if (machine != null && stop) {
            machine.stop();
        }
        removeNodes();
        RobotScreens.closeAll(this);
    }

    public void removeNodes() {
        if (machine != null && machine.node() != null) {
            List<Node> nodes = new ArrayList<>();
            if (machine.node().network() != null) {
                machine.node().network().nodes().forEach(nodes::add);
            }
            nodes.forEach(Node::remove);
        }
    }

    public void load(CompoundTag tag) {
        data = new RobotData();
        data.load(tag.getCompound(TAG_DATA));
        data.name = tag.getCompound(TAG_DATA).getString("oc:name");
        components = null;
        equipment.replaceAll(stack -> ItemStack.EMPTY);
        main.replaceAll(stack -> ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag.getCompound(TAG_EQUIPMENT), equipment);
        ContainerHelper.loadAllItems(tag.getCompound(TAG_MAIN), main);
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
        if (machine != null) {
            machine.load(tag.getCompound(TAG_COMPUTER));
        } else {
            pendingMachineNbt = tag.getCompound(TAG_COMPUTER);
        }
        inventorySize = -1;
        updateInventorySize();
        selectedSlot = tag.getInt(TAG_SELECTED_SLOT);
        setSelectedSlot(selectedSlot);
    }

    public void save(CompoundTag tag) {
        if (components != null && isServer()) {
            components.saveAll();
        }
        CompoundTag info = new CompoundTag();
        data.save(info);
        info.putString("oc:name", data.name);
        tag.put(TAG_DATA, info);
        tag.put(TAG_EQUIPMENT, ContainerHelper.saveAllItems(new CompoundTag(), equipment));
        tag.put(TAG_MAIN, ContainerHelper.saveAllItems(new CompoundTag(), main));
        tag.putString(TAG_OWNER, ownerName);
        tag.putUUID(TAG_OWNER_UUID, ownerUUID);
        tag.putByte(TAG_FACING, (byte) facing.get3DDataValue());
        tag.putUUID("oc:id", id);
        tag.putInt(TAG_SELECTED_SLOT, selectedSlot);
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
        if (machine != null) {
            CompoundTag machineTag = new CompoundTag();
            machine.save(machineTag);
            tag.put(TAG_COMPUTER, machineTag);
        } else if (pendingMachineNbt != null) {
            tag.put(TAG_COMPUTER, pendingMachineNbt);
        }
    }

    public CompoundTag saveClient() {
        CompoundTag tag = new CompoundTag();
        CompoundTag info = new CompoundTag();
        data.save(info);
        info.putString("oc:name", data.name);
        tag.put(TAG_DATA, info);
        tag.put("oc:tool", equipment.get(0).save(new CompoundTag()));
        for (int i = 1; i < EQUIPMENT_SLOTS; i++) {
            tag.put("oc:container" + i, equipment.get(i).save(new CompoundTag()));
        }
        tag.putByte(TAG_FACING, (byte) facing.get3DDataValue());
        tag.putBoolean(TAG_RUNNING, running);
        tag.putBoolean(TAG_ERROR, errored);
        tag.putInt("oc:inventorySize", inventorySize);
        tag.putUUID("oc:id", id);
        tag.put(TAG_ANIMATION, animation.save());
        ComputerUsers.save(tag, machine);
        ClientItemData.strip(tag);
        return tag;
    }

    public void loadClient(CompoundTag tag) {
        users.load(tag);
        data = new RobotData();
        data.load(tag.getCompound(TAG_DATA));
        data.name = tag.getCompound(TAG_DATA).getString("oc:name");
        equipment.set(0, ItemStack.of(tag.getCompound("oc:tool")));
        for (int i = 1; i < EQUIPMENT_SLOTS; i++) {
            equipment.set(i, ItemStack.of(tag.getCompound("oc:container" + i)));
        }
        facing = Direction.from3DDataValue(tag.getByte(TAG_FACING));
        if (!facing.getAxis().isHorizontal()) {
            facing = Direction.SOUTH;
        }
        running = tag.getBoolean(TAG_RUNNING);
        errored = tag.getBoolean(TAG_ERROR);
        inventorySize = tag.getInt("oc:inventorySize");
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

    public void forEachItem(Consumer<ItemStack> consumer) {
        allItems().forEach(consumer);
    }
}
