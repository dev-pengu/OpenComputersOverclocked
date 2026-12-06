package io.pengudev.opencomputers.integration.computercraft;

import io.pengudev.opencomputers.api.driver.Item;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.fs.FileSystem;
import io.pengudev.opencomputers.api.fs.Label;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.common.item.ItemTooltips;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.server.fs.FileSystemAPIImpl;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.RecordItem;

import dan200.computercraft.api.media.IMedia;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * ComputerCraft's media (its floppy disks, treasure disks) in OC's floppy slots, e.g. disk drives: their files as a
 * file system, their label as its label.
 */
final class DriverComputerCraftMedia implements Item {

    static final DriverComputerCraftMedia INSTANCE = new DriverComputerCraftMedia();

    private DriverComputerCraftMedia() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return !stack.isEmpty() && !(stack.getItem() instanceof RecordItem) && CCInternals.media(stack) != null;
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host) {
        IMedia media = CCInternals.media(stack);
        if (media == null || !(host.level() instanceof ServerLevel level)) {
            return null;
        }
        FileSystem fileSystem = FileSystemAPIImpl.INSTANCE.fromComputerCraft(media.createDataMount(stack, level));
        if (fileSystem == null) {
            return null;
        }
        ManagedEnvironment environment = FileSystemAPIImpl.INSTANCE.asManagedEnvironment(fileSystem,
                new MediaLabel(media, stack), host, OCItems.FLOPPY_DISK.get().accessSound(),
                OCItems.FLOPPY_DISK.get().speed());
        if (environment != null && environment.node() != null) {
            CompoundTag nodeNbt = new CompoundTag();
            nodeNbt.putString("address", address(dataTag(stack)));
            environment.node().load(nodeNbt);
        }
        return environment;
    }

    @Override
    public Slot slot(ItemStack stack) {
        return Slot.OCSlot.Floppy;
    }

    @Override
    public int tier(ItemStack stack) {
        return 0;
    }

    @Override
    public CompoundTag dataTag(ItemStack stack) {
        CompoundTag tag = stack.getOrCreateTag();
        if (!tag.contains(ItemTooltips.TAG_DATA, Tag.TAG_COMPOUND)) {
            tag.put(ItemTooltips.TAG_DATA, new CompoundTag());
        }
        return tag.getCompound(ItemTooltips.TAG_DATA);
    }

    private static String address(CompoundTag data) {
        CompoundTag node = data.getCompound("node");
        return node.contains("address", Tag.TAG_STRING) ? node.getString("address") : UUID.randomUUID().toString();
    }

    private record MediaLabel(IMedia media, ItemStack stack) implements Label {

        @Override
        public @Nullable String getLabel() {
            return media.getLabel(stack);
        }

        @Override
        public void setLabel(@Nullable String value) {
            media.setLabel(stack, value);
        }

        @Override
        public void load(CompoundTag nbt) {}

        @Override
        public void save(CompoundTag nbt) {}
    }
}
