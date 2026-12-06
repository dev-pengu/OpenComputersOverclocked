package io.pengudev.opencomputers.common.facade;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import java.util.Arrays;

/**
 * A cable's facades, one per side or none: immutable, so it can be handed to the renderer as model data. Facades are
 * always their block's default state, and stored by block id. Each side also remembers whether it was put on as an
 * AE2 facade, so it comes off as one again; see {@link Facades#stack}.
 */
public final class FacadeSet {

    public static final FacadeSet EMPTY = new FacadeSet(new BlockState[Facades.SIDES], 0);
    private static final String AE2_TAG = "ae2";

    private final BlockState[] facades;
    private final int mask;
    private final int ae2;

    private FacadeSet(BlockState[] facades, int ae2) {
        this.facades = facades;
        int mask = 0;
        for (int i = 0; i < facades.length; i++) {
            if (facades[i] != null) {
                mask |= 1 << i;
            }
        }
        this.mask = mask;
        this.ae2 = ae2 & mask;
    }

    public @Nullable BlockState get(Direction side) {
        return facades[side.get3DDataValue()];
    }

    public int mask() {
        return mask;
    }

    public boolean isEmpty() {
        return mask == 0;
    }

    /** Whether the side's facade was put on as an AE2 facade. */
    public boolean isAE2(Direction side) {
        return (ae2 & 1 << side.get3DDataValue()) != 0;
    }

    public FacadeSet with(Direction side, @Nullable BlockState facade) {
        return with(side, facade, false);
    }

    public FacadeSet with(Direction side, @Nullable BlockState facade, boolean ae2) {
        BlockState[] copy = facades.clone();
        copy[side.get3DDataValue()] = facade;
        int bit = 1 << side.get3DDataValue();
        return new FacadeSet(copy, ae2 ? this.ae2 | bit : this.ae2 & ~bit);
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        for (Direction side : Direction.values()) {
            BlockState facade = get(side);
            if (facade != null) {
                tag.putString(side.getSerializedName(), BuiltInRegistries.BLOCK.getKey(facade.getBlock()).toString());
            }
        }
        if (ae2 != 0) {
            tag.putByte(AE2_TAG, (byte) ae2);
        }
        return tag;
    }

    public static FacadeSet load(CompoundTag tag) {
        BlockState[] facades = new BlockState[Facades.SIDES];
        for (Direction side : Direction.values()) {
            ResourceLocation id = ResourceLocation.tryParse(tag.getString(side.getSerializedName()));
            Block block = id == null ? Blocks.AIR : BuiltInRegistries.BLOCK.get(id);
            if (Facades.isValid(block)) {
                facades[side.get3DDataValue()] = block.defaultBlockState();
            }
        }
        return new FacadeSet(facades, tag.getByte(AE2_TAG));
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof FacadeSet other && ae2 == other.ae2 && Arrays.equals(facades, other.facades);
    }

    @Override
    public int hashCode() {
        return 31 * Arrays.hashCode(facades) + ae2;
    }
}
