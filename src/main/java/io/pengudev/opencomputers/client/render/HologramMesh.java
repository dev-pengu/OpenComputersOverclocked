package io.pengudev.opencomputers.client.render;

import io.pengudev.opencomputers.common.blockentity.HologramBlockEntity;
import io.pengudev.opencomputers.common.hologram.HologramVolume;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import org.jetbrains.annotations.Nullable;

final class HologramMesh implements AutoCloseable {

    private static final int W = HologramVolume.WIDTH;

    private static final BufferBuilder BUILDER = new BufferBuilder(64 * 1024);

    private final VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
    private int version = -1;
    private boolean empty = true;
    long lastUsedFrame;

    @Nullable
    VertexBuffer update(HologramBlockEntity hologram) {
        if (hologram.version() != version) {
            synchronized (hologram) {
                version = hologram.version();
                build(hologram);
            }
        }
        return empty ? null : buffer;
    }

    private void build(HologramBlockEntity hologram) {
        HologramVolume volume = hologram.volume();
        BUILDER.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX);
        for (int z = 0; z < W; z++) {
            for (int x = 0; x < W; x++) {
                int column = HologramVolume.column(x, z);
                int solid = volume.solid(column);
                if (solid == 0) {
                    continue;
                }
                int low = volume.low(column);
                int high = volume.high(column);
                int north = z > 0 ? volume.solid(column - W) : 0;
                int south = z < W - 1 ? volume.solid(column + W) : 0;
                int west = x > 0 ? volume.solid(column - 1) : 0;
                int east = x < W - 1 ? volume.solid(column + 1) : 0;
                for (int value = 1; value <= 3; value++) {
                    int voxels = switch (value) {
                        case 1 -> low & ~high;
                        case 2 -> high & ~low;
                        default -> low & high;
                    };
                    if (voxels == 0) {
                        continue;
                    }
                    int color = hologram.color(value);
                    int r = (color >> 16) & 0xFF;
                    int g = (color >> 8) & 0xFF;
                    int b = color & 0xFF;
                    // Above and below: a face per voxel without a neighbor there.
                    for (int faces = voxels & ~(solid >>> 1); faces != 0; faces &= faces - 1) {
                        int y = Integer.numberOfTrailingZeros(faces) + 1;
                        quad(x, y, z, x, y, z + 1, x + 1, y, z + 1, x + 1, y, z, r, g, b, 1);
                    }
                    for (int faces = voxels & ~(solid << 1); faces != 0; faces &= faces - 1) {
                        int y = Integer.numberOfTrailingZeros(faces);
                        quad(x, y, z, x + 1, y, z, x + 1, y, z + 1, x, y, z + 1, r, g, b, 1);
                    }
                    // The sides: a quad per run of voxels without neighbors there.
                    sides(voxels & ~south, x, z, 0, r, g, b);
                    sides(voxels & ~north, x, z, 1, r, g, b);
                    sides(voxels & ~east, x, z, 2, r, g, b);
                    sides(voxels & ~west, x, z, 3, r, g, b);
                }
            }
        }
        BufferBuilder.RenderedBuffer rendered = BUILDER.endOrDiscardIfEmpty();
        empty = rendered == null;
        if (rendered != null) {
            buffer.bind();
            buffer.upload(rendered);
            VertexBuffer.unbind();
        }
    }

    private static void sides(int faces, int x, int z, int side, int r, int g, int b) {
        while (faces != 0) {
            int from = Integer.numberOfTrailingZeros(faces);
            int length = Integer.numberOfTrailingZeros(~(faces >>> from));
            int until = from + length;
            faces &= length == 32 ? 0 : ~(((1 << length) - 1) << from);
            switch (side) {
                case 0 -> quad(x, from, z + 1, x + 1, from, z + 1, x + 1, until, z + 1, x, until, z + 1, r, g, b,
                        length);
                case 1 -> quad(x + 1, from, z, x, from, z, x, until, z, x + 1, until, z, r, g, b, length);
                case 2 -> quad(x + 1, from, z + 1, x + 1, from, z, x + 1, until, z, x + 1, until, z + 1, r, g, b,
                        length);
                default -> quad(x, from, z, x, from, z + 1, x, until, z + 1, x, until, z, r, g, b, length);
            }
        }
    }

    private static void quad(float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2,
                             float z2, float x3, float y3, float z3, int r, int g, int b, float repeat) {
        BUILDER.vertex(x0, y0, z0).color(r, g, b, 255).uv(0, repeat).endVertex();
        BUILDER.vertex(x1, y1, z1).color(r, g, b, 255).uv(1, repeat).endVertex();
        BUILDER.vertex(x2, y2, z2).color(r, g, b, 255).uv(1, 0).endVertex();
        BUILDER.vertex(x3, y3, z3).color(r, g, b, 255).uv(0, 0).endVertex();
    }

    @Override
    public void close() {
        buffer.close();
    }
}
