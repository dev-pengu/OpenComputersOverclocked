package io.pengudev.opencomputers.client.render;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import org.joml.Matrix4f;

/** Draws textures over the front face of a block, unaffected by light, like status lights. */
final class FrontOverlay {

    /** How far in front of the face overlays are drawn, in blocks. */
    private static final float OFFSET = 0.002f;

    private FrontOverlay() {}

    /** Sets up the pose so (0, 0) is the top left of the face and (16, 16) the bottom right, in pixels. */
    static void begin(PoseStack pose, Direction facing) {
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        // Turn so +Z points out of the front face.
        switch (facing) {
            case UP -> pose.mulPose(Axis.XP.rotationDegrees(-90));
            case DOWN -> pose.mulPose(Axis.XP.rotationDegrees(90));
            default -> pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        }
        pose.translate(-0.5, 0.5, 0.5 + OFFSET);
        pose.scale(1 / 16f, -1 / 16f, 1 / 16f);
    }

    static void end(PoseStack pose) {
        pose.popPose();
    }

    /** Draws the whole texture over the face. */
    static void draw(PoseStack pose, MultiBufferSource buffers, ResourceLocation texture) {
        draw(pose, buffers, texture, 1);
    }

    /** Draws the whole texture over the face, faded by the alpha in [0, 1]. */
    static void draw(PoseStack pose, MultiBufferSource buffers, ResourceLocation texture, float alpha) {
        Matrix4f matrix = pose.last().pose();
        int light = LightTexture.FULL_BRIGHT;
        int a = Math.max(0, Math.min(255, (int) (alpha * 255)));
        VertexConsumer consumer = buffers.getBuffer(RenderType.text(texture));
        consumer.vertex(matrix, 0, 0, 0).color(255, 255, 255, a).uv(0, 0).uv2(light).endVertex();
        consumer.vertex(matrix, 0, 16, 0).color(255, 255, 255, a).uv(0, 1).uv2(light).endVertex();
        consumer.vertex(matrix, 16, 16, 0).color(255, 255, 255, a).uv(1, 1).uv2(light).endVertex();
        consumer.vertex(matrix, 16, 0, 0).color(255, 255, 255, a).uv(1, 0).uv2(light).endVertex();
    }

    /** Whether a recently accessed disk's activity light is on: it flickers for a moment after each access. */
    static boolean showActivity(long lastAccess) {
        return System.currentTimeMillis() - lastAccess < 400 && Math.random() > 0.1;
    }
}
