package io.pengudev.opencomputers.api.internal;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import io.pengudev.opencomputers.api.network.Environment;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import net.minecraft.world.WorldlyContainer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fluids.capability.IFluidHandler;

/**
 * This interface allows interaction with robots. <br>
 * It is intended to be used by components when installed in a robot. In that case, the robot in
 * question is the block entity passed to item driver when asked to create the component's
 * environment. <br>
 * A robot's inventory contains component items and items in the actual inventory. The physical
 * layout in the underlying 'real' inventory is as follows:
 *
 * <ul>
 *   <li>Tool
 *   <li><tt>equipmentInventory.getSizeInventory</tt> hot-swappable components.
 *   <li><tt>mainInventory.getSizeInventory</tt> internal inventory slots.
 *   <li><tt>componentCount</tt> hard-wired components.
 * </ul>
 *
 * Note that there may be no hot-swappable (or even built-in) components or no inventory, depending
 * on the configuration of the robot. The hard-wired components cannot be changed
 * (removed/replaced). <br>
 * This interface is <em>not meant to be implemented</em>, just used.
 */
public interface Robot
    extends Agent, Environment, EnvironmentHost, Tiered, IFluidHandler, WorldlyContainer {

  /**
   * The number of built-in components in this robot.
   */
  int componentCount();

  /**
   * Get the environment for the component in the specified slot.
   * <br>
   * This operates on the underlying, real container, as described in the top level comment. This
   * will return <tt>null</tt> for slots that do not contain components or components that do not
   * have an environment.
   * @param index the index of the slot from which to get the environment
   * @return the environment for that slot, or <tt>null</tt>
   */
  Environment getComponentInSlot(int index);

  /**
   * Sends the state of the <em>item</em> in the specified slot to the client if it is an upgrade.
   * <br>
   * Use this to update the state of an upgrade in that slot for rendering purposes (e.g. this is
   * used by the generator upgrade to update the active state so the renderer knows which texture
   * to use).
   * <br>
   * Keep the number of calls to this function low, since each call causes a network packet to be
   * sent
   */
  void synchronizeSlot(int slot);

  /**
   * Returns whether the robot is currently running or not to render the animation.
   * <br>
   * This is explicitly meant for client side use, to allow upgrade renderers to know whether to
   * resume animations or not, based on whether the robot is currently powered on or not.
   */
   @OnlyIn(Dist.CLIENT)
  boolean shouldAnimate();
}
