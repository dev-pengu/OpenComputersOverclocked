package io.pengudev.opencomputers.client.render;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.blockentity.RelayBlockEntity;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

import com.mojang.blaze3d.vertex.PoseStack;

/** Lights up the relay's sides when it relays packets, fading out over a second. */
public class RelayRenderer implements BlockEntityRenderer<RelayBlockEntity> {

    private static final ResourceLocation ACTIVITY = Constants.resource("textures/block/relay_side_on.png");

    public RelayRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(RelayBlockEntity relay, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        double activity = 1 - (System.currentTimeMillis() - relay.lastMessage) / 1000.0;
        if (activity <= 0) {
            return;
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            FrontOverlay.begin(pose, side);
            FrontOverlay.draw(pose, buffers, ACTIVITY, (float) activity);
            FrontOverlay.end(pose);
        }
    }
}
