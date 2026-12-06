package io.pengudev.opencomputers.server.fs;

import io.pengudev.opencomputers.api.fs.Label;

import net.minecraft.nbt.CompoundTag;

import org.jetbrains.annotations.Nullable;

/** A label that can't be changed, e.g. for loot disks. */
public final class ReadOnlyLabel implements Label {

    public static final String TAG_LABEL = "oc:fs.label";

    private final @Nullable String label;

    public ReadOnlyLabel(@Nullable String label) {
        this.label = label;
    }

    @Override
    public @Nullable String getLabel() {
        return label;
    }

    @Override
    public void setLabel(@Nullable String value) {
        throw new IllegalArgumentException("label is read only");
    }

    @Override
    public void load(CompoundTag nbt) {}

    @Override
    public void save(CompoundTag nbt) {
        if (label != null) {
            nbt.putString(TAG_LABEL, label);
        }
    }
}
