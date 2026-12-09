package io.pengudev.opencomputers.client.render;

import io.pengudev.opencomputers.util.PackedColor;
import io.pengudev.opencomputers.util.TextBufferData;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;

import java.util.BitSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.function.Consumer;

/**
 * The vertices of a text buffer, kept on the GPU and rebuilt only when the buffer changes, so screens that show the
 * same thing frame after frame cost a few draw calls instead of a rebuild each. Built with the same code as
 * {@link TextBufferRenderer#render}, and drawn with the same render types, so it looks the same.
 * <p>
 * The backgrounds are one vertex buffer, the glyphs one per glyph page, since each page is its own texture.
 * Render thread only.
 */
final class TextBufferMesh implements AutoCloseable {

    private static final Matrix4f IDENTITY = new Matrix4f();
    private static final int LIGHT = LightTexture.FULL_BRIGHT;
    private static final BufferBuilder BUILDER = new BufferBuilder(256 * 1024);

    private final Layer background = new Layer();
    private final Map<Integer, Layer> glyphs = new HashMap<>();

    private int version = -1;
    private int columns = -1;
    private int rows = -1;
    private int monochrome = -1;

    long lastUsedFrame;

    void update(TextBufferData data, int columns, int rows) {
        int monochrome = data.format() instanceof PackedColor.SingleBitFormat ?
                TextBufferRenderer.monochromeColor() : -1;
        if (data.version() == version && columns == this.columns && rows == this.rows &&
                monochrome == this.monochrome) {
            return;
        }
        version = data.version();
        this.columns = columns;
        this.rows = rows;
        this.monochrome = monochrome;

        PackedColor.ColorFormat format = TextBufferRenderer.displayFormat(data.format());
        int width = Math.min(columns, data.width());
        int height = Math.min(rows, data.height());

        background.build(RenderType.textBackground(), consumer -> TextBufferRenderer.writeBackgrounds(consumer,
                IDENTITY, data, format, width, height, LIGHT));

        BitSet pages = TextBufferRenderer.collectPages(data, width, height);
        for (Iterator<Map.Entry<Integer, Layer>> it = glyphs.entrySet().iterator(); it.hasNext();) {
            Map.Entry<Integer, Layer> entry = it.next();
            if (!pages.get(entry.getKey())) {
                entry.getValue().close();
                it.remove();
            }
        }
        for (int page = pages.nextSetBit(0); page >= 0; page = pages.nextSetBit(page + 1)) {
            int current = page;
            glyphs.computeIfAbsent(page, key -> new Layer()).build(
                    RenderType.text(GlyphAtlas.pageTexture(page)),
                    consumer -> TextBufferRenderer.writeGlyphs(consumer, IDENTITY, data, format, width, height, current,
                            LIGHT));
        }
    }

    void draw(Matrix4f modelView, Matrix4f projection) {
        background.draw(RenderType.textBackground(), modelView, projection);
        for (Map.Entry<Integer, Layer> entry : glyphs.entrySet()) {
            entry.getValue().draw(RenderType.text(GlyphAtlas.pageTexture(entry.getKey())), modelView, projection);
        }
        VertexBuffer.unbind();
    }

    @Override
    public void close() {
        background.close();
        glyphs.values().forEach(Layer::close);
        glyphs.clear();
    }

    private static final class Layer implements AutoCloseable {

        private final VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
        private boolean empty = true;

        void build(RenderType type, Consumer<VertexConsumer> writer) {
            BUILDER.begin(type.mode(), type.format());
            writer.accept(BUILDER);
            BufferBuilder.RenderedBuffer rendered = BUILDER.endOrDiscardIfEmpty();
            empty = rendered == null;
            if (rendered != null) {
                buffer.bind();
                buffer.upload(rendered);
                VertexBuffer.unbind();
            }
        }

        void draw(RenderType type, Matrix4f modelView, Matrix4f projection) {
            if (empty) {
                return;
            }
            type.setupRenderState();
            ShaderInstance shader = RenderSystem.getShader();
            if (shader != null) {
                buffer.bind();
                buffer.drawWithShader(modelView, projection, shader);
            }
            type.clearRenderState();
        }

        @Override
        public void close() {
            buffer.close();
        }
    }
}
