package io.pengudev.opencomputers.client.render;

import io.pengudev.opencomputers.common.item.HoverBootsItem;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.registries.ForgeRegistries;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.jetbrains.annotations.NotNull;

/**
 * Draws worn hover boots: a small drone under each foot, two wings each, with their lights glowing in the boots'
 * color. A render layer rather than an armor model so the lights can use their own (additive, full bright) render
 * type, like drones' lights; the armor layer draws {@link #emptyArmorModel()} for them instead.
 */
public class HoverBootsLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {

    private static final float LEFT_OFFSET = 10.11f;
    private static final float RIGHT_OFFSET = 10.1f;

    private static ModelPart model;
    private static HumanoidModel<LivingEntity> emptyArmorModel;

    public HoverBootsLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    // ----------------------------------------------------------------------- //

    private static LayerDefinition createModel() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 1).addBox(-3, 1, -3, 6, 1, 6)
                .texOffs(0, 23).addBox(-1, 0, -1, 2, 1, 2)
                .texOffs(0, 17).addBox(-2, -1, -2, 4, 1, 4),
                PartPose.rotation(0, (float) Math.toRadians(45), 0));
        float[][] flaps = { { -1, -7 }, { -1, 1 }, { -5, 1 }, { -5, -7 } };
        float[][] pins = { { 0, -3 }, { 0, 2 }, { -1, 2 }, { -1, -3 } };
        for (int i = 0; i < 4; i++) {
            root.addOrReplaceChild("wing" + i, CubeListBuilder.create()
                    .texOffs(0, 9).addBox(flaps[i][0], 0, flaps[i][1], 6, 1, 6)
                    .texOffs(0, 27).addBox(pins[i][0], -1, pins[i][1], 1, 3, 1), PartPose.ZERO);
            root.addOrReplaceChild("light" + i, CubeListBuilder.create()
                    .texOffs(24, 0).addBox(flaps[i][0], 0, flaps[i][1], 6, 1, 6), PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    private static ModelPart model() {
        if (model == null) {
            model = createModel().bakeRoot();
        }
        return model;
    }

    public static HumanoidModel<LivingEntity> emptyArmorModel() {
        if (emptyArmorModel == null) {
            MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0);
            PartDefinition root = mesh.getRoot();
            for (String part : new String[] { "head", "hat", "body", "right_arm", "left_arm", "right_leg",
                    "left_leg" }) {
                root.addOrReplaceChild(part, CubeListBuilder.create(), PartPose.ZERO);
            }
            emptyArmorModel = new HumanoidModel<>(LayerDefinition.create(mesh, 64, 32).bakeRoot());
        }
        return emptyArmorModel;
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void render(@NotNull PoseStack pose, @NotNull MultiBufferSource buffers, int light, T entity,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw,
                       float headPitch) {
        ItemStack stack = entity.getItemBySlot(EquipmentSlot.FEET);
        if (!(stack.getItem() instanceof HoverBootsItem)) {
            return;
        }
        M parent = getParentModel();
        int color = HoverBootsItem.color(stack);
        float r = ((color >> 16) & 0xFF) / 255f;
        float g = ((color >> 8) & 0xFF) / 255f;
        float b = (color & 0xFF) / 255f;
        VertexConsumer body = buffers.getBuffer(RenderType.armorCutoutNoCull(DroneRenderer.TEXTURE));
        pose.pushPose();
        if (parent.young) {
            pose.scale(0.5f, 0.5f, 0.5f);
            pose.translate(0, 24 / 16f, 0);
        }
        foot(pose, body, light, parent.leftLeg, LEFT_OFFSET, 0);
        foot(pose, body, light, parent.rightLeg, RIGHT_OFFSET, 2);
        VertexConsumer glow = buffers.getBuffer(OCRenderTypes.glow(DroneRenderer.TEXTURE));
        lights(pose, glow, light, parent.leftLeg, LEFT_OFFSET, 0, r, g, b);
        lights(pose, glow, light, parent.rightLeg, RIGHT_OFFSET, 2, r, g, b);
        pose.popPose();
    }

    private static void foot(PoseStack pose, VertexConsumer buffer, int light, ModelPart leg, float offset,
                             int firstWing) {
        if (!leg.visible) {
            return;
        }
        ModelPart model = model();
        pose.pushPose();
        leg.translateAndRotate(pose);
        pose.translate(0, offset / 16, 0);
        model.getChild("body").render(pose, buffer, light, OverlayTexture.NO_OVERLAY);
        model.getChild("wing" + firstWing).render(pose, buffer, light, OverlayTexture.NO_OVERLAY);
        model.getChild("wing" + (firstWing + 1)).render(pose, buffer, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    private static void lights(PoseStack pose, VertexConsumer buffer, int light, ModelPart leg, float offset,
                               int firstWing, float r, float g, float b) {
        if (!leg.visible) {
            return;
        }
        ModelPart model = model();
        pose.pushPose();
        leg.translateAndRotate(pose);
        pose.translate(0, offset / 16, 0);
        model.getChild("light" + firstWing).render(pose, buffer, light, OverlayTexture.NO_OVERLAY, r, g, b, 1);
        model.getChild("light" + (firstWing + 1)).render(pose, buffer, light, OverlayTexture.NO_OVERLAY, r, g, b, 1);
        pose.popPose();
    }

    // ----------------------------------------------------------------------- //

    @SuppressWarnings({ "unchecked", "rawtypes" })
    public static void addLayers(EntityRenderersEvent.AddLayers e) {
        for (String skin : e.getSkins()) {
            add(e.getSkin(skin));
        }
        for (EntityType<?> type : ForgeRegistries.ENTITY_TYPES.getValues()) {
            Object renderer = e.getRenderer((EntityType) type);
            add(renderer);
        }
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    private static void add(Object renderer) {
        if (renderer instanceof LivingEntityRenderer living && living.getModel() instanceof HumanoidModel) {
            living.addLayer(new HoverBootsLayer(living));
        }
    }
}
