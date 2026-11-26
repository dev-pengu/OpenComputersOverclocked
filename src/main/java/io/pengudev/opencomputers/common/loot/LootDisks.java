package io.pengudev.opencomputers.common.loot;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.fs.FileSystem;
import io.pengudev.opencomputers.common.item.FileSystemItem;
import io.pengudev.opencomputers.common.item.FloppyDiskItem;
import io.pengudev.opencomputers.common.item.ItemTooltips;
import io.pengudev.opencomputers.server.fs.FileSystemAPIImpl;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Floppies with read-only contents from the mod's resources ({@code assets/<mod>/loot/<name>}), like OpenOS. The
 * floppy only stores the name of its factory ({@link #TAG_LOOT_FACTORY}); the file system is created from that.
 * <p>
 * TODO The rest of the original's loot disks, and finding them in dungeon chests.
 */
public final class LootDisks {

    public static final String TAG_LOOT_FACTORY = "oc:lootFactory";
    public static final String OPENOS_NAME = "item." + Constants.MOD_ID + ".floppy_disk.openos";

    private static final Map<String, Supplier<FileSystem>> FACTORIES = new ConcurrentHashMap<>();

    public static final String OPENOS = register("openos");

    private LootDisks() {}

    /** Registers a loot disk with the files in {@code assets/<mod>/loot/<folder>}. Returns its factory name. */
    private static String register(String folder) {
        String name = Constants.MOD_ID + ":" + folder;
        FACTORIES.put(name, () -> FileSystemAPIImpl.INSTANCE.fromClass(OpenComputers.class, Constants.MOD_ID,
                "loot/" + folder));
        return name;
    }

    /** The file system of the loot disk with the factory name, or null for unknown loot disks. */
    public static @Nullable FileSystem create(String factory) {
        Supplier<FileSystem> supplier = FACTORIES.get(factory);
        return supplier == null ? null : supplier.get();
    }

    public static List<ItemStack> disksForCycling(Item floppy) {
        return List.of(openOS(floppy));
    }

    public static String factory(ItemStack stack) {
        return stack.getTag() == null ? "" : stack.getTag().getString(TAG_LOOT_FACTORY);
    }

    public static boolean isLootDisk(ItemStack stack) {
        return stack.getTag() != null && stack.getTag().contains(TAG_LOOT_FACTORY);
    }

    public static ItemStack openOS(Item floppy) {
        ItemStack stack = new ItemStack(floppy);
        stack.getOrCreateTag().putString(TAG_LOOT_FACTORY, OPENOS);
        CompoundTag data = new CompoundTag();
        data.putString(FileSystemItem.TAG_LABEL, "openos");
        stack.getOrCreateTag().put(ItemTooltips.TAG_DATA, data);
        FloppyDiskItem.setColor(stack, DyeColor.GREEN);
        stack.setHoverName(Component.translatable(OPENOS_NAME));
        return stack;
    }
}
