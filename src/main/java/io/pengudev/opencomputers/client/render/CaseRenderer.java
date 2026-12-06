package io.pengudev.opencomputers.client.render;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.blockentity.CaseBlockEntity;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

import com.mojang.blaze3d.vertex.PoseStack;

/**
 * The status lights of a computer case: the power light while running, the disk activity light, and a blinking
 * error light after a crash.
 */
public class CaseRenderer implements BlockEntityRenderer<CaseBlockEntity> {

    private static final ResourceLocation ON = Constants.resource("textures/block/case_front_on.png");
    private static final ResourceLocation ACTIVITY = Constants.resource("textures/block/case_front_activity.png");
    private static final ResourceLocation ERROR = Constants.resource("textures/block/case_front_error.png");

    public CaseRenderer(BlockEntityRendererProvider.Context context) {}

    /** Error lights blink every half second, out of step between computers. */
    static boolean showErrorLight(Object owner) {
        return ((System.currentTimeMillis() + owner.hashCode()) / 500) % 2 == 0;
    }

    @Override
    public void render(CaseBlockEntity computer, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        boolean running = computer.isRunning();
        boolean error = !running && computer.hasErrored() && showErrorLight(computer);
        if (!running && !error) {
            return;
        }
        FrontOverlay.beginRecessed(pose, computer.facing());
        if (running) {
            FrontOverlay.draw(pose, buffers, ON);
            if (FrontOverlay.showActivity(computer.lastFileSystemAccess)) {
                FrontOverlay.draw(pose, buffers, ACTIVITY);
            }
        } else {
            FrontOverlay.draw(pose, buffers, ERROR);
        }
        FrontOverlay.end(pose);
    }
}
