package io.pengudev.opencomputers.api.network;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.core.Direction;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Allows an environment to specify different node access for its different sides.
 */
public interface SidedEnvironment {

  /**
   * The node this environment uses for the specified side. The provided side is relative to the
   * environment.
   * @param side the side to get the node for
   * @return the node for the specified side
   */
  Node sidedNode(Direction side);

  /**
   * Whether the environment provides a node to connect to on the specified side
   * <br>
   * This is intended for the client side, i.e. rendering related things,
   * since nodes are not created on the client side.
   * <br>
   * The side is relative to the environment, same as for <tt>sidedNode</tt>.
   * @param side the side to check for
   * @return whether the environment provides a node for the specified side
   */
   @OnlyIn(Dist.CLIENT)
  boolean canConnect(Direction side);
}
