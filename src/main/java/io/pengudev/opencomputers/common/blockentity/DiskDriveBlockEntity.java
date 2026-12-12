package io.pengudev.opencomputers.common.blockentity;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.driver.Item;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.common.item.ClientItemData;
import io.pengudev.opencomputers.common.menu.DiskDriveMenu;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.common.registry.OCSounds;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import java.util.Map;

public class DiskDriveBlockEntity extends ComponentInventoryBlockEntity implements MenuProvider, DeviceInfo {

    private static final Map<String, String> DEVICE_INFO = Map.of(
            DeviceAttribute.Class, DeviceClass.Disk,
            DeviceAttribute.Description, "Floppy disk drive",
            DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
            DeviceAttribute.Product, "Spinner 520p1");

    /** When the floppy was last accessed, on the client, for the activity light. */
    public volatile long lastAccess;

    public DiskDriveBlockEntity(BlockPos pos, BlockState state) {
        super(OCBlockEntities.DISK_DRIVE.get(), pos, state, 1);
        node = NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network)
                .withComponent("disk_drive")
                .create();
    }

    public void serverTick() {
        super.serverTick();
        updateComponents();
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return DEVICE_INFO;
    }

    private Direction facing() {
        return Rotation.facing(getBlockState());
    }

    // ----------------------------------------------------------------------- //

    @Callback(doc = "function():boolean -- Checks whether some medium is currently in the drive.")
    public Object[] isEmpty(Context context, Arguments args) {
        return new Object[] { component(0) == null };
    }

    @Callback(doc = "function([velocity:number]):boolean -- Eject the currently present medium from the drive.")
    public Object[] eject(Context context, Arguments args) {
        return new Object[] { ejectDisk(Math.max(0, Math.min(1, args.optDouble(0, 0)))) };
    }

    public boolean ejectDisk(double velocity) {
        if (level == null || disk().isEmpty()) {
            return false;
        }
        ItemStack stack = removeItem(0, 1);
        Direction facing = facing();
        ItemEntity entity = new ItemEntity(level, xPosition() + facing.getStepX() * 0.75, yPosition(),
                zPosition() + facing.getStepZ() * 0.75, stack);
        entity.setDeltaMovement(facing.getStepX() * velocity, facing.getStepY() * velocity,
                facing.getStepZ() * velocity);
        level.addFreshEntity(entity);
        return true;
    }

    @Callback(doc = "function(): string -- Return the internal floppy disk address")
    public Object[] media(Context context, Arguments args) {
        ManagedEnvironment component = component(0);
        if (component == null || component.node() == null) {
            return new Object[] { null, ErrorMessage.DRIVE_IS_EMPTY };
        }
        return new Object[] { component.node().address() };
    }

    // ----------------------------------------------------------------------- //

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        Item driver = driverFor(stack);
        return slot == 0 && driver != null && driver.slot(stack) == Slot.OCSlot.Floppy;
    }

    @Override
    protected void onItemAdded(int slot, ItemStack stack) {
        super.onItemAdded(slot, stack);
        ManagedEnvironment component = component(slot);
        if (component != null && component.node() instanceof Component node) {
            node.setVisibility(Visibility.Network);
        }
        playSound(OCSounds.FLOPPY_INSERT.get());
        syncDisk();
    }

    @Override
    protected void onItemRemoved(int slot, ItemStack stack) {
        super.onItemRemoved(slot, stack);
        playSound(OCSounds.FLOPPY_EJECT.get());
        syncDisk();
    }

    // ----------------------------------------------------------------------- //
    // Clients know the floppy in the drive, to show it.

    private static final String TAG_DISK = "oc:disk";

    /** The floppy in the drive, as known on both sides. */
    public ItemStack disk() {
        return getItem(0);
    }

    private void syncDisk() {
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        ItemStack disk = disk();
        if (!disk.isEmpty()) {
            tag.put(TAG_DISK, ClientItemData.save(disk));
        }
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        // Directly, without the inventory's change handling, which is for the server.
        items().set(0, ItemStack.of(tag.getCompound(TAG_DISK)));
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet) {
        handleUpdateTag(packet.getTag() == null ? new CompoundTag() : packet.getTag());
    }

    private void playSound(SoundEvent sound) {
        if (level != null && !level.isClientSide()) {
            level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, 1, 1);
        }
    }

    @Override
    public net.minecraft.network.chat.Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new DiskDriveMenu(id, inventory, this);
    }
}
