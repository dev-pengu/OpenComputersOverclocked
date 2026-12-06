package io.pengudev.opencomputers.client.render;

import io.pengudev.opencomputers.common.network.packet.WirelessNetworkDebugPacket;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import java.util.List;

/**
 * Draws the wireless endpoints the server sends while {@code /oc_renderWirelessNetwork} is on: an outline around each,
 * visible through walls, red for block entities and cyan for the rest (drones, tablets, ...).
 */
public final class WirelessNetworkDebugRenderer {

    private static volatile WirelessNetworkDebugPacket snapshot = WirelessNetworkDebugPacket.CLEAR;

    private WirelessNetworkDebugRenderer() {}

    public static void update(WirelessNetworkDebugPacket packet) {
        snapshot = packet;
    }

    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut e) {
        snapshot = WirelessNetworkDebugPacket.CLEAR;
    }

    public static void onRenderLevelStage(RenderLevelStageEvent e) {
        WirelessNetworkDebugPacket current = snapshot;
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS ||
                current.blocks().isEmpty() && current.others().isEmpty()) {
            return;
        }
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(OCRenderTypes.LINES_SEE_THROUGH);
        PoseStack pose = e.getPoseStack();
        Vec3 camera = e.getCamera().getPosition();
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        draw(pose, lines, current.blocks(), 1f, 0f, 0f);
        draw(pose, lines, current.others(), 0f, 1f, 1f);
        pose.popPose();
        buffers.endBatch(OCRenderTypes.LINES_SEE_THROUGH);
    }

    private static void draw(PoseStack pose, VertexConsumer lines, List<BlockPos> positions, float r, float g,
                             float b) {
        for (BlockPos pos : positions) {
            LevelRenderer.renderLineBox(pose, lines, new AABB(pos).inflate(0.05), r, g, b, 0.75f);
        }
    }
}
