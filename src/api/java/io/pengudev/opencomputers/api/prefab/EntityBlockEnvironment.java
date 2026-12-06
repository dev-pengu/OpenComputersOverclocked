package io.pengudev.opencomputers.api.prefab;

import javax.annotation.Nullable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public abstract class EntityBlockEnvironment extends Block implements EntityBlock {

  public EntityBlockEnvironment(Properties properties) {
    super(properties);
  }

  @Nullable
  @Override
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
      Level level, BlockState state, BlockEntityType<T> type) {
    if (level.isClientSide) return null;
    return (lvl, pos, st, be) -> {
      if (be instanceof BlockEntitySidedEnvironment env) env.serverTick();
      else if (be instanceof BlockEntityEnvironment env) env.serverTick();
    };
  }
}
