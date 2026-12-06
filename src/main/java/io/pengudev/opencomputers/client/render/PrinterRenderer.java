package io.pengudev.opencomputers.client.render;

import io.pengudev.opencomputers.common.blockentity.PrinterBlockEntity;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

/**
 * The model a printer is set up with, slowly turning in its middle. Drawn with the print's item model, whose
 * quads are cached, so this is one small model per printer per frame.
 */
public class PrinterRenderer implements BlockEntityRenderer<PrinterBlockEntity> {

    /** Ticks per turn. */
    private static final float PERIOD = 400;

    public PrinterRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(PrinterBlockEntity printer, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        ItemStack preview = printer.preview();
        if (preview.isEmpty() || printer.getLevel() == null) {
            return;
        }
        float time = (printer.getLevel().getGameTime() % (long) PERIOD) + partialTick;
        pose.pushPose();
        pose.translate(0.5, 0.75, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(time / PERIOD * 360));
        Minecraft.getInstance().getItemRenderer().renderStatic(preview, ItemDisplayContext.FIXED, light,
                OverlayTexture.NO_OVERLAY, pose, buffers, printer.getLevel(), (int) printer.getBlockPos().asLong());
        pose.popPose();
    }
}
