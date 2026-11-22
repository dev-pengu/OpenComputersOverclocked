package io.pengudev.opencomputers.client.render;

import io.pengudev.opencomputers.common.blockentity.ScreenBlockEntity;
import io.pengudev.opencomputers.server.component.ScreenTextBuffer;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

/** Draws a screen's text on its front face, inside the border of the screen's texture. */
public class ScreenRenderer implements BlockEntityRenderer<ScreenBlockEntity> {

    /** The width of the screen's border on its front, in blocks. */
    private static final float BORDER = 2.25f / 16;

    /** How far in front of the face the text is drawn, in blocks. */
    private static final float OFFSET = 0.002f;

    public ScreenRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(ScreenBlockEntity screen, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        ScreenTextBuffer buffer = screen.buffer();
        if (!buffer.getPowerState()) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        // Turn so +Z points out of the front face.
        Direction facing = screen.facing();
        switch (facing) {
            case UP -> pose.mulPose(Axis.XP.rotationDegrees(-90));
            case DOWN -> pose.mulPose(Axis.XP.rotationDegrees(90));
            default -> pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        }
        pose.translate(0, 0, 0.5 + OFFSET);

        synchronized (buffer) {
            int columns = buffer.getViewportWidth();
            int rows = buffer.getViewportHeight();
            float width = columns * TextBufferRenderer.CHAR_WIDTH;
            float height = rows * TextBufferRenderer.CHAR_HEIGHT;
            // Fit the text into the face inside the border, keeping its aspect ratio, centered.
            float inner = 1 - 2 * BORDER;
            float scale = Math.min(inner / width, inner / height);
            pose.translate(-width * scale / 2, height * scale / 2, 0);
            pose.scale(scale, -scale, scale);
            TextBufferRenderer.render(pose, buffers, buffer.data(), columns, rows, LightTexture.FULL_BRIGHT);
        }
        pose.popPose();
    }
}
