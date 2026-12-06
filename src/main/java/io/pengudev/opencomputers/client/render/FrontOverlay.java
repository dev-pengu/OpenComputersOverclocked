package io.pengudev.opencomputers.client.render;

import io.pengudev.opencomputers.Constants;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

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
        begin(pose, facing, 0);
    }

    /**
     * Like {@link #begin(PoseStack, Direction)}, on a plate sunk {@code depth} pixels into the face, for blocks
     * whose lights sit in a recessed front (see the recessed cubes of the block models).
     */
    static void beginRecessed(PoseStack pose, Direction facing) {
        begin(pose, facing, Constants.Model.RECESS_DEPTH);
    }

    private static void begin(PoseStack pose, Direction facing, float depth) {
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        // Turn so +Z points out of the front face.
        switch (facing) {
            case UP -> pose.mulPose(Axis.XP.rotationDegrees(-90));
            case DOWN -> pose.mulPose(Axis.XP.rotationDegrees(90));
            default -> pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        }
        pose.translate(-0.5, 0.5, 0.5 - depth / 16 + OFFSET);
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
        // From the block atlas, where animated textures show their current frame.
        TextureAtlasSprite sprite = sprite(texture);
        VertexConsumer consumer = buffers.getBuffer(RenderType.text(InventoryMenu.BLOCK_ATLAS));
        consumer.vertex(matrix, 0, 0, 0).color(255, 255, 255, a).uv(sprite.getU0(), sprite.getV0()).uv2(light)
                .endVertex();
        consumer.vertex(matrix, 0, 16, 0).color(255, 255, 255, a).uv(sprite.getU0(), sprite.getV1()).uv2(light)
                .endVertex();
        consumer.vertex(matrix, 16, 16, 0).color(255, 255, 255, a).uv(sprite.getU1(), sprite.getV1()).uv2(light)
                .endVertex();
        consumer.vertex(matrix, 16, 0, 0).color(255, 255, 255, a).uv(sprite.getU1(), sprite.getV0()).uv2(light)
                .endVertex();
    }

    /** Draws the bottom part of the texture over the bottom part of the face, the fraction in [0, 1] of it. */
    static void drawBottom(PoseStack pose, MultiBufferSource buffers, ResourceLocation texture, float fraction) {
        Matrix4f matrix = pose.last().pose();
        int light = LightTexture.FULL_BRIGHT;
        float top = 16 * (1 - Math.max(0, Math.min(1, fraction)));
        TextureAtlasSprite sprite = sprite(texture);
        float v0 = sprite.getV(top);
        VertexConsumer consumer = buffers.getBuffer(RenderType.text(InventoryMenu.BLOCK_ATLAS));
        consumer.vertex(matrix, 0, top, 0).color(255, 255, 255, 255).uv(sprite.getU0(), v0).uv2(light).endVertex();
        consumer.vertex(matrix, 0, 16, 0).color(255, 255, 255, 255).uv(sprite.getU0(), sprite.getV1()).uv2(light)
                .endVertex();
        consumer.vertex(matrix, 16, 16, 0).color(255, 255, 255, 255).uv(sprite.getU1(), sprite.getV1()).uv2(light)
                .endVertex();
        consumer.vertex(matrix, 16, top, 0).color(255, 255, 255, 255).uv(sprite.getU1(), v0).uv2(light).endVertex();
    }

    /**
     * Draws the columns from {@code left} to {@code right} (in pixels) of the texture over the same part of the face.
     */
    static void drawColumns(PoseStack pose, MultiBufferSource buffers, ResourceLocation texture, float left,
                            float right) {
        Matrix4f matrix = pose.last().pose();
        int light = LightTexture.FULL_BRIGHT;
        TextureAtlasSprite sprite = sprite(texture);
        float u0 = sprite.getU(left);
        float u1 = sprite.getU(right);
        VertexConsumer consumer = buffers.getBuffer(RenderType.text(InventoryMenu.BLOCK_ATLAS));
        consumer.vertex(matrix, left, 0, 0).color(255, 255, 255, 255).uv(u0, sprite.getV0()).uv2(light).endVertex();
        consumer.vertex(matrix, left, 16, 0).color(255, 255, 255, 255).uv(u0, sprite.getV1()).uv2(light).endVertex();
        consumer.vertex(matrix, right, 16, 0).color(255, 255, 255, 255).uv(u1, sprite.getV1()).uv2(light).endVertex();
        consumer.vertex(matrix, right, 0, 0).color(255, 255, 255, 255).uv(u1, sprite.getV0()).uv2(light).endVertex();
    }

    /** The block atlas sprite of a block texture, given by its file, like {@code ns:textures/block/name.png}. */
    private static TextureAtlasSprite sprite(ResourceLocation texture) {
        String path = texture.getPath();
        if (path.startsWith("textures/")) {
            path = path.substring("textures/".length());
        }
        if (path.endsWith(".png")) {
            path = path.substring(0, path.length() - ".png".length());
        }
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                .apply(new ResourceLocation(texture.getNamespace(), path));
    }

    /** Whether a recently accessed disk's activity light is on: it flickers for a moment after each access. */
    static boolean showActivity(long lastAccess) {
        return System.currentTimeMillis() - lastAccess < 400 && Math.random() > 0.1;
    }
}
