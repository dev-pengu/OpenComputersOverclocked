package io.pengudev.opencomputers.api.driver.item;

import io.pengudev.opencomputers.api.event.RobotRenderEvent;
import io.pengudev.opencomputers.api.internal.Robot;

import net.minecraft.world.item.ItemStack;

import java.util.Set;

/**
 * This interface can be implemented by items to allow custom rendering of upgrades installed in
 * robots. Upgrades installed in a robot can have an external representation. This is achieved by
 * implementing this interface on an item that serves as a renderable upgrade. When the robot is
 * rendered, each equipped upgrade is checked for this interface, and if present, the {@link #render}
 * method is called
 */
public interface UpgradeRenderer {

    /**
     * Returns which mount point this renderer wants to render the specified upgrade in
     * 
     * @param stack                the item stack of the upgrade to render
     * @param robot                the robot the upgrade is rendered on
     * @param availableMountPoints the mount points available for rendering in
     * @return the mount point to reserve for the upgrade
     */
    MountPoint computePreferredMountPoint(ItemStack stack, Robot robot, Set<MountPoint> availableMountPoints);

    /**
     * Render the specified upgrade on a robot. The pose will be such that the origin is the center
     * of the robot, facing towards +Z. This is what the offset of the mount-point is relative to; its
     * rotation is applied first. If the stack cannot be rendered, the renderer should indicate so in
     * {@link #computePreferredMountPoint(ItemStack, Robot, Set)} otherwise it will still consume a mount point.
     * 
     * @param stack      the item stack of the upgrade to render
     * @param mountPoint the mount-point to render the upgrade at
     * @param robot      the robot the upgrade is rendered on
     * @param pt         partial tick time, eg. for animations
     * @param pose       the pose to render with
     * @param buffers    the buffers to render into
     * @param light      the packed light at the robot
     * @param overlay    the packed overlay
     */
    void render(ItemStack stack, RobotRenderEvent.MountPoint mountPoint, Robot robot, float pt,
                com.mojang.blaze3d.vertex.PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers,
                int light, int overlay);

    enum MountPoint {
        /**
         * Should not be rendered at all
         */
        None,
        /**
         * Upgrade doesn't care where it's being rendered
         */
        Any,
        TopLeft,
        TopRight,
        TopBack,
        BottomLeft,
        BottomRight,
        BottomBack,
        BottomFront
    }
}
