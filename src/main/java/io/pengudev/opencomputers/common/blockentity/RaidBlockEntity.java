package io.pengudev.opencomputers.common.blockentity;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.driver.Item;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.fs.FileSystem;
import io.pengudev.opencomputers.api.fs.Label;
import io.pengudev.opencomputers.api.network.Analyzable;
import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.common.item.FileSystemItem;
import io.pengudev.opencomputers.common.item.data.DriveData;
import io.pengudev.opencomputers.common.menu.RaidMenu;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.FileSystemConfig;
import io.pengudev.opencomputers.server.component.FileSystemComponent;
import io.pengudev.opencomputers.server.fs.FileSystemAPIImpl;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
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

import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * A RAID: three hard drives combined into one file system, as large as the three together, that all computers in
 * its network can use. It only works with all three drives in it. Putting a drive in wipes the drive; taking one out
 * wipes the RAID, which starts over empty once it has three drives again. Breaking the block keeps everything (see
 * {@link io.pengudev.opencomputers.common.block.RaidBlock}).
 * <p>
 * The file system lives in the world's save folder like a hard drive's, named after its address. The drives' own
 * file systems aren't used.
 */
public class RaidBlockEntity extends ComponentInventoryBlockEntity implements MenuProvider, Analyzable {

    public static final int SLOTS = 3;
    private static final int SPEED = 6;
    private static final String SOUND = Constants.MOD_ID + ":hdd_access";

    private static final String TAG_FILE_SYSTEM = "oc:fs";
    private static final String TAG_LABEL = "oc:label";
    private static final String TAG_PRESENCE = "presence";

    private final RaidLabel label = new RaidLabel();
    private @Nullable FileSystemComponent fileSystem;
    private @Nullable CompoundTag pendingFileSystem;

    private final boolean[] presence = new boolean[SLOTS];
    public volatile long lastAccess;

    public RaidBlockEntity(BlockPos pos, BlockState state) {
        super(OCBlockEntities.RAID.get(), pos, state, SLOTS);
        node = NetworkAPIImpl.INSTANCE.newNode(this, Visibility.None).create();
    }

    public boolean hasDrive(int slot) {
        return presence[slot];
    }

    public boolean isComplete() {
        for (boolean present : presence) {
            if (!present) {
                return false;
            }
        }
        return true;
    }

    // ----------------------------------------------------------------------- //

    @Override
    protected boolean isComponentSlot(int slot, ItemStack stack) {
        return false;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        Item driver = driverFor(stack);
        return driver != null && driver.slot(stack) == Slot.OCSlot.HDD;
    }

    @Override
    protected void onItemAdded(int slot, ItemStack stack) {
        super.onItemAdded(slot, stack);
        if (isServer()) {
            presenceChanged();
            createFileSystem(UUID.randomUUID().toString(), null);
        }
    }

    @Override
    protected void onItemRemoved(int slot, ItemStack stack) {
        super.onItemRemoved(slot, stack);
        if (isServer()) {
            presenceChanged();
            wipeFileSystem();
        }
    }

    private boolean isServer() {
        return level != null && !level.isClientSide();
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void onConnect(Node node) {
        super.onConnect(node);
        if (node != node()) {
            return;
        }
        if (fileSystem == null && pendingFileSystem != null) {
            CompoundTag saved = pendingFileSystem;
            pendingFileSystem = null;
            createFileSystem(saved.getCompound("node").getString("address"), saved);
        } else if (fileSystem != null && fileSystem.node() != null) {
            node().connect(fileSystem.node());
        }
    }

    @Override
    public void onDisconnect(Node node) {
        super.onDisconnect(node);
        if (node == node() && fileSystem != null && fileSystem.node() != null) {
            fileSystem.node().remove();
        }
    }

    private void createFileSystem(String address, @Nullable CompoundTag saved) {
        updatePresence();
        if (!isComplete() || address.isEmpty() ||
                fileSystem != null && fileSystem.node() != null && address.equals(fileSystem.node().address())) {
            return;
        }
        removeFileSystem();
        long capacity = 0;
        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack drive = getItem(slot);
            DriveData.setUnmanaged(drive, false);
            if (drive.getTag() != null) {
                drive.getTag().remove(DriveData.TAG_LOCK);
            }
            if (saved == null) {
                wipe(drive);
            }
            capacity += drive.getItem() instanceof FileSystemItem item ? Math.max(0, item.kiloBytes()) * 1024L : 0;
        }
        FileSystem storage = FileSystemAPIImpl.INSTANCE.fromSaveDirectory(address, capacity,
                ConfigModules.get(FileSystemConfig.class).bufferChanges);
        if (storage == null) {
            return;
        }
        FileSystemComponent component = (FileSystemComponent) FileSystemAPIImpl.INSTANCE.asManagedEnvironment(
                storage, label, this, SOUND, SPEED);
        if (component == null || component.node() == null) {
            return;
        }
        CompoundTag nodeNbt = new CompoundTag();
        nodeNbt.putString("address", address);
        component.node().load(nodeNbt);
        if (saved != null) {
            component.load(saved);
        }
        if (component.node() instanceof Component componentNode) {
            componentNode.setVisibility(Visibility.Network);
        }
        fileSystem = component;
        if (node().network() != null) {
            node().connect(component.node());
        }
        setChanged();
    }

    private void wipe(ItemStack drive) {
        Item driver = driverFor(drive);
        if (driver == null || !(driver.createEnvironment(drive, this) instanceof FileSystemComponent component)) {
            return;
        }
        CompoundTag data = driver.getOrCreateDataTag(drive);
        component.load(data);
        clear(component.fileSystem());
        component.save(data);
    }

    private static void clear(FileSystem storage) {
        storage.close();
        String[] entries = storage.list("/");
        if (entries != null) {
            for (String entry : entries) {
                storage.delete(entry);
            }
        }
    }

    private void wipeFileSystem() {
        FileSystemComponent component = fileSystem;
        if (component == null) {
            return;
        }
        removeFileSystem();
        clear(component.fileSystem());
        component.save(new CompoundTag());
        setChanged();
    }

    private void removeFileSystem() {
        if (fileSystem != null && fileSystem.node() != null) {
            fileSystem.node().remove();
        }
        fileSystem = null;
    }

    // ----------------------------------------------------------------------- //

    private void updatePresence() {
        for (int slot = 0; slot < SLOTS; slot++) {
            presence[slot] = !getItem(slot).isEmpty();
        }
    }

    private void presenceChanged() {
        updatePresence();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        updatePresence();
        byte[] bytes = new byte[SLOTS];
        for (int slot = 0; slot < SLOTS; slot++) {
            bytes[slot] = (byte) (presence[slot] ? 1 : 0);
        }
        tag.putByteArray(TAG_PRESENCE, bytes);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        byte[] bytes = tag.getByteArray(TAG_PRESENCE);
        for (int slot = 0; slot < SLOTS; slot++) {
            presence[slot] = slot < bytes.length && bytes[slot] != 0;
        }
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet) {
        handleUpdateTag(packet.getTag() == null ? new CompoundTag() : packet.getTag());
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        updatePresence();
        label.load(tag);
        if (tag.contains(TAG_FILE_SYSTEM, Tag.TAG_COMPOUND)) {
            if (fileSystem != null) {
                removeFileSystem();
            }
            pendingFileSystem = tag.getCompound(TAG_FILE_SYSTEM);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        label.save(tag);
        if (fileSystem != null) {
            CompoundTag fileSystemNbt = new CompoundTag();
            fileSystem.save(fileSystemNbt);
            tag.put(TAG_FILE_SYSTEM, fileSystemNbt);
        } else if (pendingFileSystem != null) {
            tag.put(TAG_FILE_SYSTEM, pendingFileSystem.copy());
        }
    }

    // ----------------------------------------------------------------------- //

    @Override
    public Node[] onAnalyze(ItemStack analyzer, UseOnContext context) {
        return fileSystem == null || fileSystem.node() == null ? new Node[0] : new Node[] { fileSystem.node() };
    }

    @Override
    public net.minecraft.network.chat.Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RaidMenu(id, inventory, this);
    }

    private static final class RaidLabel implements Label {

        private @Nullable String label = "raid";

        @Override
        public @Nullable String getLabel() {
            return label;
        }

        @Override
        public void setLabel(@Nullable String value) {
            label = value == null || value.length() <= 16 ? value : value.substring(0, 16);
        }

        @Override
        public void load(CompoundTag nbt) {
            if (nbt.contains(TAG_LABEL, Tag.TAG_STRING)) {
                label = nbt.getString(TAG_LABEL);
            }
        }

        @Override
        public void save(CompoundTag nbt) {
            if (label != null) {
                nbt.putString(TAG_LABEL, label);
            }
        }
    }
}
