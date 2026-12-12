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
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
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

import com.google.common.util.concurrent.AtomicDouble;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;

/**
 * Robots: a small box body on two hover pods, with a neck and a visor head that holds the robot's tool. While running
 * the pods' thrusters, the chest light and the eyes glow in the robot's light color and it hovers; switched off it
 * rests on its pods. Robots slide while moving, turn smoothly, and nod their head to swing their tool. Upgrades are
 * mounted on the back of the body.
 */
public class RobotRenderer implements BlockEntityRenderer<RobotBlockEntity> {

    public static final ResourceLocation TEXTURE = Constants.resource("textures/block/robot.png");

    /** How far a switched-off robot sinks, to rest its pods on the ground. */
    private static final float REST_DROP = 1 / 16f;
    /** Where the head pivots (the top of the neck), above the bottom of the block. */
    private static final float HEAD_PIVOT_Y = 12 / 16f;
    /** How far the head nods while swinging a tool, in degrees. */
    private static final float SWING_ANGLE = 35;

    private static ModelPart root;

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

    /**
     * The mount points, relative to the robot's centre: two rows of three on the back of the body, and one on top of
     * the body behind the head. All face backwards (rotated half a turn), so +z points away from the robot's back.
     */
    private static RobotRenderEvent.MountPoint[] mountPoints(boolean running) {
        var points = new RobotRenderEvent.MountPoint[MOUNT_POINT_NAMES.length];
        float drop = running ? 0 : -REST_DROP;
        // Back of the body at 5 px behind the centre; modules are 0.2 blocks, sunk slightly into it.
        float back = 5 / 16f + 0.08f;
        float top = (8.2f - 8) / 16f + drop;
        float bottom = (4.8f - 8) / 16f + drop;
        float[][] offsets = {
                { -0.2f, top, back }, { 0.2f, top, back }, { 0, top, back },
                { -0.2f, bottom, back }, { 0.2f, bottom, back }, { 0, bottom, back },
                { 0, (11.6f - 8) / 16f + drop, 0.2f } };
        for (int i = 0; i < points.length; i++) {
            points[i] = new RobotRenderEvent.MountPoint(MOUNT_POINT_NAMES[i]);
            points[i].offset.set(offsets[i][0], offsets[i][1], offsets[i][2]);
            points[i].rotation.set(0, 1, 0, 180);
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
        float hover = robot.isRunning() ? (float) (Math.sin(jitter + time / 20.0) * 0.03) : 0;
        pose.translate(0, hover, 0);
        if (animation.isTurning()) {
            pose.mulPose(Axis.YP.rotationDegrees(90 * animation.remaining(partialTick) * animation.turnAxis()));
        }
        renderLabel(proxy, robot, pose, buffers, light);
        pose.mulPose(Axis.YP.rotationDegrees(-robot.facing().toYRot()));
        pose.translate(-0.5, -0.5, -0.5);
        var mountPoints = mountPoints(robot.isRunning());
        var event = new RobotRenderEvent(robot, mountPoints);
        float headPitch = swingAngle(robot, partialTick);
        if (!MinecraftForge.EVENT_BUS.post(event)) {
            renderChassis(pose, buffers, light, overlay, robot.isRunning(), robot.data().lightColor,
                    jitter + time / 20.0, experienceTint(robot), headPitch);
        }
        renderTool(proxy, robot, headPitch, pose, buffers, light, overlay);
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
        for (int slot = 1; slot < Robot.EQUIPMENT_SLOTS; slot++) {
            parts.add(robot.inventory().getItem(slot));
        }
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

    /** The head's nod while swinging the tool, in degrees, down positive. */
    private static float swingAngle(Robot robot, float partialTick) {
        Robot.Animation animation = robot.animation();
        if (!animation.isSwinging()) {
            return 0;
        }
        int cycles = Math.max(animation.ticksTotal() / 10, 1);
        float ticksPerCycle = animation.ticksTotal() / (float) cycles;
        float remaining = (animation.ticksLeft() - partialTick) / ticksPerCycle;
        return (float) (Math.sin((remaining - Math.floor(remaining)) * Math.PI) * SWING_ANGLE);
    }

    /** The tool, held by the head: just below the visor's front, nodding with the head. */
    private void renderTool(RobotBlockEntity proxy, Robot robot, float headPitch, PoseStack pose,
                            MultiBufferSource buffers, int light, int overlay) {
        ItemStack tool = robot.inventory().tool();
        if (tool.isEmpty() || proxy.getLevel() == null) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5, HEAD_PIVOT_Y - (robot.isRunning() ? 0 : REST_DROP), 0.5);
        pose.mulPose(Axis.XP.rotationDegrees(headPitch));
        pose.translate(0, -0.5 / 16, 4.5 / 16);
        pose.mulPose(Axis.XP.rotationDegrees(90));
        pose.mulPose(Axis.YP.rotationDegrees(180));
        pose.scale(0.5f, 0.5f, 0.5f);
        itemRenderer.renderStatic(tool, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, light, overlay, pose, buffers,
                proxy.getLevel(), (int) proxy.getBlockPos().asLong());
        pose.popPose();
    }

    private static int experienceTint(Robot robot) {
        AtomicDouble experience = new AtomicDouble(0);
        for (ItemStack stack : robot.upgradeStacks()) {
            if (stack.is(OCItems.EXPERIENCE_UPGRADE.get())) {
                Optional.ofNullable(ItemTooltips.dataTag(stack))
                        .ifPresent(tag -> experience.addAndGet(tag
                                .getDouble(UpgradeExperience.TAG_XP)));
            }
        }
        if (experience.get() <= 0) {
            return 0xFFFFFF;
        }
        int level = UpgradeExperience.levelFor(experience.get());
        return level > 19 ? 0x66FFFF : level > 9 ? 0xFFFF66 : 0xFFFFFF;
    }

    public static void renderChassis(PoseStack pose, MultiBufferSource buffers, int light, int overlay,
                                     boolean running, int lightColor, double animationOffset) {
        renderChassis(pose, buffers, light, overlay, running, lightColor, animationOffset, 0xFFFFFF, 0);
    }

    public static void renderChassis(PoseStack pose, MultiBufferSource buffers, int light, int overlay,
                                     boolean running, int lightColor, double animationOffset, int tint) {
        renderChassis(pose, buffers, light, overlay, running, lightColor, animationOffset, tint, 0);
    }

    /**
     * Draws the robot's body in the unit cube, its front towards +z: tinted with the tint, its lights in the light
     * colour while running, the head nodded down by the pitch in degrees.
     */
    public static void renderChassis(PoseStack pose, MultiBufferSource buffers, int light, int overlay,
                                     boolean running, int lightColor, double animationOffset, int tint,
                                     float headPitch) {
        ModelPart model = root();
        pose.pushPose();
        pose.translate(0.5, running ? 0 : -REST_DROP, 0.5);
        // Model space: up is -y and the front is -z, like entity models.
        pose.mulPose(Axis.XP.rotationDegrees(180));
        float pitch = (float) Math.toRadians(headPitch);
        model.getChild("head").xRot = pitch;
        model.getChild("eyes").xRot = pitch;
        VertexConsumer body = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        float r = ((tint >> 16) & 0xFF) / 255f;
        float g = ((tint >> 8) & 0xFF) / 255f;
        float b = (tint & 0xFF) / 255f;
        for (String part : new String[] { "body", "pods", "neck", "head" }) {
            model.getChild(part).render(pose, body, light, overlay, r, g, b, 1);
        }
        if (running) {
            VertexConsumer glow = buffers.getBuffer(OCRenderTypes.glow(TEXTURE));
            float lr = ((lightColor >> 16) & 0xFF) / 255f;
            float lg = ((lightColor >> 8) & 0xFF) / 255f;
            float lb = (lightColor & 0xFF) / 255f;
            model.getChild("chest").render(pose, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, lr, lg,
                    lb, 1);
            model.getChild("eyes").render(pose, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, lr, lg,
                    lb, 1);
            // The thrusters pulse gently.
            float pulse = 0.75f + 0.25f * (float) Math.sin(animationOffset * Math.PI * 2);
            model.getChild("thrust").render(pose, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                    lr * pulse, lg * pulse, lb * pulse, 1);
        }
        pose.popPose();
    }

    /**
     * The model, in pixels with up -y and the front -z. The texture (64x64, box UV): body (0,0), head (0,18), neck
     * (28,18), pods (0,26), thrusters (40,8); the light layers: eyes (40,0), thruster glow (40,18), chest (0,46).
     */
    private static LayerDefinition createModel() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        // The body: 10x7x10, from 3 to 10 px up.
        parts.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-5, -10, -5, 10, 7, 10),
                PartPose.ZERO);
        parts.addOrReplaceChild("chest", CubeListBuilder.create().texOffs(0, 46).addBox(-5, -10, -5, 10, 7, 10),
                PartPose.ZERO);
        // Hover pods along both sides, 2 to 4 px up, with a thruster under each, 1 to 2 px up.
        parts.addOrReplaceChild("pods", CubeListBuilder.create()
                .texOffs(0, 26).addBox(-7, -4, -5, 3, 2, 10)
                .texOffs(0, 26).mirror().addBox(4, -4, -5, 3, 2, 10).mirror(false)
                .texOffs(40, 8).addBox(-6.5f, -2, -4, 2, 1, 8)
                .texOffs(40, 8).mirror().addBox(4.5f, -2, -4, 2, 1, 8).mirror(false), PartPose.ZERO);
        parts.addOrReplaceChild("thrust", CubeListBuilder.create()
                .texOffs(40, 18).addBox(-6.5f, -2, -4, 2, 1, 8)
                .texOffs(40, 18).mirror().addBox(4.5f, -2, -4, 2, 1, 8).mirror(false), PartPose.ZERO);
        // The neck, 10 to 12 px up, and the head pivoting on its top, reaching forward.
        parts.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(28, 18).addBox(-1, -12, -1, 2, 2, 2),
                PartPose.ZERO);
        parts.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 18).addBox(-4, -3, -3, 8, 3, 4),
                PartPose.offset(0, -12, 0));
        parts.addOrReplaceChild("eyes", CubeListBuilder.create().texOffs(40, 0).addBox(-4, -3, -3, 8, 3, 4),
                PartPose.offset(0, -12, 0));
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static ModelPart root() {
        if (root == null) {
            root = createModel().bakeRoot();
        }
        return root;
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
