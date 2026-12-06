package io.pengudev.opencomputers.common.block;

import io.pengudev.opencomputers.common.blockentity.CreativeRfGeneratorBlockEntity;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

/** The creative RF generator, see {@link CreativeRfGeneratorBlockEntity}. */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class CreativeRfGeneratorBlock extends BaseEntityBlock {

    public CreativeRfGeneratorBlock(Properties properties) {
        super(properties);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CreativeRfGeneratorBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                            BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, OCBlockEntities.CREATIVE_RF_GENERATOR.get(),
                (l, pos, s, blockEntity) -> blockEntity.serverTick());
    }
}
