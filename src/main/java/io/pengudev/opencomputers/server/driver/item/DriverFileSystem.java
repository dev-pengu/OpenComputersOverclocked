package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.driver.EnvironmentProvider;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.fs.FileSystem;
import io.pengudev.opencomputers.api.fs.Label;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.common.item.FileSystemItem;
import io.pengudev.opencomputers.common.item.FloppyDiskItem;
import io.pengudev.opencomputers.common.item.HardDiskDriveItem;
import io.pengudev.opencomputers.common.item.data.DriveData;
import io.pengudev.opencomputers.common.loot.LootDisks;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.FileSystemConfig;
import io.pengudev.opencomputers.server.component.Drive;
import io.pengudev.opencomputers.server.component.FileSystemComponent;
import io.pengudev.opencomputers.server.fs.FileSystemAPIImpl;
import io.pengudev.opencomputers.server.fs.ReadOnlyLabel;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.regex.Pattern;

/**
 * The driver for hard drives and floppies. In managed mode they provide a {@code filesystem} stored in a folder of
 * the world named after the component's address; in unmanaged mode a raw {@code drive}.
 */
public class DriverFileSystem extends ItemDriver {

    public static final DriverFileSystem INSTANCE = new DriverFileSystem();

    public static final EnvironmentProvider PROVIDER = stack -> {
        if (!INSTANCE.worksWith(stack)) {
            return null;
        }
        return DriveData.isUnmanaged(stack) ? Drive.class : FileSystemComponent.class;
    };

    private static final Pattern UUID_PATTERN = Pattern.compile("^[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$");

    private DriverFileSystem() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.getItem() instanceof FileSystemItem;
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host) {
        if (isClient(host) || !(stack.getItem() instanceof FileSystemItem item)) {
            return null;
        }
        if (LootDisks.isLootDisk(stack)) {
            FileSystem fileSystem = LootDisks.create(stack.getTag().getString(LootDisks.TAG_LOOT_FACTORY));
            if (fileSystem == null) {
                return null;
            }
            CompoundTag data = dataTag(stack);
            String label = data.contains(FileSystemItem.TAG_LABEL, Tag.TAG_STRING) ?
                    data.getString(FileSystemItem.TAG_LABEL) : null;
            return FileSystemAPIImpl.INSTANCE.asManagedEnvironment(fileSystem, label, host, item.accessSound(),
                    item.speed());
        }
        long capacity = Math.max(0, item.kiloBytes()) * 1024L;
        // We want the node's address as the folder name, so we pick the address here, if there is none yet. It's
        // saved with the node to the item's data once the host saves the component.
        String address = addressFromTag(dataTag(stack));
        Label label = new ItemLabel();
        boolean locked = DriveData.isLocked(stack);

        ManagedEnvironment environment;
        if (DriveData.isUnmanaged(stack)) {
            environment = new Drive((int) Math.min(Integer.MAX_VALUE, capacity), item.platterCount(), label, host,
                    item.accessSound(), item.speed(), locked);
        } else {
            FileSystem fileSystem = FileSystemAPIImpl.INSTANCE.fromSaveDirectory(address, capacity,
                    ConfigModules.get(FileSystemConfig.class).bufferChanges);
            if (fileSystem == null) {
                return null;
            }
            if (locked) {
                fileSystem = FileSystemAPIImpl.INSTANCE.asReadOnly(fileSystem);
                CompoundTag data = dataTag(stack);
                label = new ReadOnlyLabel(data.contains(FileSystemItem.TAG_LABEL, Tag.TAG_STRING) ?
                        data.getString(FileSystemItem.TAG_LABEL) : null);
            }
            environment = FileSystemAPIImpl.INSTANCE.asManagedEnvironment(fileSystem, label, host,
                    item.accessSound(), item.speed());
        }
        if (environment != null && environment.node() != null) {
            CompoundTag nodeNbt = new CompoundTag();
            nodeNbt.putString("address", address);
            environment.node().load(nodeNbt);
        }
        return environment;
    }

    @Override
    public Slot slot(ItemStack stack) {
        if (stack.getItem() instanceof FloppyDiskItem) {
            return Slot.OCSlot.Floppy;
        }
        return Slot.OCSlot.HDD;
    }

    @Override
    public int tier(ItemStack stack) {
        return stack.getItem() instanceof HardDiskDriveItem hdd ? hdd.tier() : 0;
    }

    private static String addressFromTag(CompoundTag data) {
        if (data.getCompound("node").contains("address", Tag.TAG_STRING)) {
            String address = data.getCompound("node").getString("address");
            if (UUID_PATTERN.matcher(address).matches()) {
                return address;
            }
            String newAddress = UUID.randomUUID().toString();
            data.getCompound("node").putString("address", newAddress);
            OpenComputers.log().warn("Generated new address for disk '{}'.", newAddress);
            return newAddress;
        }
        return UUID.randomUUID().toString();
    }

    /** A label stored with the component's data in the item, of at most 16 characters. */
    private static final class ItemLabel implements Label {

        private @Nullable String label;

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
            if (nbt.contains(FileSystemItem.TAG_LABEL, Tag.TAG_STRING)) {
                label = nbt.getString(FileSystemItem.TAG_LABEL);
            }
        }

        @Override
        public void save(CompoundTag nbt) {
            if (label != null) {
                nbt.putString(FileSystemItem.TAG_LABEL, label);
            }
        }
    }
}
