package io.pengudev.opencomputers.api;

import net.minecraft.nbt.CompoundTag;

/**
 * An object that can be persisted to an NBT tag and restored back from it
 */
public interface Persistable {

    /**
     * Restores a previous state of the object from the specified CompoundTag
     * @param nbt the tag to read state from
     */
    void load(CompoundTag nbt);

    /**
     * Saves the current state of the object into the specified CompoundTag.
     * <br>
     * This should write state in such a way that it can be restored via {@link #load}.
     * @param nbt the tag to save state to
     */
    void save(CompoundTag nbt);
}
