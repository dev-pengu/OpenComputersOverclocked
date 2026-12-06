package io.pengudev.opencomputers.api.event;

import io.pengudev.opencomputers.api.driver.item.UpgradeRenderer;
import io.pengudev.opencomputers.api.driver.item.UpgradeRenderer.MountPoint;
import io.pengudev.opencomputers.api.internal.Agent;
import io.pengudev.opencomputers.api.internal.Robot;
import java.util.Set;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.Cancelable;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * Fired directly before the robot's chassis is rendered. If this event is canceled, the chassis will
 * not be rendered. The robot instance may be null in this event, in case the render pass is for
 * rendering the robot in an inventory.
 */
@Cancelable
public class RobotRenderEvent extends RobotEvent{

  /**
   * Points on the robot at which component models may be rendered.
   * By convention, components should be rendered in order of their slots, meaning that some
   * components may not be rendered at all, if there are not enough mount points. The equipped tool
   * is rendered at a fixed position, this list does not contain a mount point for it
   */
  public final MountPoint[] mountPoints;

  public RobotRenderEvent(Agent agent, MountPoint[] mountPoints) {
    super(agent);
    this.mountPoints = mountPoints;
  }

  /**
   * Describes points on the robot model at which components are "mounted",
   * i.e. where component models may be rendered.
   */
  public static class MountPoint {

    /**
     * the position of the mount point, relative to the robot's center. For the purposes of this
     * offset, the robot is always facing south (Z axis is forward)
     * <br>
     * Rotation is applied before the translation
     */
    public final Vector3f offset = new Vector3f(0, 0, 0);

    /**
     * The orientation of the mount point specified by the angle and the vector to rotate around.
     * The <tt>W</tt> component of the vector is the rotation
     * <br>
     * Rotation is applied before the translation
     */
    public final Vector4f rotation = new Vector4f(0, 0, 0, 0);

    /**
     * The mount point's reference. This is what's used in {@link io.pengudev.opencomputers.api.driver.item.UpgradeRenderer#computePreferredMountPoint(ItemStack, Robot, Set)}
     */
    public final UpgradeRenderer.MountPoint reference;

    public MountPoint() { reference = UpgradeRenderer.MountPoint.None; }

    public MountPoint(UpgradeRenderer.MountPoint reference) { this.reference = reference; }
  }
}
