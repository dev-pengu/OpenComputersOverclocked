package io.pengudev.opencomputers.client.render;

import io.pengudev.opencomputers.Constants;

import net.minecraft.Util;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;

import java.util.OptionalDouble;
import java.util.function.Function;

/** Render types the mod needs that vanilla doesn't have. Extends RenderType for access to its state shards. */
public final class OCRenderTypes extends RenderType {

    private static final Function<ResourceLocation, RenderType> GLOW = Util.memoize(texture -> create(
            Constants.MOD_ID + ":glow", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, true,
            CompositeState.builder()
                    .setShaderState(RENDERTYPE_EYES_SHADER)
                    .setTextureState(new TextureStateShard(texture, false, false))
                    .setTransparencyState(LIGHTNING_TRANSPARENCY)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false)));

    /** Lines drawn on top of everything, for debug overlays that should show through walls. */
    public static final RenderType LINES_SEE_THROUGH = create(Constants.MOD_ID + ":lines_see_through",
            DefaultVertexFormat.POSITION_COLOR_NORMAL, VertexFormat.Mode.LINES, 256, false, false,
            CompositeState.builder()
                    .setShaderState(RENDERTYPE_LINES_SHADER)
                    .setLineState(new LineStateShard(OptionalDouble.empty()))
                    .setLayeringState(VIEW_OFFSET_Z_LAYERING)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setWriteMaskState(COLOR_WRITE)
                    .setCullState(NO_CULL)
                    .setDepthTestState(NO_DEPTH_TEST)
                    .createCompositeState(false));

    private OCRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode, int bufferSize,
                          boolean affectsCrumbling, boolean sortOnUpload, Runnable setup, Runnable clear) {
        super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setup, clear);
    }

    /**
     * Full bright and additive like {@link RenderType#eyes}, but weighted by the texture's alpha (the original's
     * {@code glBlendFunc(GL_SRC_ALPHA, GL_ONE)}), so transparent pixels don't glow whatever their color.
     */
    public static RenderType glow(ResourceLocation texture) {
        return GLOW.apply(texture);
    }
}
