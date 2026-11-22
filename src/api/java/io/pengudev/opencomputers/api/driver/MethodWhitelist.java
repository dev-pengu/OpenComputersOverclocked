package io.pengudev.opencomputers.api.driver;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * This interface can be implemented to enforce a method whitelist.
 * <br>
 * When drivers are collected for a block, they are combined into a compound driver. This compound
 * driver will in turn generate a compound environment that wraps the contributing environments.
 * Which in turn results in the block's component containing the list of methods from all drivers
 * that apply to the block.
 * <br>
 * In some scenarios this may not be desired. Instead, only a select list of methods should be shown
 * for a block - for example suppression of container functionality if a BlockEntity implements
 * Container. To do so, implement this interface in the <em>environment</em> that you return from
 * your driver's {@link SidedBlock#createEnvironment(Level, BlockPos, Direction)} method and provide
 * the names of the allowed methods from {@link #whitelistedMethods()}
 */
public interface MethodWhitelist {
  /**
   * The list of methods allowed to be exposed for blocks this driver is used for. The names must
   * exactly match the names of the methods they allow
   *
   * @return the list of allowed methods.
   */
  String[] whitelistedMethods();
}
