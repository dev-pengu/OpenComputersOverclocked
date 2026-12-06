package io.pengudev.opencomputers.client.render;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.blockentity.RaidBlockEntity;
import io.pengudev.opencomputers.common.blockentity.Rotation;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

import com.mojang.blaze3d.vertex.PoseStack;

public class RaidRenderer implements BlockEntityRenderer<RaidBlockEntity> {

    private static final ResourceLocation ERROR = Constants.resource("textures/block/raid_front_error.png");
    private static final ResourceLocation ACTIVITY = Constants.resource("textures/block/raid_front_activity.png");

    private static final float FIRST_SLOT = 2;
    private static final float SLOT_WIDTH = 4;

    public RaidRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(RaidBlockEntity raid, float partialTick, PoseStack pose, MultiBufferSource buffers, int light,
                       int overlay) {
        Direction facing = Rotation.facing(raid.getBlockState());
        FrontOverlay.beginRecessed(pose, facing);
        boolean active = FrontOverlay.showActivity(raid.lastAccess);
        for (int slot = 0; slot < RaidBlockEntity.SLOTS; slot++) {
            float left = FIRST_SLOT + slot * SLOT_WIDTH;
            if (!raid.hasDrive(slot)) {
                FrontOverlay.drawColumns(pose, buffers, ERROR, left, left + SLOT_WIDTH);
            } else if (active && slot == raid.lastAccess % RaidBlockEntity.SLOTS) {
                FrontOverlay.drawColumns(pose, buffers, ACTIVITY, left, left + SLOT_WIDTH);
            }
        }
        FrontOverlay.end(pose);
    }
}
