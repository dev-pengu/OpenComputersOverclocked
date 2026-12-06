package io.pengudev.opencomputers.api.prefab;

import io.pengudev.opencomputers.api.driver.SidedBlock;
import java.util.Arrays;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * If you wish to create a block component for a third-party block, i.e. a block
 * for which you do not control the tile entity, such as vanilla blocks, you
 * will need a block driver.
 * <br>
 * This prefab allows creating a driver that works for a specified list of item
 * stacks (to support different blocks with the same id but different metadata
 * values).
 * <br>
 * You still have to provide the implementation for creating its environment, if
 * any.
 * <br>
 * To limit sidedness, I recommend overriding {@link #worksWith(Level, BlockPos, Direction)}
 * and calling <code>super.worksWith</code> in addition to the side check.
 *
 * @see io.pengudev.opencomputers.api.network.ManagedEnvironment
 */
public abstract class DriverSidedBlock implements SidedBlock {
  protected final Block[] blocks;

  protected DriverSidedBlock(final Block... blocks) {
    this.blocks = blocks.clone();
  }

  /**
   * Convenience constructor for existing drivers that pass item stacks.
   * Non-block items and empty stacks are ignored.
   */
  protected DriverSidedBlock(final ItemStack... stacks) {
    this(Arrays.stream(stacks)
        .filter(Objects::nonNull)
        .filter(s -> !s.isEmpty() && s.getItem() instanceof BlockItem)
        .map(s -> ((BlockItem) s.getItem()).getBlock())
        .toArray(Block[]::new));
  }

  @Override
  public boolean worksWith(final Level level, final BlockPos pos, final Direction side) {
    return worksWith(level.getBlockState(pos));
  }

  /**
   * Override this to match on specific block state properties
   * (the replacement for the old metadata check).
   */
  protected boolean worksWith(final BlockState state) {
    for (final Block block : blocks) {
      if (state.is(block)) {
        return true;
      }
    }
    return false;
  }
}
