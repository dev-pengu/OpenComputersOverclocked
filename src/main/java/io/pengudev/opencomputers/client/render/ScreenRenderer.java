package io.pengudev.opencomputers.client.render;

import io.pengudev.opencomputers.common.block.ScreenFrame;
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

    /** The width of the screen's border on its front, in blocks. */
    private static final float BORDER = 2.25f / 16;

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
            float width = columns * TextBufferRenderer.CHAR_WIDTH;
            float height = rows * TextBufferRenderer.CHAR_HEIGHT;
            float innerWidth = layout.width() - 2 * BORDER;
            float innerHeight = layout.height() - 2 * BORDER;
            float scale = Math.min(innerWidth / width, innerHeight / height);
            pose.translate(BORDER + (innerWidth - width * scale) / 2, -(BORDER + (innerHeight - height * scale) / 2),
                    0);
            pose.scale(scale, -scale, scale);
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
