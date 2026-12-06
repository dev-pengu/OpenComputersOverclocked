package io.pengudev.opencomputers.api.driver;

import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Interface for side-aware block component drivers. This driver type is used for components that
 * are blocks, but cannot be modified to or dont want to have their {@link net.minecraft.world.level.block.entity.BlockEntity}
 * implement one of the interfaces for environments ({@link io.pengudev.opencomputers.api.network.Environment}
 * or {@link io.pengudev.opencomputers.api.network.SidedEnvironment})
 * <br>
 * A block driver is used by <tt>Adapter</tt> blocks to check its neighbors and whether those
 * neighbors should be treated as components or not. If a driver is present, it will be used to
 * create a {@link io.pengudev.opencomputers.api.network.ManagedEnvironment} that is managed by the
 * adapter.
 * <br>
 * Side-aware block drivers are queried before regular block drivers because of their specificity.
 */
public interface SidedBlock extends Driver {
  /**
   * Used to determine the block types this driver handles. The side is relative to the block.
   * @param level the world in which the block to check lives
   * @param pos the block position of the block to check
   * @param side the side of the block to check
   * @return <tt>true</tt> if the block is supported; <tt>false</tt> otherwise
   */
  boolean worksWith(Level level, BlockPos pos, Direction side);

  /**
   * Create a new managed environment interfacing the specified block. This is used to connect the
   * component to connect the component to the component network when it is detected next to an
   * <tt>Adapter</tt>. Components that are not part of the component network probably don't make
   * much sense, but it is possible to opt to not implement this, eg return <tt>null</tt>
   * <br>
   * This is expected to return a <em>new instance</em> each time it is called. The created
   * instance's life cycle is managed by the <tt>Adapter</tt> block that caused its creation.
   * <br>
   * The is relative to the block.
   * @param level the world containing the block to get the environment
   * @param pos the block position of the block to get the environment
   * @param side the side of the block to check
   * @return the environment for the block at that location
   */
  ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side);
}
