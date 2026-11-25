package io.pengudev.opencomputers.client.render;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.driver.item.UpgradeRenderer;
import io.pengudev.opencomputers.api.event.RobotRenderEvent;
import io.pengudev.opencomputers.common.blockentity.RobotBlockEntity;
import io.pengudev.opencomputers.common.item.ItemTooltips;
import io.pengudev.opencomputers.common.item.data.RobotData;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.common.robot.Robot;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ClientConfig;
import io.pengudev.opencomputers.server.component.UpgradeExperience;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * Robots: a pointed top and bottom half with a light band between them in the robot's light
 * color while it runs, hovering a little. They slide while moving, turn smoothly, and swing their tool.
 */
public class RobotRenderer implements BlockEntityRenderer<RobotBlockEntity> {

    public static final ResourceLocation TEXTURE = Constants.resource("textures/block/robot.png");

    private static final float GAP = 1f / 28f;
    private static final float GT = 0.5f + GAP;
    private static final float GB = 0.5f - GAP;

    private static final UpgradeRenderer.MountPoint[] MOUNT_POINT_NAMES = {
            UpgradeRenderer.MountPoint.TopLeft,
            UpgradeRenderer.MountPoint.TopRight,
            UpgradeRenderer.MountPoint.TopBack,
            UpgradeRenderer.MountPoint.BottomLeft,
            UpgradeRenderer.MountPoint.BottomRight,
            UpgradeRenderer.MountPoint.BottomBack,
            UpgradeRenderer.MountPoint.BottomFront };

    private final net.minecraft.client.renderer.entity.ItemRenderer itemRenderer;
    private final Font font;

    public RobotRenderer(BlockEntityRendererProvider.Context context) {
        itemRenderer = context.getItemRenderer();
        font = context.getFont();
    }

    private static RobotRenderEvent.MountPoint[] mountPoints(boolean running) {
        var points = new RobotRenderEvent.MountPoint[MOUNT_POINT_NAMES.length];
        float bottom = running ? -0.2f : -0.14f;
        float[] angles = { 90, -90, 180, 90, -90, 180, 0 };
        for (int i = 0; i < points.length; i++) {
            points[i] = new RobotRenderEvent.MountPoint(MOUNT_POINT_NAMES[i]);
            points[i].offset.set(0, i < 3 ? 0.2f : bottom, 0.24f);
            points[i].rotation.set(0, 1, 0, angles[i]);
        }
        return points;
    }

    @Override
    public void render(RobotBlockEntity proxy, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        Robot robot = proxy.robot();
        Robot.Animation animation = robot.animation();
        float time = (proxy.getLevel() == null ? 0 : proxy.getLevel().getGameTime()) + partialTick;
        int jitter = robot.hashCode() ^ 0xFF;
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        if (animation.isMoving() && animation.moveFrom() != null) {
            BlockPos from = animation.moveFrom();
            BlockPos at = proxy.getBlockPos();
            float remaining = animation.remaining(partialTick);
            pose.translate((from.getX() - at.getX()) * remaining, (from.getY() - at.getY()) * remaining,
                    (from.getZ() - at.getZ()) * remaining);
        }
        float hover = robot.isRunning() ? (float) (Math.sin(jitter + time / 20.0) * 0.03) : -0.03f;
        pose.translate(0, hover, 0);
        if (animation.isTurning()) {
            pose.mulPose(Axis.YP.rotationDegrees(90 * animation.remaining(partialTick) * animation.turnAxis()));
        }
        renderLabel(proxy, robot, pose, buffers, light);
        pose.mulPose(Axis.YP.rotationDegrees(-robot.facing().toYRot()));
        pose.translate(-0.5, -0.5, -0.5);
        var mountPoints = mountPoints(robot.isRunning());
        var event = new RobotRenderEvent(robot, mountPoints);
        if (!MinecraftForge.EVENT_BUS.post(event)) {
            renderChassis(pose, buffers, light, overlay, robot.isRunning(), robot.data().lightColor,
                    jitter + time / 20.0, experienceTint(robot));
        }
        renderTool(proxy, robot, partialTick, pose, buffers, light, overlay);
        renderUpgrades(robot, mountPoints, partialTick, pose, buffers, light, overlay);
        pose.popPose();
    }

    private void renderUpgrades(Robot robot, RobotRenderEvent.MountPoint[] points,
                                float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var available = new LinkedHashSet<>(Arrays.asList(MOUNT_POINT_NAMES));
        ItemStack[] stacks = new ItemStack[points.length];
        var renderers = new UpgradeRenderer[points.length];
        List<ItemStack> wildcards = new ArrayList<>();
        List<ItemStack> parts = new ArrayList<>(robot.data().components);
        parts.addAll(robot.equipment().subList(1, Robot.EQUIPMENT_SLOTS));
        for (ItemStack stack : parts) {
            var renderer = RobotUpgradeRenderer.rendererFor(stack);
            if (stack.isEmpty() || renderer == null) {
                continue;
            }
            var preferred = renderer.computePreferredMountPoint(stack, robot, available);
            if (available.remove(preferred)) {
                int index = Arrays.asList(MOUNT_POINT_NAMES).indexOf(preferred);
                stacks[index] = stack;
                renderers[index] = renderer;
            } else if (preferred == UpgradeRenderer.MountPoint.Any) {
                wildcards.add(stack);
            }
        }
        for (ItemStack stack : wildcards) {
            for (int i = 0; i < stacks.length; i++) {
                if (stacks[i] == null) {
                    stacks[i] = stack;
                    renderers[i] = RobotUpgradeRenderer.rendererFor(stack);
                    break;
                }
            }
        }
        for (int i = 0; i < stacks.length; i++) {
            if (stacks[i] != null) {
                pose.pushPose();
                pose.translate(0.5, 0.5, 0.5);
                renderers[i].render(stacks[i], points[i], robot, partialTick, pose, buffers, light, overlay);
                pose.popPose();
            }
        }
    }

    private void renderLabel(RobotBlockEntity proxy, Robot robot, PoseStack pose, MultiBufferSource buffers,
                             int light) {
        String name = robot.name();
        if (name == null || name.isEmpty() ||
                !ConfigModules.get(ClientConfig.class).robotLabels) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gameRenderer.getMainCamera().getPosition()
                .distanceToSqr(Vec3.atCenterOf(proxy.getBlockPos())) > 64 * 64) {
            return;
        }
        pose.pushPose();
        pose.translate(0, 0.8, 0);
        pose.mulPose(minecraft.getEntityRenderDispatcher().cameraOrientation());
        pose.scale(-0.025f, -0.025f, 0.025f);
        Matrix4f matrix = pose.last().pose();
        float x = -font.width(name) / 2f;
        int background = (int) (minecraft.options.getBackgroundOpacity(0.25f) * 255) << 24;
        font.drawInBatch(name, x, 0, 0x20FFFFFF, false, matrix, buffers,
                Font.DisplayMode.SEE_THROUGH, background, light);
        font.drawInBatch(name, x, 0, 0xFFFFFFFF, false, matrix, buffers,
                Font.DisplayMode.NORMAL, 0, light);
        pose.popPose();
    }

    private void renderTool(RobotBlockEntity proxy, Robot robot, float partialTick, PoseStack pose,
                            MultiBufferSource buffers, int light, int overlay) {
        ItemStack tool = robot.equipment().get(0);
        if (tool.isEmpty() || proxy.getLevel() == null) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5, 0.3, 0.7);
        Robot.Animation animation = robot.animation();
        if (animation.isSwinging()) {
            int cycles = Math.max(animation.ticksTotal() / 10, 1);
            float ticksPerCycle = animation.ticksTotal() / (float) cycles;
            float remaining = (animation.ticksLeft() - partialTick) / ticksPerCycle;
            pose.mulPose(Axis.XP.rotationDegrees((float) (Math.sin((remaining - Math.floor(remaining)) * Math.PI) *
                    45)));
        }
        pose.mulPose(Axis.XP.rotationDegrees(90));
        pose.mulPose(Axis.YP.rotationDegrees(180));
        pose.scale(0.75f, 0.75f, 0.75f);
        itemRenderer.renderStatic(tool, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, light, overlay, pose, buffers,
                proxy.getLevel(), (int) proxy.getBlockPos().asLong());
        pose.popPose();
    }

    private static int experienceTint(Robot robot) {
        double experience = 0;
        for (ItemStack stack : robot.upgradeStacks()) {
            if (stack.is(OCItems.EXPERIENCE_UPGRADE.get())) {
                experience += ItemTooltips.dataTag(stack)
                        .getDouble(UpgradeExperience.TAG_XP);
            }
        }
        if (experience <= 0) {
            return 0xFFFFFF;
        }
        int level = UpgradeExperience.levelFor(experience);
        return level > 19 ? 0x66FFFF : level > 9 ? 0xFFFF66 : 0xFFFFFF;
    }

    public static void renderChassis(PoseStack pose, MultiBufferSource buffers, int light, int overlay,
                                     boolean running, int lightColor, double animationOffset) {
        renderChassis(pose, buffers, light, overlay, running, lightColor, animationOffset, 0xFFFFFF);
    }

    public static void renderChassis(PoseStack pose, MultiBufferSource buffers, int light, int overlay,
                                     boolean running, int lightColor, double animationOffset, int tint) {
        bodyTint = tint;
        VertexConsumer body = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        float size = 0.4f;
        float l = 0.5f - size;
        float h = 0.5f + size;
        pose.pushPose();
        if (!running) {
            pose.translate(0, -2 * GAP, 0);
        }
        // Bottom half: a point at the bottom, the flat side up.
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        float[][] bottom = { { l, GB, l, 0.5f, 0 }, { h, GB, l, 1, 0 }, { h, GB, h, 1, 0.5f },
                { l, GB, h, 0.5f, 0.5f } };
        fan(body, m, n, 0.5f, 0.03f, 0.5f, 0.75f, 0.25f, bottom, light, overlay);
        quad(body, m, n, new float[][] { { l, GB, l, 0, 0.5f }, { l, GB, h, 0, 1 }, { h, GB, h, 0.5f, 1 },
                { h, GB, l, 0.5f, 0.5f } }, 0, 1, 0, light, overlay);
        if (!running) {
            pose.translate(0, -2 * GAP, 0);
            m = pose.last().pose();
        }
        // Top half: a point at the top, the flat side down.
        float[][] top = { { l, GT, h, 0, 0.5f }, { h, GT, h, 0.5f, 0.5f }, { h, GT, l, 0.5f, 0 }, { l, GT, l, 0, 0 } };
        fan(body, m, n, 0.5f, 1, 0.5f, 0.25f, 0.25f, top, light, overlay);
        quad(body, m, n, new float[][] { { l, GT, h, 0, 1 }, { l, GT, l, 0, 0.5f }, { h, GT, l, 0.5f, 0.5f },
                { h, GT, h, 0.5f, 1 } }, 0, -1, 0, light, overlay);
        pose.popPose();
        bodyTint = 0xFFFFFF;
        if (running) {
            renderLight(pose, buffers, lightColor, animationOffset);
        }
    }

    private static int bodyTint = 0xFFFFFF;

    private static void renderLight(PoseStack pose, MultiBufferSource buffers, int color, double offset) {
        VertexConsumer consumer = buffers.getBuffer(OCRenderTypes.glow(TEXTURE));
        float size = 0.3f;
        float l = 0.5f - size;
        float h = 0.5f + size;
        float vStep = 1f / 32f;
        float offsetV = (int) ((offset - Math.floor(offset)) * 16) * vStep;
        float u0 = 0.5f;
        float u1 = 1;
        float v0 = 0.5f + offsetV;
        float v1 = 0.5f + vStep + offsetV;
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;
        Matrix4f m = pose.last().pose();
        float[][][] sides = {
                { { l, GT, l }, { l, GB, l }, { l, GB, h }, { l, GT, h } },
                { { l, GT, h }, { l, GB, h }, { h, GB, h }, { h, GT, h } },
                { { h, GT, h }, { h, GB, h }, { h, GB, l }, { h, GT, l } },
                { { h, GT, l }, { h, GB, l }, { l, GB, l }, { l, GT, l } } };
        float[][] uvs = { { u0, v0 }, { u0, v1 }, { u1, v1 }, { u1, v0 } };
        for (float[][] side : sides) {
            for (int i = 0; i < 4; i++) {
                consumer.vertex(m, side[i][0], side[i][1], side[i][2]).color(r, g, b, 255).uv(uvs[i][0], uvs[i][1])
                        .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0)
                        .endVertex();
            }
        }
    }

    private static void fan(VertexConsumer consumer, Matrix4f m, Matrix3f n, float px, float py, float pz, float pu,
                            float pv, float[][] corners, int light, int overlay) {
        for (int i = 0; i < corners.length; i++) {
            float[] a = corners[i];
            float[] b = corners[(i + 1) % corners.length];
            Vector3f normal = new Vector3f(a[0] - px, a[1] - py, a[2] - pz)
                    .cross(new Vector3f(b[0] - px, b[1] - py, b[2] - pz)).normalize();
            if (py < 0.5f) {
                normal.negate();
            }
            vertex(consumer, m, n, px, py, pz, pu, pv, normal, light, overlay);
            vertex(consumer, m, n, a[0], a[1], a[2], a[3], a[4], normal, light, overlay);
            vertex(consumer, m, n, b[0], b[1], b[2], b[3], b[4], normal, light, overlay);
            vertex(consumer, m, n, b[0], b[1], b[2], b[3], b[4], normal, light, overlay);
        }
    }

    private static void quad(VertexConsumer consumer, Matrix4f m, Matrix3f n, float[][] corners, float nx, float ny,
                             float nz, int light, int overlay) {
        Vector3f normal = new Vector3f(nx, ny, nz);
        for (float[] c : corners) {
            vertex(consumer, m, n, c[0], c[1], c[2], c[3], c[4], normal, light, overlay);
        }
    }

    private static void vertex(VertexConsumer consumer, Matrix4f m, Matrix3f n, float x, float y, float z, float u,
                               float v, Vector3f normal, int light, int overlay) {
        consumer.vertex(m, x, y, z).color((bodyTint >> 16) & 0xFF, (bodyTint >> 8) & 0xFF, bodyTint & 0xFF, 255)
                .uv(u, v).overlayCoords(overlay).uv2(light)
                .normal(n, normal.x(), normal.y(), normal.z()).endVertex();
    }

    @Override
    public boolean shouldRenderOffScreen(RobotBlockEntity proxy) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 64;
    }

    public static final class ItemRenderer extends BlockEntityWithoutLevelRenderer {

        public ItemRenderer() {
            super(Minecraft.getInstance().getBlockEntityRenderDispatcher(),
                    Minecraft.getInstance().getEntityModels());
        }

        @Override
        public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                                 MultiBufferSource buffers, int light, int overlay) {
            RobotData data = new RobotData(stack);
            renderChassis(pose, buffers, light, overlay, false, data.lightColor, 0);
        }
    }
}
