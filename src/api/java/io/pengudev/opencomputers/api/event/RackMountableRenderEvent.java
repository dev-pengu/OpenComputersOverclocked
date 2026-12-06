package io.pengudev.opencomputers.api.event;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.pengudev.opencomputers.api.internal.Rack;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Fired to allow rendering a custom overlay for {@link
 * io.pengudev.opencomputers.api.component.RackMountable}s.
 * <br>
 * When this event is fired, the pose stack is set up such that the origin is
 * the top left corner of the mountable the event was fired for. It's the
 * event handler's responsibility to not render outside the area of the
 * mountable (unless that's explicitly what they're going for, of course).
 * <br>
 * These events are client-only and are fired on {@code MinecraftForge.EVENT_BUS}.
 */
public abstract class RackMountableRenderEvent extends Event {
  /** The rack that houses the mountable this event is fired for */
  public final Rack rack;

  /** The index of the mountable in the rack the event is fired for */
  public final int mountable;

  /** Some additional data made available by the mountable. May be <tt>null</tt> */
  @Nullable public final CompoundTag data;

  public RackMountableRenderEvent(Rack rack, int mountable, CompoundTag data) {
    this.rack = rack;
    this.mountable = mountable;
    this.data = data;
  }

  /**
   * Fired when the static (baked) rack model is built. <br>
   * Code here runs while the rack's {@code BakedModel} generates its quads, which may happen on a
   * chunk-building worker thread. Do not touch world state or GL here. This is primarily meant to
   * allow setting a custom override sprite for the mountable's front face.
   */
  @Cancelable
  public static class Block extends RackMountableRenderEvent {
    /** The front-facing side, eg where the mountable is visible */
    public final Direction side;

    /** Sprite to use for the front of the mountable. Must be on the block atlas. */
    @Nullable private TextureAtlasSprite frontTextureOverride;

    public Block(
        final Rack rack,
        final int mountable,
        @Nullable final CompoundTag data,
        final Direction side) {
      super(rack, mountable, data);
      this.side = side;
    }

    /** The sprite currently set to use for the front of the mountable, or <tt>null</tt>. */
    @Nullable
    public TextureAtlasSprite getFrontTextureOverride() {
      return frontTextureOverride;
    }

    /**
     * Set the sprite to use for the front of the mountable.
     *
     * @param texture the sprite to use (from the block atlas).
     */
    public void setFrontTextureOverride(@Nullable final TextureAtlasSprite texture) {
      frontTextureOverride = texture;
    }
  }

  /**
   * Fired when the dynamic rack model is rendered. <br>
   * Code here runs inside a {@code BlockEntityRenderer}. This is primarily meant to allow rendering
   * custom overlays, such as LEDs. The pose stack will have been adjusted such that rendering a one
   * by one quad starting at the origin will fill the full front face of the rack (i.e. rotation and
   * translation have already been applied). <br>
   * To make something glow (like LEDs), pass {@code LightTexture.FULL_BRIGHT} as the light value to
   * {@link #renderOverlay(ResourceLocation, float, float, int)}. <br>
   * Use {@link #renderOverlay(ResourceLocation)} to render a slice from a texture in the vertical
   * area occupied by the mountable.
   */
  public static class BlockEntity extends RackMountableRenderEvent {
    /**
     * The vertical low and high texture coordinates for the mountable's slot. <br>
     * This is purely for convenience; they're computed as <tt>(2/16)+i*(3/16)</tt>.
     */
    public final float v0, v1;

    public final PoseStack poseStack;
    public final MultiBufferSource bufferSource;
    public final int packedLight;
    public final int packedOverlay;

    public BlockEntity(
        final Rack rack,
        final int mountable,
        @Nullable final CompoundTag data,
        final float v0,
        final float v1,
        final PoseStack poseStack,
        final MultiBufferSource bufferSource,
        final int packedLight,
        final int packedOverlay) {
      super(rack, mountable, data);
      this.v0 = v0;
      this.v1 = v1;
      this.poseStack = poseStack;
      this.bufferSource = bufferSource;
      this.packedLight = packedLight;
      this.packedOverlay = packedOverlay;
    }

    /**
     * Utility method for rendering a texture as the front-side overlay.
     *
     * @param texture the texture to use to render the overlay.
     */
    public void renderOverlay(final ResourceLocation texture) {
      renderOverlay(texture, 0, 1, packedLight);
    }

    /**
     * Utility method for rendering a texture as the front-side overlay over a specified horizontal
     * area.
     *
     * @param texture the texture to use to render the overlay.
     * @param u0 the left end of the horizontal area to render at.
     * @param u1 the right end of the horizontal area to render at.
     */
    public void renderOverlay(final ResourceLocation texture, final float u0, final float u1) {
      renderOverlay(texture, u0, u1, packedLight);
    }

    /**
     * Same as {@link #renderOverlay(ResourceLocation, float, float)}, with an explicit light value.
     * Use {@code LightTexture.FULL_BRIGHT} for glowing overlays.
     */
    public void renderOverlay(
        final ResourceLocation texture, final float u0, final float u1, final int light) {
      final VertexConsumer vc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(texture));
      final PoseStack.Pose pose = poseStack.last();
      final Matrix4f m = pose.pose();
      final Matrix3f n = pose.normal();
      vertex(vc, m, n, u0, v1, light);
      vertex(vc, m, n, u1, v1, light);
      vertex(vc, m, n, u1, v0, light);
      vertex(vc, m, n, u0, v0, light);
    }

    private void vertex(
        final VertexConsumer vc,
        final Matrix4f m,
        final Matrix3f n,
        final float u,
        final float v,
        final int light) {
      vc.vertex(m, u, v, 0)
          .color(255, 255, 255, 255)
          .uv(u, v)
          .overlayCoords(packedOverlay)
          .uv2(light)
          .normal(n, 0, 0, 1)
          .endVertex();
    }
  }
}
