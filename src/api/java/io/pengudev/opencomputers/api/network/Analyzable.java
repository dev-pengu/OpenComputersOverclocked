package io.pengudev.opencomputers.api.network;

import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.HitResult;

/**
 * Allows defining a callback for when a block is right-clicked with an analyzer.
 * <br>
 * Has to be implemented by a {@link  net.minecraft.world.level.block.entity.BlockEntity}, or it will
 * have no effect
 */
public interface Analyzable {
  /**
   * Called when a player uses the analyzer tool on the block entity's block. This can be used to
   * display additional block specific information when the analyzer is used or anything else.
   * <br>
   * Return <tt>null</tt> to suppress any further node information from being displayed
   * @param analyzer the analyzer clicked with
   * @param context the use context for the interaction
   * @return the nodes to display inform for, usually an environment's main node (eg <tt>this.node()</tt>).
   */
  Node[] onAnalyze(ItemStack analyzer, UseOnContext context);

}
