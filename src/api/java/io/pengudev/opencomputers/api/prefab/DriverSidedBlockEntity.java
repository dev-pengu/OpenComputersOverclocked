package io.pengudev.opencomputers.api.prefab;

import io.pengudev.opencomputers.api.driver.SidedBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * To limit sidedness, I recommend overriding {@link #worksWith(Level, BlockPos, Direction)}
 * and calling <code>super.worksWith</code> in addition to the side check.
 */
public abstract class DriverSidedBlockEntity implements SidedBlock {
  public abstract Class<?> getBlockEntityClass();

  @Override
  public boolean worksWith(Level level, BlockPos pos, Direction side) {
    final Class<?> filter = getBlockEntityClass();
    if (filter == null) {
      // This can happen if filter classes are deduced by reflection and
      // the class in question is not present.
      return false;
    }
    final BlockEntity blockEntity = level.getBlockEntity(pos);
    return blockEntity != null && filter.isAssignableFrom(blockEntity.getClass());
  }
}
