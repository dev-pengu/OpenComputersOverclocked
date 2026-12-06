package io.pengudev.opencomputers.client.render;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.block.ChargerBlock;
import io.pengudev.opencomputers.common.blockentity.ChargerBlockEntity;
import io.pengudev.opencomputers.common.blockentity.Rotation;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;

import com.mojang.blaze3d.vertex.PoseStack;

/**
 * The charger's lights, like the original's: the front fills up from the bottom with the charge speed, and the
 * sides light up while it has the energy to charge.
 */
public class ChargerRenderer implements BlockEntityRenderer<ChargerBlockEntity> {

    private static final ResourceLocation FRONT = Constants.resource("textures/block/charger_front_on.png");
    private static final ResourceLocation SIDE = Constants.resource("textures/block/charger_side_on.png");

    public ChargerRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(ChargerBlockEntity charger, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        double speed = charger.chargeSpeed();
        if (speed <= 0) {
            return;
        }
        BlockState state = charger.getBlockState();
        Direction facing = Rotation.facing(state);
        FrontOverlay.beginRecessed(pose, facing);
        FrontOverlay.drawBottom(pose, buffers, FRONT, (float) speed);
        FrontOverlay.end(pose);
        if (state.hasProperty(ChargerBlock.CHARGING) && state.getValue(ChargerBlock.CHARGING)) {
            for (Direction side : new Direction[] { facing.getClockWise(), facing.getOpposite(),
                    facing.getCounterClockWise() }) {
                FrontOverlay.begin(pose, side);
                FrontOverlay.draw(pose, buffers, SIDE);
                FrontOverlay.end(pose);
            }
        }
    }
}
