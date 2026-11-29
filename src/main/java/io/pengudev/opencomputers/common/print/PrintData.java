package io.pengudev.opencomputers.common.print;

import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PrinterConfig;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Everything about a 3D print: its two states' shapes and how it behaves. Immutable; the printer swaps in changed
 * copies. Saved in a canonical form (defaults left out, shapes sorted), so identical prints have identical tags
 * and stack. Items keep it under {@link #TAG}, so do print block entities, which lets loot tables copy it.
 */
public record PrintData(@Nullable String label, @Nullable String tooltip, boolean buttonMode, int redstoneLevel,
                        boolean beaconBase, int lightLevel, boolean noclipOff, boolean noclipOn, PrintShapes off,
                        PrintShapes on) {

    public static final String TAG = "oc:print";

    public static final PrintData EMPTY = new PrintData(null, null, false, 0, false, 0, false, false,
            PrintShapes.EMPTY, PrintShapes.EMPTY);

    private static final String TAG_LABEL = "label";
    private static final String TAG_TOOLTIP = "tooltip";
    private static final String TAG_BUTTON = "button";
    private static final String TAG_REDSTONE = "redstone";
    private static final String TAG_BEACON = "beacon";
    private static final String TAG_LIGHT = "light";
    private static final String TAG_NOCLIP_OFF = "noclipOff";
    private static final String TAG_NOCLIP_ON = "noclipOn";
    private static final String TAG_OFF = "off";
    private static final String TAG_ON = "on";

    public PrintData {
        label = label == null || label.isEmpty() ? null : label;
        tooltip = tooltip == null || tooltip.isEmpty() ? null : tooltip;
        redstoneLevel = Math.max(0, Math.min(15, redstoneLevel));
        lightLevel = Math.max(0, Math.min(15, lightLevel));
        off = Objects.requireNonNull(off);
        on = Objects.requireNonNull(on);
    }

    // ----------------------------------------------------------------------- //

    public boolean hasActiveState() {
        return !on.isEmpty();
    }

    public boolean emitsRedstone() {
        return redstoneLevel > 0;
    }

    public int redstoneOutput(boolean active) {
        if (!emitsRedstone()) {
            return 0;
        }
        return hasActiveState() == active ? redstoneLevel : 0;
    }

    public PrintShapes shapes(boolean active) {
        return active && hasActiveState() ? on : off;
    }

    public boolean collides(boolean active) {
        return !(active && hasActiveState() ? noclipOn : noclipOff);
    }

    public boolean isPrintable() {
        int max = ConfigModules.get(PrinterConfig.class).maxShapes;
        return !off.isEmpty() && off.size() <= max && on.size() <= max;
    }

    public int materialCost() {
        int volume = 0;
        for (PrintShapes state : List.of(off, on)) {
            for (PrintShape shape : state.shapes()) {
                volume += shape.volume();
            }
        }
        if (volume <= 0) {
            return 0;
        }
        PrinterConfig config = ConfigModules.get(PrinterConfig.class);
        int material = Math.max(1, volume / 2);
        if (redstoneLevel > 0 && redstoneLevel < 15) {
            material += config.customRedstoneCost;
        }
        return (int) (material * (noclipOff || noclipOn ? config.noclipMultiplier : 1));
    }

    public int inkCost() {
        int surface = 0;
        for (PrintShapes state : List.of(off, on)) {
            for (PrintShape shape : state.shapes()) {
                surface += shape.surface();
            }
        }
        return Math.max(1, surface / 6);
    }

    // ----------------------------------------------------------------------- //

    public PrintData withLabel(@Nullable String label) {
        return new PrintData(label, tooltip, buttonMode, redstoneLevel, beaconBase, lightLevel, noclipOff, noclipOn,
                off, on);
    }

    public PrintData withTooltip(@Nullable String tooltip) {
        return new PrintData(label, tooltip, buttonMode, redstoneLevel, beaconBase, lightLevel, noclipOff, noclipOn,
                off, on);
    }

    public PrintData withButtonMode(boolean buttonMode) {
        return new PrintData(label, tooltip, buttonMode, redstoneLevel, beaconBase, lightLevel, noclipOff, noclipOn,
                off, on);
    }

    public PrintData withRedstoneLevel(int redstoneLevel) {
        return new PrintData(label, tooltip, buttonMode, redstoneLevel, beaconBase, lightLevel, noclipOff, noclipOn,
                off, on);
    }

    public PrintData withBeaconBase(boolean beaconBase) {
        return new PrintData(label, tooltip, buttonMode, redstoneLevel, beaconBase, lightLevel, noclipOff, noclipOn,
                off, on);
    }

    public PrintData withLightLevel(int lightLevel) {
        return new PrintData(label, tooltip, buttonMode, redstoneLevel, beaconBase, lightLevel, noclipOff, noclipOn,
                off, on);
    }

    public PrintData withCollision(boolean collideOff, boolean collideOn) {
        return new PrintData(label, tooltip, buttonMode, redstoneLevel, beaconBase, lightLevel, !collideOff,
                !collideOn, off, on);
    }

    public PrintData withShape(PrintShape shape, boolean active) {
        return new PrintData(label, tooltip, buttonMode, redstoneLevel, beaconBase, lightLevel, noclipOff, noclipOn,
                active ? off : off.with(shape), active ? on.with(shape) : on);
    }

    // ----------------------------------------------------------------------- //

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        if (label != null) {
            tag.putString(TAG_LABEL, label);
        }
        if (tooltip != null) {
            tag.putString(TAG_TOOLTIP, tooltip);
        }
        if (buttonMode) {
            tag.putBoolean(TAG_BUTTON, true);
        }
        if (redstoneLevel > 0) {
            tag.putByte(TAG_REDSTONE, (byte) redstoneLevel);
        }
        if (beaconBase) {
            tag.putBoolean(TAG_BEACON, true);
        }
        if (lightLevel > 0) {
            tag.putByte(TAG_LIGHT, (byte) lightLevel);
        }
        if (noclipOff) {
            tag.putBoolean(TAG_NOCLIP_OFF, true);
        }
        if (noclipOn) {
            tag.putBoolean(TAG_NOCLIP_ON, true);
        }
        if (!off.isEmpty()) {
            tag.put(TAG_OFF, saveShapes(off));
        }
        if (!on.isEmpty()) {
            tag.put(TAG_ON, saveShapes(on));
        }
        return tag;
    }

    private static ListTag saveShapes(PrintShapes shapes) {
        ListTag list = new ListTag();
        for (PrintShape shape : shapes.shapes()) {
            list.add(shape.save());
        }
        return list;
    }

    public static PrintData load(CompoundTag tag) {
        if (tag.isEmpty()) {
            return EMPTY;
        }
        return new PrintData(
                tag.contains(TAG_LABEL, Tag.TAG_STRING) ? tag.getString(TAG_LABEL) : null,
                tag.contains(TAG_TOOLTIP, Tag.TAG_STRING) ? tag.getString(TAG_TOOLTIP) : null,
                tag.getBoolean(TAG_BUTTON),
                tag.getByte(TAG_REDSTONE),
                tag.getBoolean(TAG_BEACON),
                tag.getByte(TAG_LIGHT),
                tag.getBoolean(TAG_NOCLIP_OFF),
                tag.getBoolean(TAG_NOCLIP_ON),
                loadShapes(tag.getList(TAG_OFF, Tag.TAG_COMPOUND)),
                loadShapes(tag.getList(TAG_ON, Tag.TAG_COMPOUND)));
    }

    private static PrintShapes loadShapes(ListTag list) {
        if (list.isEmpty()) {
            return PrintShapes.EMPTY;
        }
        List<PrintShape> shapes = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) {
            PrintShape shape = PrintShape.load(list.getCompound(i));
            if (shape != null) {
                shapes.add(shape);
            }
        }
        return PrintShapes.of(shapes);
    }

    public static PrintData of(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(TAG, Tag.TAG_COMPOUND) ? load(tag.getCompound(TAG)) : EMPTY;
    }

    public void writeTo(ItemStack stack) {
        stack.getOrCreateTag().put(TAG, save());
    }
}
