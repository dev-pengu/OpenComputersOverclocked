package io.pengudev.opencomputers.client.render;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.blockentity.HologramBlockEntity;
import io.pengudev.opencomputers.common.hologram.HologramVolume;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.HologramConfig;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.level.LevelEvent;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.math.Axis;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class HologramRenderer implements BlockEntityRenderer<HologramBlockEntity> {

    private static final ResourceLocation EFFECT = Constants.resource("textures/effect/hologram_effect.png");

    private static final int KEEP_MESH_FOR_FRAMES = 200;

    private record Queued(HologramBlockEntity hologram, Matrix4f pose, float alpha) {}

    private static final List<Queued> QUEUE = new ArrayList<>();
    private static final Map<HologramBlockEntity, HologramMesh> MESHES = new IdentityHashMap<>();
    private static final RandomSource RANDOM = RandomSource.create();
    private static long frame;

    public HologramRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public boolean shouldRenderOffScreen(HologramBlockEntity hologram) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return (int) Math.ceil(ConfigModules.get(HologramConfig.class).renderDistance);
    }

    @Override
    public boolean shouldRender(HologramBlockEntity hologram, Vec3 camera) {
        return Vec3.atCenterOf(hologram.getBlockPos()).distanceToSqr(camera) <= maxDistanceSq(hologram);
    }

    private static double maxDistanceSq(HologramBlockEntity hologram) {
        HologramConfig config = ConfigModules.get(HologramConfig.class);
        double distance = hologram.scale() / config.largestMaxScale() * config.renderDistance;
        return distance * distance;
    }

    private static double fadeDistanceSq(HologramBlockEntity hologram) {
        HologramConfig config = ConfigModules.get(HologramConfig.class);
        double distance = hologram.scale() / config.largestMaxScale() * config.fadeStartDistance;
        return distance * distance;
    }

    @Override
    public void render(HologramBlockEntity hologram, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        if (!hologram.hasPower() || hologram.getLevel() == null) {
            return;
        }
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        double distanceSq = Vec3.atCenterOf(hologram.getBlockPos()).distanceToSqr(camera);
        double maxSq = maxDistanceSq(hologram);
        double fadeSq = fadeDistanceSq(hologram);
        float fade = distanceSq > fadeSq && maxSq > fadeSq ?
                (float) Math.max(0, 1 - (distanceSq - fadeSq) / (maxSq - fadeSq)) : 1;
        if (fade <= 0) {
            return;
        }
        double scale = hologram.scale();
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-hologram.facing().toYRot()));
        float[] rotation = hologram.rotation();
        rotate(pose, rotation[0], rotation[1], rotation[2], rotation[3]);
        float[] speed = hologram.rotationSpeed();
        long time = hologram.getLevel().getGameTime() % (360 * 20 - 1);
        rotate(pose, speed[0] * (time + partialTick) / 20f, speed[1], speed[2], speed[3]);
        pose.scale(1.001f, 1.001f, 1.001f);
        pose.translate((hologram.translationX() * 3 - 1.5) * scale, hologram.translationY() * 2 * scale,
                (hologram.translationZ() * 3 - 1.5) * scale);
        double flicker = ConfigModules.get(HologramConfig.class).flickerFrequency;
        if (flicker > 0 && RANDOM.nextDouble() < flicker) {
            pose.scale((float) (1 + RANDOM.nextGaussian() * 0.01), (float) (1 + RANDOM.nextGaussian() * 0.001),
                    (float) (1 + RANDOM.nextGaussian() * 0.01));
            pose.translate(RANDOM.nextGaussian() * 0.01, RANDOM.nextGaussian() * 0.01, RANDOM.nextGaussian() * 0.01);
        }
        // Units are now voxels
        pose.scale((float) scale / 16, (float) scale / 16, (float) scale / 16);
        QUEUE.add(new Queued(hologram, new Matrix4f(pose.last().pose()), 0.75f * fade));
        pose.popPose();
    }

    private static void rotate(PoseStack pose, float degrees, float x, float y, float z) {
        Vector3f axis = new Vector3f(x, y, z);
        if (degrees != 0 && axis.lengthSquared() > 1.0E-8f) {
            pose.mulPose(Axis.of(axis.normalize()).rotationDegrees(degrees));
        }
    }

    // ----------------------------------------------------------------------- //

    public static void onRenderLevelStage(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }
        frame++;
        if (!QUEUE.isEmpty()) {
            draw(e.getProjectionMatrix());
            QUEUE.clear();
        }
        Iterator<Map.Entry<HologramBlockEntity, HologramMesh>> meshes = MESHES.entrySet().iterator();
        while (meshes.hasNext()) {
            Map.Entry<HologramBlockEntity, HologramMesh> entry = meshes.next();
            if (entry.getKey().isRemoved() || frame - entry.getValue().lastUsedFrame > KEEP_MESH_FOR_FRAMES) {
                entry.getValue().close();
                meshes.remove();
            }
        }
    }

    private static void draw(Matrix4f projection) {
        ShaderInstance shader = GameRenderer.getPositionColorTexShader();
        if (shader == null) {
            return;
        }
        RenderSystem.setShader(GameRenderer::getPositionColorTexShader);
        RenderSystem.setShaderTexture(0, EFFECT);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        RenderSystem.enableDepthTest();
        for (Queued queued : QUEUE) {
            HologramMesh mesh = MESHES.computeIfAbsent(queued.hologram(), hologram -> new HologramMesh());
            mesh.lastUsedFrame = frame;
            VertexBuffer buffer = mesh.update(queued.hologram());
            if (buffer == null) {
                continue;
            }
            if (isCameraInside(queued.pose())) {
                RenderSystem.disableCull();
            } else {
                RenderSystem.enableCull();
            }
            RenderSystem.setShaderColor(1, 1, 1, queued.alpha());
            buffer.bind();
            RenderSystem.colorMask(false, false, false, false);
            RenderSystem.depthMask(true);
            RenderSystem.depthFunc(GL11.GL_LEQUAL);
            buffer.drawWithShader(queued.pose(), projection, shader);
            RenderSystem.colorMask(true, true, true, true);
            RenderSystem.depthMask(false);
            RenderSystem.depthFunc(GL11.GL_EQUAL);
            buffer.drawWithShader(queued.pose(), projection, shader);
        }
        VertexBuffer.unbind();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    private static boolean isCameraInside(Matrix4f pose) {
        Vector4f camera = new Matrix4f(pose).invert().transform(new Vector4f(0, 0, 0, 1));
        return camera.x >= 0 && camera.x <= HologramVolume.WIDTH && camera.y >= 0 &&
                camera.y <= HologramVolume.HEIGHT && camera.z >= 0 && camera.z <= HologramVolume.WIDTH;
    }

    public static void onLevelUnload(LevelEvent.Unload e) {
        if (e.getLevel().isClientSide()) {
            MESHES.values().forEach(HologramMesh::close);
            MESHES.clear();
            QUEUE.clear();
        }
    }
}
