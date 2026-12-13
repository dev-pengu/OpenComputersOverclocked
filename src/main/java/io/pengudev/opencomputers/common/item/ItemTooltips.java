package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.util.PackedColor;
import io.pengudev.opencomputers.util.ScreenTiers;

import net.minecraft.ChatFormatting;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class ItemTooltips {

    public static final String CPU_COMPONENTS = key("cpu.components");
    public static final String CPU_ARCHITECTURE = key("cpu.architecture");
    public static final String GPU_RESOLUTION = key("gpu.resolution");
    public static final String GPU_DEPTH = key("gpu.depth");
    public static final String GPU_OPERATIONS = key("gpu.operations");
    public static final String DISK_USAGE = key("disk.usage");
    public static final String CASE_SLOTS = key("case.slots");
    public static final String LINKED_CARD_CHANNEL = key("linked_card.channel");
    public static final String DISK_LOCKED = key("disk.locked");
    public static final String DISK_MODE_MANAGED = key("disk.mode_managed");
    public static final String DISK_MODE_UNMANAGED = key("disk.mode_unmanaged");
    public static final String DATABASE_ENTRIES = key("database.entries");
    public static final String DISK_DRIVE_CC = key("disk_drive.computercraft");

    /** The translations, for the datagen. */
    public static final List<String[]> ENGLISH = List.of(
            new String[] { CPU_COMPONENTS, "Supported components: %s" },
            new String[] { CPU_ARCHITECTURE, "Architecture: %s" },
            new String[] { GPU_RESOLUTION, "Maximum resolution: %sx%s" },
            new String[] { GPU_DEPTH, "Maximum color depth: %s" },
            new String[] { GPU_OPERATIONS, "Operations/tick: %s" },
            new String[] { DISK_USAGE, "Disk usage: %s/%s Byte" },
            new String[] { CASE_SLOTS, "Slots: %s" },
            new String[] { LINKED_CARD_CHANNEL, "Channel: %s" },
            new String[] { DISK_LOCKED, "Locked by: %s" },
            new String[] { DISK_MODE_MANAGED, "Mode: Managed" },
            new String[] { DISK_MODE_UNMANAGED, "Mode: Unmanaged" },
            new String[] { DATABASE_ENTRIES, "Supported entries: %s" },
            new String[] { DISK_DRIVE_CC, "ComputerCraft floppies are §asupported§7." });

    /** The tag item component data is stored under, see {@link io.pengudev.opencomputers.api.prefab.DriverItem}. */
    public static final String TAG_DATA = io.pengudev.opencomputers.api.driver.Item.DATA_TAG;

    private ItemTooltips() {}

    private static String key(String name) {
        return "tooltip." + Constants.MOD_ID + "." + name;
    }

    public static MutableComponent line(String key, Object... args) {
        Object[] highlighted = new Object[args.length];
        for (int i = 0; i < args.length; i++) {
            highlighted[i] = Component.literal(String.valueOf(args[i])).withStyle(ChatFormatting.WHITE);
        }
        return Component.translatable(key, highlighted).withStyle(ChatFormatting.GRAY);
    }

    /** The item's component data, or null if it has none. */
    public static @Nullable CompoundTag dataTag(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(TAG_DATA, Tag.TAG_COMPOUND) ? tag.getCompound(TAG_DATA) : null;
    }

    public static void graphics(int tier, List<Component> tooltip) {
        tooltip.add(line(GPU_RESOLUTION, ScreenTiers.maxWidth(tier), ScreenTiers.maxHeight(tier)));
        tooltip.add(line(GPU_DEPTH, PackedColor.bits(ScreenTiers.maxDepth(tier))));
        String operations = switch (Math.max(0, Math.min(2, tier))) {
            case 0 -> "1/1/4/2/2";
            case 1 -> "2/4/8/4/4";
            default -> "4/8/16/8/8";
        };
        tooltip.add(line(GPU_OPERATIONS, operations));
    }

    private static final int DESCRIPTION_WIDTH = 40;

    public static List<Component> description(String key) {
        List<Component> lines = new ArrayList<>();
        for (String paragraph : Language.getInstance().getOrDefault(key).split("\n")) {
            StringBuilder line = new StringBuilder();
            for (String word : paragraph.trim().split(" ")) {
                if (!line.isEmpty() && line.length() + 1 + word.length() > DESCRIPTION_WIDTH) {
                    lines.add(Component.literal(line.toString()).withStyle(ChatFormatting.GRAY));
                    line.setLength(0);
                }
                if (!line.isEmpty()) {
                    line.append(' ');
                }
                line.append(word);
            }
            if (!line.isEmpty()) {
                lines.add(Component.literal(line.toString()).withStyle(ChatFormatting.GRAY));
            }
        }
        return lines;
    }

    public static void address(ItemStack stack, List<Component> tooltip) {
        CompoundTag data = dataTag(stack);
        if (data != null && data.getCompound("node").contains("address", Tag.TAG_STRING)) {
            String address = data.getCompound("node").getString("address");
            tooltip.add(Component.literal(address.substring(0, Math.min(13, address.length())) + "...")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
