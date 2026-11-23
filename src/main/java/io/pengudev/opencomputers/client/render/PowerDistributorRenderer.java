package io.pengudev.opencomputers.client.render;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.blockentity.PowerDistributorBlockEntity;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

import com.mojang.blaze3d.vertex.PoseStack;

/** The distributor's lights, as bright as its networks are full. */
public class PowerDistributorRenderer implements BlockEntityRenderer<PowerDistributorBlockEntity> {

    private static final ResourceLocation TOP = Constants.resource("textures/block/power_distributor_top_on.png");
    private static final ResourceLocation SIDE = Constants.resource("textures/block/power_distributor_side_on.png");

    public PowerDistributorRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(PowerDistributorBlockEntity distributor, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light, int overlay) {
        float ratio = distributor.ratio();
        if (ratio <= 0) {
            return;
        }
        FrontOverlay.begin(pose, Direction.UP);
        FrontOverlay.draw(pose, buffers, TOP, ratio);
        FrontOverlay.end(pose);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            FrontOverlay.begin(pose, side);
            FrontOverlay.draw(pose, buffers, SIDE, ratio);
            FrontOverlay.end(pose);
        }
    }
}
