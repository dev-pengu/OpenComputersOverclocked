package io.pengudev.opencomputers.client.render;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.block.ScreenBlock;
import io.pengudev.opencomputers.common.block.ScreenFrame;
import io.pengudev.opencomputers.common.block.ScreenGeometry;
import io.pengudev.opencomputers.common.block.ScreenMultiBlock;
import io.pengudev.opencomputers.common.blockentity.ScreenBlockEntity;
import io.pengudev.opencomputers.common.tool.Wrenches;
import io.pengudev.opencomputers.server.component.ScreenTextBuffer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.level.LevelEvent;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Draws a screen's text on its front, inside the border of the screen's texture. Multi-block screens are drawn by
 * their origin, across all their blocks.
 * <p>
 * The text isn't drawn while rendering the block entity: that only queues it, with where it goes. It's drawn after
 * the block entities, from a {@link TextBufferMesh} per screen that's only rebuilt when the screen changes.
 */
public class ScreenRenderer implements BlockEntityRenderer<ScreenBlockEntity> {

    /** How far in front of the face the text is drawn, in blocks. */
    private static final float OFFSET = 0.002f;

    private static final ResourceLocation UP_INDICATOR = Constants.resource("textures/block/screen/up_indicator.png");

    /** How long meshes of screens that aren't drawn anymore are kept, in case they come back into view. */
    private static final int KEEP_MESH_FOR_FRAMES = 200;

    private record Queued(ScreenBlockEntity screen, Matrix4f pose, int columns, int rows) {}

    private static final List<Queued> QUEUE = new ArrayList<>();
    private static final Map<ScreenBlockEntity, TextBufferMesh> MESHES = new IdentityHashMap<>();
    private static long frame;

    public ScreenRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public boolean shouldRenderOffScreen(ScreenBlockEntity screen) {
        return true;
    }

    @Override
    public void render(ScreenBlockEntity screen, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        ScreenMultiBlock.Layout layout = screen.layout();
        if (!layout.isOrigin(screen.getBlockPos())) {
            return;
        }
        if (showUpIndicator(screen)) {
            renderUpIndicator(layout, pose, buffers);
        }
        ScreenTextBuffer buffer = screen.buffer();
        if (!buffer.isVisible()) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPoseMatrix(frameMatrix(layout.frame()));
        pose.translate(-0.5, layout.height() - 0.5, 0.5 + OFFSET);

        synchronized (buffer) {
            int columns = buffer.getViewportWidth();
            int rows = buffer.getViewportHeight();
            ScreenGeometry geometry = ScreenGeometry.of(layout.width(), layout.height(), columns, rows);
            pose.translate(geometry.left(), -geometry.top(), 0);
            pose.scale(geometry.scale(), -geometry.scale(), geometry.scale());
            QUEUE.add(new Queued(screen, new Matrix4f(pose.last().pose()), columns, rows));
        }
        pose.popPose();
    }

    private static boolean showUpIndicator(ScreenBlockEntity screen) {
        Player player = Minecraft.getInstance().player;
        if (player == null || screen.facing().getAxis() != Direction.Axis.Y) {
            return false;
        }
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack held = player.getItemInHand(hand);
            if (Wrenches.isWrench(held) ||
                    held.getItem() instanceof BlockItem item && item.getBlock() instanceof ScreenBlock) {
                return true;
            }
        }
        return false;
    }

    private static void renderUpIndicator(ScreenMultiBlock.Layout layout, PoseStack pose, MultiBufferSource buffers) {
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPoseMatrix(frameMatrix(layout.frame()));
        pose.translate(-0.5 + layout.width() / 2f - 0.5f, -0.5 + layout.height() / 2f - 0.5f, 0.5 + OFFSET * 2);
        Matrix4f matrix = pose.last().pose();
        Matrix3f normal = pose.last().normal();
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucent(UP_INDICATOR));
        float[][] corners = { { 0, 0, 0, 1 }, { 1, 0, 1, 1 }, { 1, 1, 1, 0 }, { 0, 1, 0, 0 } };
        for (float[] corner : corners) {
            consumer.vertex(matrix, corner[0], corner[1], 0).color(255, 255, 255, 255).uv(corner[2], corner[3])
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                    .normal(normal, 0, 0, 1).endVertex();
        }
        pose.popPose();
    }

    /** The rotation from the screen's frame (x right, y up, z front) to the world. */
    private static Matrix4f frameMatrix(ScreenFrame frame) {
        Direction right = frame.right();
        Direction up = frame.up();
        Direction front = frame.front();
        return new Matrix4f(
                right.getStepX(), right.getStepY(), right.getStepZ(), 0,
                up.getStepX(), up.getStepY(), up.getStepZ(), 0,
                front.getStepX(), front.getStepY(), front.getStepZ(), 0,
                0, 0, 0, 1);
    }

    // ----------------------------------------------------------------------- //

    /**
     * Draws the queued screens. After the block entities, so the depth buffer has them, and before translucent
     * blocks, so water and stained glass in front of a screen still blend over its text.
     */
    public static void onRenderLevelStage(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
            return;
        }
        frame++;
        if (!QUEUE.isEmpty()) {
            for (Queued queued : QUEUE) {
                TextBufferMesh mesh = MESHES.computeIfAbsent(queued.screen(), screen -> new TextBufferMesh());
                mesh.lastUsedFrame = frame;
                ScreenTextBuffer buffer = queued.screen().buffer();
                synchronized (buffer) {
                    mesh.update(buffer.data(), queued.columns(), queued.rows());
                }
                mesh.draw(queued.pose(), e.getProjectionMatrix());
            }
            QUEUE.clear();
        }
        Iterator<Map.Entry<ScreenBlockEntity, TextBufferMesh>> meshes = MESHES.entrySet().iterator();
        while (meshes.hasNext()) {
            Map.Entry<ScreenBlockEntity, TextBufferMesh> entry = meshes.next();
            if (entry.getKey().isRemoved() || frame - entry.getValue().lastUsedFrame > KEEP_MESH_FOR_FRAMES) {
                entry.getValue().close();
                meshes.remove();
            }
        }
    }

    public static void onLevelUnload(LevelEvent.Unload e) {
        if (e.getLevel().isClientSide()) {
            MESHES.values().forEach(TextBufferMesh::close);
            MESHES.clear();
            QUEUE.clear();
        }
    }
}
