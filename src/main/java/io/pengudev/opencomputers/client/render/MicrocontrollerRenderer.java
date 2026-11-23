package io.pengudev.opencomputers.client.render;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.blockentity.MicrocontrollerBlockEntity;
import io.pengudev.opencomputers.common.blockentity.Rotation;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

import com.mojang.blaze3d.vertex.PoseStack;

/** The microcontroller's front lights: always its light, and its power or blinking error light. */
public class MicrocontrollerRenderer implements BlockEntityRenderer<MicrocontrollerBlockEntity> {

    private static final ResourceLocation LIGHT = Constants.resource("textures/block/microcontroller_front_light.png");
    private static final ResourceLocation ON = Constants.resource("textures/block/microcontroller_front_on.png");
    private static final ResourceLocation ERROR = Constants.resource("textures/block/microcontroller_front_error.png");

    public MicrocontrollerRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(MicrocontrollerBlockEntity mcu, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        FrontOverlay.begin(pose, Rotation.facing(mcu.getBlockState()));
        FrontOverlay.draw(pose, buffers, LIGHT);
        if (mcu.isRunning()) {
            FrontOverlay.draw(pose, buffers, ON);
        } else if (mcu.hasErrored() && CaseRenderer.showErrorLight(mcu)) {
            FrontOverlay.draw(pose, buffers, ERROR);
        }
        FrontOverlay.end(pose);
    }
}
