package io.pengudev.opencomputers.client.render;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.entity.DroneEntity;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

/**
 * Draws drones as a quadcopter: a body and four wings, which flap a little while it's running, with
 * lights on the wings in the drone's light color. It bobs while hovering and tilts in the direction it flies.
 */
public class DroneRenderer extends EntityRenderer<DroneEntity> {

    public static final ResourceLocation TEXTURE = Constants.resource("textures/entity/drone.png");

    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final float ITEM_TILT = (float) Math.toRadians(2);
    private static final int ITEM_LIGHT_COLOR = DroneEntity.DEFAULT_LIGHT_COLOR;

    private static ModelPart root;

    public DroneRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.25f;
    }

    // ----------------------------------------------------------------------- //
    // Model

    private static LayerDefinition createModel() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        parts.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 1).addBox(-3, 1, -3, 6, 1, 6)
                .texOffs(0, 23).addBox(-1, 0, -1, 2, 1, 2)
                .texOffs(0, 17).addBox(-2, -1, -2, 4, 1, 4),
                PartPose.rotation(0, (float) Math.toRadians(45), 0));
        float[][] flaps = { { 1, -7 }, { 1, 1 }, { -7, 1 }, { -7, -7 } };
        float[][] pins = { { 2, -3 }, { 2, 2 }, { -3, 2 }, { -3, -3 } };
        for (int i = 0; i < 4; i++) {
            parts.addOrReplaceChild("wing" + i, CubeListBuilder.create()
                    .texOffs(0, 9).addBox(flaps[i][0], 0, flaps[i][1], 6, 1, 6)
                    .texOffs(0, 27).addBox(pins[i][0], -1, pins[i][1], 1, 3, 1), PartPose.ZERO);
            parts.addOrReplaceChild("light" + i, CubeListBuilder.create()
                    .texOffs(24, 0).addBox(flaps[i][0], 0, flaps[i][1], 6, 1, 6), PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    private static ModelPart root() {
        if (root == null) {
            root = createModel().bakeRoot();
        }
        return root;
    }

    private static void renderModel(PoseStack pose, MultiBufferSource buffers, int light, float[][] flapAngles,
                                    boolean lights, int lightColor) {
        ModelPart root = root();
        VertexConsumer body = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        root.getChild("body").render(pose, body, light, OverlayTexture.NO_OVERLAY);
        for (int i = 0; i < 4; i++) {
            ModelPart wing = root.getChild("wing" + i);
            wing.xRot = flapAngles[i][0];
            wing.zRot = flapAngles[i][1];
            wing.render(pose, body, light, OverlayTexture.NO_OVERLAY);
        }
        if (!lights) {
            return;
        }
        VertexConsumer glow = buffers.getBuffer(OCRenderTypes.glow(TEXTURE));
        float r = ((lightColor >> 16) & 0xFF) / 255f;
        float g = ((lightColor >> 8) & 0xFF) / 255f;
        float b = (lightColor & 0xFF) / 255f;
        for (int i = 0; i < 4; i++) {
            ModelPart lamp = root.getChild("light" + i);
            lamp.xRot = flapAngles[i][0];
            lamp.zRot = flapAngles[i][1];
            lamp.render(pose, glow, light, OverlayTexture.NO_OVERLAY, r, g, b, 1);
        }
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void render(@NotNull DroneEntity drone, float yaw, float partialTick, @NotNull PoseStack pose,
                       @NotNull MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(0, 2 / 16f, 0);
        if (drone.isRunning()) {
            int timeJitter = drone.hashCode() ^ 0xFF;
            pose.translate(0, Math.sin(timeJitter + (drone.level().getGameTime() + partialTick) / 20.0) / 16, 0);
        }
        Vec3 velocity = drone.getDeltaMovement();
        double speed = velocity.length();
        if (speed > 1.0E-4) {
            Vec3 direction = velocity.scale(1 / speed);
            if (Math.abs(direction.dot(UP)) < 0.99) {
                Vec3 axis = direction.cross(UP).normalize();
                float angle = (float) (speed / DroneEntity.MAX_VELOCITY * -20);
                pose.mulPose(Axis.of(new Vector3f((float) axis.x, (float) axis.y, (float) axis.z))
                        .rotationDegrees(angle));
            }
        }
        pose.mulPose(Axis.YP.rotationDegrees(drone.bodyAngle));
        renderModel(pose, buffers, light, drone.flapAngles, drone.isRunning(), drone.lightColor());
        pose.popPose();
        super.render(drone, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull DroneEntity drone) {
        return TEXTURE;
    }

    // ----------------------------------------------------------------------- //

    public static final class ItemRenderer extends BlockEntityWithoutLevelRenderer {

        private static final float[][] TILTS = {
                { ITEM_TILT, ITEM_TILT }, { -ITEM_TILT, ITEM_TILT }, { -ITEM_TILT, -ITEM_TILT },
                { ITEM_TILT, -ITEM_TILT } };

        public ItemRenderer() {
            super(Minecraft.getInstance().getBlockEntityRenderDispatcher(),
                    Minecraft.getInstance().getEntityModels());
        }

        @Override
        public void renderByItem(@NotNull ItemStack stack, @NotNull ItemDisplayContext context,
                                 @NotNull PoseStack pose, @NotNull MultiBufferSource buffers, int light,
                                 int overlay) {
            pose.pushPose();
            pose.translate(0.5, 0.5, 0.5);
            pose.scale(1.5f, 1.5f, 1.5f);
            renderModel(pose, buffers, light, TILTS, true, ITEM_LIGHT_COLOR);
            pose.popPose();
        }
    }
}
