package io.pengudev.opencomputers.client.render;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.driver.item.UpgradeRenderer;
import io.pengudev.opencomputers.api.event.RobotRenderEvent;
import io.pengudev.opencomputers.api.internal.Robot;
import io.pengudev.opencomputers.common.item.ItemTooltips;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.Optional;
import java.util.Set;

/**
 * The upgrades shown on robots: the crafting, generator and inventory upgrades, as small boxes on a
 * mount point. The inventory upgrade prefers the top back, the generator the bottom back.
 */
public final class RobotUpgradeRenderer implements UpgradeRenderer {

    public static final RobotUpgradeRenderer INSTANCE = new RobotUpgradeRenderer();

    private RobotUpgradeRenderer() {}

    private static @Nullable String kind(ItemStack stack) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!id.getNamespace().equals(Constants.MOD_ID)) {
            return null;
        }
        return switch (id.getPath()) {
            case "crafting_upgrade" -> "crafting";
            case "generator_upgrade" -> "generator";
            case "inventory_upgrade" -> "inventory";
            default -> null;
        };
    }

    public static @Nullable UpgradeRenderer rendererFor(ItemStack stack) {
        if (stack.getItem() instanceof UpgradeRenderer renderer) {
            return renderer;
        }
        return kind(stack) != null ? INSTANCE : null;
    }

    @Override
    public MountPoint computePreferredMountPoint(ItemStack stack, Robot robot, Set<MountPoint> available) {
        String kind = kind(stack);
        if (kind == null) {
            return MountPoint.None;
        }
        if (kind.equals("generator") && available.contains(MountPoint.BottomBack)) {
            return MountPoint.BottomBack;
        }
        if (kind.equals("inventory") && available.contains(MountPoint.TopBack)) {
            return MountPoint.TopBack;
        }
        return MountPoint.Any;
    }

    @Override
    public void render(ItemStack stack, RobotRenderEvent.MountPoint mountPoint, Robot robot, float pt, PoseStack pose,
                       MultiBufferSource buffers, int light, int overlay) {
        String kind = kind(stack);
        if (kind == null) {
            return;
        }
        Optional<CompoundTag> dataTag = Optional.ofNullable(ItemTooltips.dataTag(stack));
        float frontOffset = kind.equals("generator") && dataTag.isPresent() &&
                dataTag.get().getInt("remainingTicks") > 0 ? 0.5f : 0;
        ResourceLocation texture = Constants.resource("textures/model/upgrade_" + kind + ".png");
        pose.pushPose();
        if (mountPoint.rotation.w() != 0) {
            pose.mulPose(Axis.of(new org.joml.Vector3f(mountPoint.rotation.x(), mountPoint.rotation.y(),
                    mountPoint.rotation.z())).rotationDegrees(mountPoint.rotation.w()));
        }
        pose.translate(mountPoint.offset.x(), mountPoint.offset.y(), mountPoint.offset.z());
        drawBox(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), frontOffset, light, overlay);
        pose.popPose();
    }

    private static void drawBox(PoseStack pose, VertexConsumer consumer, float frontOffset, int light, int overlay) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        float a = -0.1f;
        float b = 0.1f;
        // Front (+Z).
        quad(consumer, m, n, 0, 0, 1, light, overlay,
                a, a, b, frontOffset, 0.5f, b, a, b, frontOffset + 0.5f, 0.5f,
                b, b, b, frontOffset + 0.5f, 0, a, b, b, frontOffset, 0);
        // Top.
        quad(consumer, m, n, 0, 1, 0, light, overlay,
                b, b, b, 1, 0.5f, b, b, a, 1, 1, a, b, a, 0.5f, 1, a, b, b, 0.5f, 0.5f);
        // Bottom.
        quad(consumer, m, n, 0, -1, 0, light, overlay,
                a, a, b, 0.5f, 0.5f, a, a, a, 0.5f, 1, b, a, a, 1, 1, b, a, b, 1, 0.5f);
        // Right (+X).
        quad(consumer, m, n, 1, 0, 0, light, overlay,
                b, b, b, 0, 0.5f, b, a, b, 0, 1, b, a, a, 0.5f, 1, b, b, a, 0.5f, 0.5f);
        // Left (-X).
        quad(consumer, m, n, -1, 0, 0, light, overlay,
                a, a, b, 0, 1, a, b, b, 0, 0.5f, a, b, a, 0.5f, 0.5f, a, a, a, 0.5f, 1);
    }

    private static void quad(VertexConsumer consumer, Matrix4f m, Matrix3f n, float nx, float ny, float nz, int light,
                             int overlay, float... v) {
        for (int i = 0; i < 4; i++) {
            consumer.vertex(m, v[i * 5], v[i * 5 + 1], v[i * 5 + 2]).color(255, 255, 255, 255)
                    .uv(v[i * 5 + 3], v[i * 5 + 4]).overlayCoords(overlay).uv2(light).normal(n, nx, ny, nz).endVertex();
        }
    }
}
