package io.pengudev.opencomputers.client.render;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.blockentity.TransposerBlockEntity;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

import com.mojang.blaze3d.vertex.PoseStack;

/** Lights up all sides of a transposer after a transfer, fading out over a second. */
public class TransposerRenderer implements BlockEntityRenderer<TransposerBlockEntity> {

    private static final ResourceLocation ACTIVITY = Constants.resource("textures/block/transposer_on.png");

    public TransposerRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(TransposerBlockEntity transposer, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light, int overlay) {
        double activity = 1 - (System.currentTimeMillis() - transposer.lastOperation) / 1000.0;
        if (activity <= 0) {
            return;
        }
        for (Direction side : Direction.values()) {
            FrontOverlay.begin(pose, side);
            FrontOverlay.draw(pose, buffers, ACTIVITY, (float) activity);
            FrontOverlay.end(pose);
        }
    }
}
