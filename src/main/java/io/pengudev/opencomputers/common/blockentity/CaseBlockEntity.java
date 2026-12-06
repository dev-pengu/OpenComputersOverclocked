package io.pengudev.opencomputers.common.blockentity;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.driver.Item;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.internal.Case;
import io.pengudev.opencomputers.api.machine.Machine;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.client.audio.RunningSounds;
import io.pengudev.opencomputers.common.block.CaseBlock;
import io.pengudev.opencomputers.common.inventory.InventorySlots;
import io.pengudev.opencomputers.common.power.RfAcceptor;
import io.pengudev.opencomputers.common.redstone.RedstoneAware;
import io.pengudev.opencomputers.common.redstone.RedstoneSides;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.common.registry.OCSounds;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.driver.item.DriverRedstoneCard;
import io.pengudev.opencomputers.server.machine.MachineAPIImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fml.DistExecutor;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class CaseBlockEntity extends ComponentInventoryBlockEntity
                             implements Case, DeviceInfo, MenuProvider, RedstoneAware, RedstoneSides.Holder,
                             ComputerUsers.Holder, ComputerUsers.Host {

    private static final String TAG_COMPUTER = "oc:computer";

    private final int tier;
    private @Nullable Machine machine;
    private @Nullable CompoundTag pendingMachineNbt;
    private boolean wasRunning;
    private boolean hadError;
    private boolean unloading;

    private final RedstoneSides redstone = new RedstoneSides(
            this,
            this::toGlobal,
            this::toLocal,
            change -> {
                Machine current = machine;
                if (current != null && current.node() != null) {
                    current.node().sendToNeighbors("redstone.changed", change);
                }
            });
    private int color;

    private Map<String, String> deviceInfo;

    private final RfAcceptor rfAcceptor = new RfAcceptor(
            side -> machine == null ? null : machine.node(),
            this::getLevel,
            () -> ConfigModules.get(PowerConfig.class).caseRate(tier()));

    @Override
    public <T> @NotNull LazyOptional<T> getCapability(
                                                      @NotNull Capability<T> capability, @Nullable Direction side) {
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

    public CaseBlockEntity(BlockPos pos, BlockState state) {
        super(OCBlockEntities.CASE.get(), pos, state, InventorySlots.computer(tierOf(state)).size());
        this.tier = tierOf(state);
        this.color = CaseBlock.tierColor(tier);
    }

    private static int tierOf(BlockState state) {
        return state.getBlock() instanceof CaseBlock block ? block.tier() : 0;
    }

    @Override
    public int tier() {
        return tier;
    }

    public boolean isCreative() {
        return tier == 3;
    }

    @Override
    public @Nullable Machine machine() {
        return machine;
    }

    @Override
    public @Nullable Node node() {
        return machine == null ? null : machine.node();
    }

    private final ComputerUsers users = new ComputerUsers();

    @Override
    public ComputerUsers users() {
        return users;
    }

    @Override
    public void onUsersChanged() {
        if (machine != null) {
            ComputerUsers.send(level, worldPosition, machine);
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        ComputerUsers.save(tag, machine);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        users.load(tag);
    }

    /** When a file system in the case was last accessed, on the client, for the activity light. */
    public volatile long lastFileSystemAccess;

    /** Whether the computer crashed, as known on both sides. */
    public boolean hasErrored() {
        return getBlockState().hasProperty(CaseBlock.ERROR) && getBlockState().getValue(CaseBlock.ERROR);
    }

    /** Whether the computer is running, as known on both sides. */
    public boolean isRunning() {
        return getBlockState().hasProperty(CaseBlock.RUNNING) && getBlockState().getValue(CaseBlock.RUNNING);
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide() && machine == null) {
            machine = MachineAPIImpl.INSTANCE.create(this);
            if (pendingMachineNbt != null) {
                machine.load(pendingMachineNbt);
                pendingMachineNbt = null;
            }
            wasRunning = machine.isRunning();
        }
    }

    public void serverTick() {
        super.serverTick();
        redstone.tick();
        Machine machine = this.machine;
        if (machine == null || machine.node() == null || machine.node().network() == null) {
            // Not connected yet: give other block entities loaded with us a tick to join the network
            // first, so
            // e.g. graphics cards don't lose track of their screens.
            return;
        }
        if (isCreative() && level.getGameTime() % (long) ConfigModules.get(PowerConfig.class).tickFrequency == 0 &&
                machine.node() instanceof Connector connector) {
            // Creative cases generate power.
            connector.changeBuffer(Double.POSITIVE_INFINITY);
        }
        machine.update();
        boolean running = machine.isRunning();
        boolean errored = machine.lastError() != null;
        if (running != wasRunning || errored != hadError) {
            wasRunning = running;
            hadError = errored;
            setChanged();
            BlockState state = getBlockState();
            if (state.hasProperty(CaseBlock.RUNNING) &&
                    (state.getValue(CaseBlock.RUNNING) != running || state.getValue(CaseBlock.ERROR) != errored)) {
                level.setBlock(
                        worldPosition,
                        state.setValue(CaseBlock.RUNNING, running).setValue(CaseBlock.ERROR, errored),
                        3);
            }
        }
        redstone.setOutputEnabled(running && hasRedstoneCard());
        updateComponents();
    }

    private boolean clientTicked;

    public void clientTick() {
        if (isRunning()) {
            boolean justLoaded = !clientTicked;
            DistExecutor.unsafeRunWhenOn(
                    Dist.CLIENT,
                    () -> () -> RunningSounds.keepAlive(
                            worldPosition.immutable(), Vec3.atCenterOf(worldPosition), justLoaded));
        }
        clientTicked = true;
    }

    @Override
    public void onChunkUnloaded() {
        unloading = true;
        super.onChunkUnloaded();
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        // Unloading chunks remove block entities too, but the machine was saved and continues once
        // loaded again.
        if (machine != null && !unloading) {
            machine.stop();
        }
    }

    // ----------------------------------------------------------------------- //
    // MachineHost

    @Override
    public Iterable<ItemStack> internalComponents() {
        List<ItemStack> result = new ArrayList<>();
        for (ItemStack stack : items()) {
            if (!stack.isEmpty()) {
                result.add(stack);
            }
        }
        return result;
    }

    @Override
    public void onMachineConnect(Node node) {
        onConnect(node);
    }

    @Override
    public void onMachineDisconnect(Node node) {
        onDisconnect(node);
    }

    // ----------------------------------------------------------------------- //
    // Inventory

    public Slot slotType(int slot) {
        return InventorySlots.computer(tier).get(slot).slot();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot < 0 || slot >= getContainerSize()) {
            return false;
        }
        Item driver = driverFor(stack);
        if (driver == null) {
            return false;
        }
        InventorySlots.SlotInfo provided = InventorySlots.computer(tier).get(slot);
        return driver.slot(stack) == provided.slot() && driver.tier(stack) <= provided.tier();
    }

    @Override
    protected void onItemAdded(int slot, ItemStack stack) {
        super.onItemAdded(slot, stack);
        if (level != null && !level.isClientSide()) {
            if (slotType(slot) == Slot.OCSlot.Floppy) {
                playSound(OCSounds.FLOPPY_INSERT.get());
            }
            onInventoryChanged();
        }
    }

    @Override
    protected void onItemRemoved(int slot, ItemStack stack) {
        super.onItemRemoved(slot, stack);
        if (level != null && !level.isClientSide()) {
            if (slotType(slot) == Slot.OCSlot.Floppy) {
                playSound(OCSounds.FLOPPY_EJECT.get());
            }
            if (slotType(slot) == Slot.OCSlot.CPU && machine != null) {
                machine.stop();
            }
            onInventoryChanged();
        }
    }

    /** The installed components changed: the machine re-checks its hardware. */
    private void onInventoryChanged() {
        markDirty();
        if (machine != null) {
            machine.onHostChanged();
        }
    }

    private void playSound(net.minecraft.sounds.SoundEvent sound) {
        level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, 1, 1);
    }

    @Override
    public boolean stillValid(Player player) {
        return super.stillValid(player) && (!isCreative() || player.isCreative()) &&
                canInteract(level, player);
    }

    // ----------------------------------------------------------------------- //

    // ----------------------------------------------------------------------- //
    // Redstone

    private boolean hasRedstoneCard() {
        for (ItemStack stack : items()) {
            if (DriverRedstoneCard.INSTANCE.worksWith(stack)) {
                return true;
            }
        }
        return false;
    }

    public void checkRedstoneInputChanged() {
        redstone.checkInputChanged();
    }

    @Override
    public RedstoneSides redstone() {
        return redstone;
    }

    public boolean isRedstoneOutputEnabled() {
        return redstone.isOutputEnabled();
    }

    public int emittedSignal(Direction side) {
        return redstone.emittedSignal(side);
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
    public void load(CompoundTag tag) {
        super.load(tag);
        redstone.load(tag);
        CompoundTag machineNbt = tag.getCompound(TAG_COMPUTER);
        if (machine != null) {
            machine.load(machineNbt);
        } else {
            pendingMachineNbt = machineNbt;
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        redstone.save(tag);
        if (machine != null) {
            CompoundTag machineNbt = new CompoundTag();
            machine.save(machineNbt);
            tag.put(TAG_COMPUTER, machineNbt);
        } else if (pendingMachineNbt != null) {
            tag.put(TAG_COMPUTER, pendingMachineNbt);
        }
    }

    // ----------------------------------------------------------------------- //
    // Colored, Rotatable

    @Override
    public int getColor() {
        return color;
    }

    @Override
    public void setColor(int value) {
        color = value;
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

    // ----------------------------------------------------------------------- //

    @Override
    public Map<String, String> getDeviceInfo() {
        if (deviceInfo == null) {
            deviceInfo = Map.of(
                    DeviceAttribute.Class,
                    DeviceClass.System,
                    DeviceAttribute.Description,
                    "Computer",
                    DeviceAttribute.Vendor,
                    Constants.DeviceInfo.DEFAULT_VENDOR,
                    DeviceAttribute.Product,
                    "Blocker",
                    DeviceAttribute.Capacity,
                    String.valueOf(getContainerSize()));
        }
        return deviceInfo;
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new io.pengudev.opencomputers.common.menu.CaseMenu(id, inventory, this);
    }
}
