package io.pengudev.opencomputers.common.block;

import io.pengudev.opencomputers.common.blockentity.CarpetedCapacitorBlockEntity;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

/** The carpeted capacitor, see {@link CarpetedCapacitorBlockEntity}. */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class CarpetedCapacitorBlock extends CapacitorBlock {

    public CarpetedCapacitorBlock(Properties properties) {
        super(properties);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CarpetedCapacitorBlockEntity(pos, state);
    }
}
