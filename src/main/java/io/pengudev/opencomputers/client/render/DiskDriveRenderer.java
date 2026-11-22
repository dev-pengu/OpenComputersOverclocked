package io.pengudev.opencomputers.client.render;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.blockentity.DiskDriveBlockEntity;
import io.pengudev.opencomputers.common.blockentity.Rotation;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

/** A disk drive's floppy, sticking out of its slot, and its activity light. */
public class DiskDriveRenderer implements BlockEntityRenderer<DiskDriveBlockEntity> {

    private static final ResourceLocation ACTIVITY = Constants.resource("textures/block/disk_drive_front_activity.png");

    private final ItemRenderer itemRenderer;

    public DiskDriveRenderer(BlockEntityRendererProvider.Context context) {
        itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(DiskDriveBlockEntity drive, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        Direction facing = Rotation.facing(drive.getBlockState());
        ItemStack disk = drive.disk();
        if (!disk.isEmpty() && drive.getLevel() != null) {
            pose.pushPose();
            pose.translate(0.5, 0.5, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
            // Lying flat in the slot, a bit above the middle, poking out of the front, like in the original.
            pose.translate(0, 3.5 / 16, 9 / 16.0);
            pose.mulPose(Axis.XP.rotationDegrees(-90));
            // Lit like the block in front of the drive, since the drive itself is solid.
            int diskLight = LevelRenderer.getLightColor(drive.getLevel(), drive.getBlockPos().relative(facing));
            itemRenderer.renderStatic(disk, ItemDisplayContext.FIXED, diskLight, overlay, pose, buffers,
                    drive.getLevel(), (int) drive.getBlockPos().asLong());
            pose.popPose();
        }
        if (FrontOverlay.showActivity(drive.lastAccess)) {
            FrontOverlay.begin(pose, facing);
            FrontOverlay.draw(pose, buffers, ACTIVITY);
            FrontOverlay.end(pose);
        }
    }
}
