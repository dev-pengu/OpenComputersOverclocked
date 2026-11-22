package io.pengudev.opencomputers.client.render;

import io.pengudev.opencomputers.common.block.ScreenFrame;
import io.pengudev.opencomputers.common.block.ScreenGeometry;
import io.pengudev.opencomputers.common.block.ScreenMultiBlock;
import io.pengudev.opencomputers.common.blockentity.ScreenBlockEntity;
import io.pengudev.opencomputers.server.component.ScreenTextBuffer;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;

import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Matrix4f;

/**
 * Draws a screen's text on its front, inside the border of the screen's texture. Multi-block screens are drawn by
 * their origin, across all their blocks.
 */
public class ScreenRenderer implements BlockEntityRenderer<ScreenBlockEntity> {

    /** How far in front of the face the text is drawn, in blocks. */
    private static final float OFFSET = 0.002f;

    public ScreenRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public boolean shouldRenderOffScreen(ScreenBlockEntity screen) {
        return true;
    }

    @Override
    public void render(ScreenBlockEntity screen, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        ScreenMultiBlock.Layout layout = screen.layout();
        if (!layout.isOrigin(screen.getBlockPos())) {
            return;
        }
        ScreenTextBuffer buffer = screen.buffer();
        if (!buffer.getPowerState()) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPoseMatrix(frameMatrix(layout.frame()));
        pose.translate(-0.5, layout.height() - 0.5, 0.5 + OFFSET);

        synchronized (buffer) {
            int columns = buffer.getViewportWidth();
            int rows = buffer.getViewportHeight();
            ScreenGeometry geometry = ScreenGeometry.of(layout.width(), layout.height(), columns, rows);
            pose.translate(geometry.left(), -geometry.top(), 0);
            pose.scale(geometry.scale(), -geometry.scale(), geometry.scale());
            TextBufferRenderer.render(pose, buffers, buffer.data(), columns, rows, LightTexture.FULL_BRIGHT);
        }
        pose.popPose();
    }

    /** The rotation from the screen's frame (x right, y up, z front) to the world. */
    private static Matrix4f frameMatrix(ScreenFrame frame) {
        Direction right = frame.right();
        Direction up = frame.up();
        Direction front = frame.front();
        return new Matrix4f(
                right.getStepX(), right.getStepY(), right.getStepZ(), 0,
                up.getStepX(), up.getStepY(), up.getStepZ(), 0,
                front.getStepX(), front.getStepY(), front.getStepZ(), 0,
                0, 0, 0, 1);
    }
}
