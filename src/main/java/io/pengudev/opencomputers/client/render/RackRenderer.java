package io.pengudev.opencomputers.client.render;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.event.RackMountableRenderEvent;
import io.pengudev.opencomputers.common.blockentity.RackBlockEntity;
import io.pengudev.opencomputers.common.item.ServerItem;
import io.pengudev.opencomputers.common.registry.OCItems;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * The mountables in a rack: their fronts, 3 pixels high each, 2 pixels below the top and a pixel
 * inside the rack, and, for servers, their lights. Other mods can draw theirs on {@link
 * RackMountableRenderEvent.BlockEntity}.
 */
public class RackRenderer implements BlockEntityRenderer<RackBlockEntity> {

    private static final ResourceLocation FRONT = Constants.resource("textures/block/rack_front.png");
    private static final ResourceLocation SERVER = Constants.resource("textures/block/server_front.png");
    private static final ResourceLocation SERVER_ON = Constants.resource("textures/block/server_front_on.png");
    private static final ResourceLocation SERVER_ERROR = Constants.resource("textures/block/server_front_error.png");
    private static final ResourceLocation SERVER_ACTIVITY = Constants
            .resource("textures/block/server_front_activity.png");
    private static final ResourceLocation SERVER_NETWORK = Constants
            .resource("textures/block/server_front_network_activity.png");

    private static final ResourceLocation DISK_DRIVE = Constants.resource("textures/block/disk_drive_mountable.png");
    private static final ResourceLocation DISK_DRIVE_ACTIVITY = Constants
            .resource("textures/block/disk_drive_mountable_activity.png");
    private static final ResourceLocation TERMINAL = Constants.resource("textures/block/terminal_server_front.png");
    private static final ResourceLocation TERMINAL_ON = Constants
            .resource("textures/block/terminal_server_front_on.png");
    private static final ResourceLocation TERMINAL_PRESENCE = Constants
            .resource("textures/block/terminal_server_front_presence.png");

    private static final float V_OFFSET = 2 / 16f;
    private static final float V_SIZE = 3 / 16f;

    private final ItemRenderer itemRenderer;

    public RackRenderer(BlockEntityRendererProvider.Context context) {
        itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(
                       RackBlockEntity rack,
                       float partialTick,
                       PoseStack pose,
                       MultiBufferSource buffers,
                       int light,
                       int overlay) {
        Direction facing = rack.facing();
        int frontLight = rack.getLevel() == null ? light :
                LevelRenderer.getLightColor(rack.getLevel(), rack.getBlockPos().relative(facing));
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        pose.translate(-0.5, 0.5, 0.5 - 1 / 16f + 0.002);
        pose.scale(1, -1, 1);
        for (int slot = 0; slot < RackBlockEntity.SLOTS; slot++) {
            ItemStack stack = rack.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            float v0 = V_OFFSET + slot * V_SIZE;
            float v1 = v0 + V_SIZE;
            CompoundTag data = rack.getMountableData(slot);
            boolean server = stack.getItem() instanceof ServerItem;
            boolean diskDrive = stack.is(OCItems.DISK_DRIVE_MOUNTABLE.get());
            boolean terminal = stack.is(OCItems.TERMINAL_SERVER.get());
            ResourceLocation front = server ? SERVER : diskDrive ? DISK_DRIVE : terminal ? TERMINAL : FRONT;
            quad(pose, buffers, front, 1 / 16f, 15 / 16f, v0, v1, -0.001f, frontLight, overlay);
            RackMountableRenderEvent.BlockEntity event = new RackMountableRenderEvent.BlockEntity(
                    rack, slot, data, v0, v1, pose, buffers, frontLight, overlay);
            if (data != null) {
                if (server) {
                    renderServer(rack, slot, data, event);
                } else if (diskDrive) {
                    renderDiskDrive(rack, slot, data, event, pose, buffers, frontLight, overlay);
                } else if (terminal) {
                    renderTerminal(data, event);
                }
            }
            MinecraftForge.EVENT_BUS.post(event);
        }
        pose.popPose();
    }

    private static void renderServer(
                                     RackBlockEntity rack,
                                     int slot,
                                     CompoundTag data,
                                     RackMountableRenderEvent.BlockEntity event) {
        long now = System.currentTimeMillis();
        boolean running = data.getBoolean("isRunning");
        int light = LightTexture.FULL_BRIGHT;
        if (running) {
            event.renderOverlay(SERVER_ON, 0, 1, light);
        }
        if (data.getBoolean("hasErrored") && CaseRenderer.showErrorLight(rack.hashCode() * (slot + 1))) {
            event.renderOverlay(SERVER_ERROR, 0, 1, light);
        }
        if (FrontOverlay.showActivity(data.getLong("lastFileSystemAccess"))) {
            event.renderOverlay(SERVER_ACTIVITY, 0, 1, light);
        }
        if (running && now - data.getLong("lastNetworkActivity") < 300 && now % 200 > 100) {
            event.renderOverlay(SERVER_NETWORK, 0, 1, light);
        }
    }

    /** The floppy, sticking out of the slot, like in the disk drive block, and the activity light. */
    private void renderDiskDrive(
                                 RackBlockEntity rack,
                                 int slot,
                                 CompoundTag data,
                                 RackMountableRenderEvent.BlockEntity event,
                                 PoseStack pose,
                                 MultiBufferSource buffers,
                                 int light,
                                 int overlay) {
        ItemStack disk = data.contains("disk") ? ItemStack.of(data.getCompound("disk")) : ItemStack.EMPTY;
        if (!disk.isEmpty() && rack.getLevel() != null) {
            pose.pushPose();
            float scale = DiskDriveRenderer.DISK_SCALE;
            pose.translate(8 / 16f, (3.5f + slot * 3) / 16f, (DiskDriveRenderer.DISK_OUT - 8 * scale) / 16f);
            pose.scale(1, -1, 1);
            pose.mulPose(Axis.XP.rotationDegrees(-90));
            pose.scale(scale, scale, scale);
            itemRenderer.renderStatic(
                    disk,
                    ItemDisplayContext.FIXED,
                    light,
                    overlay,
                    pose,
                    buffers,
                    rack.getLevel(),
                    (int) rack.getBlockPos().asLong() + slot);
            pose.popPose();
        }
        if (FrontOverlay.showActivity(data.getLong("lastAccess"))) {
            event.renderOverlay(DISK_DRIVE_ACTIVITY, 0, 1, LightTexture.FULL_BRIGHT);
        }
    }

    /** The power light, and a light for each bound terminal. */
    private static void renderTerminal(CompoundTag data, RackMountableRenderEvent.BlockEntity event) {
        int light = LightTexture.FULL_BRIGHT;
        event.renderOverlay(TERMINAL_ON, 0, 1, light);
        int connected = data.getList("keys", net.minecraft.nbt.Tag.TAG_STRING).size();
        if (connected > 0) {
            float u0 = 7 / 16f;
            event.renderOverlay(TERMINAL_PRESENCE, u0, u0 + (2 * connected - 1) / 16f, light);
        }
    }

    /** A textured rectangle on the front plane, with the texture's matching part. */
    private static void quad(
                             PoseStack pose,
                             MultiBufferSource buffers,
                             ResourceLocation texture,
                             float u0,
                             float u1,
                             float v0,
                             float v1,
                             float z,
                             int light,
                             int overlay) {
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
        Matrix4f matrix = pose.last().pose();
        Matrix3f normal = pose.last().normal();
        vertex(consumer, matrix, normal, u0, v1, z, light, overlay);
        vertex(consumer, matrix, normal, u1, v1, z, light, overlay);
        vertex(consumer, matrix, normal, u1, v0, z, light, overlay);
        vertex(consumer, matrix, normal, u0, v0, z, light, overlay);
    }

    private static void vertex(
                               VertexConsumer consumer,
                               Matrix4f matrix,
                               Matrix3f normal,
                               float u,
                               float v,
                               float z,
                               int light,
                               int overlay) {
        consumer
                .vertex(matrix, u, v, z)
                .color(255, 255, 255, 255)
                .uv(u, v)
                .overlayCoords(overlay == 0 ? OverlayTexture.NO_OVERLAY : overlay)
                .uv2(light)
                .normal(normal, 0, 0, 1)
                .endVertex();
    }
}
