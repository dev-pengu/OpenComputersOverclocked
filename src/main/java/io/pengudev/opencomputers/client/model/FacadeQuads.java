package io.pengudev.opencomputers.client.model;

import io.pengudev.opencomputers.common.facade.Facades;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.client.model.data.ModelData;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Facade quads: a block's model quads clipped to the facade's slab, with texture coordinates re-mapped so the
 * texture isn't squashed. Built once per block, side, trim and render type, until the next resource reload.
 * <p>
 * Where two facades meet at an edge, the one on the lower priority axis (X below Z below Y) is trimmed back by the
 * other's thickness, so the slabs never overlap and can't z-fight.
 */
public final class FacadeQuads {

    static final double THICKNESS = Facades.THICKNESS - 2e-3;
    static final int NO_CULL = 6;
    private static final float EPSILON = 1e-4f;

    private record Key(BlockState facade, Direction side, int trim, @Nullable RenderType renderType) {}

    private static final Map<Key, List<BakedQuad>[]> CACHE = new ConcurrentHashMap<>();

    private FacadeQuads() {}

    /** Forgets all quads, which hold sprites of the old texture atlas. On resource reload. */
    static void clear() {
        CACHE.clear();
    }

    /** A fixed random source, so models with random variants always give the same quads for the cache. */
    static RandomSource random() {
        return RandomSource.create(42);
    }

    static BakedModel model(BlockState facade) {
        return Minecraft.getInstance().getBlockRenderer().getBlockModel(facade);
    }

    /** The sides whose facades trim the facade on the side: those on a higher priority axis. */
    static int trim(Direction side, int facadeMask) {
        int trim = 0;
        for (Direction other : Direction.values()) {
            if ((facadeMask & 1 << other.get3DDataValue()) != 0 && priority(other.getAxis()) > priority(
                    side.getAxis())) {
                trim |= 1 << other.get3DDataValue();
            }
        }
        return trim;
    }

    private static int priority(Direction.Axis axis) {
        return switch (axis) {
            case Y -> 2;
            case Z -> 1;
            case X -> 0;
        };
    }

    /** The facade's quads by cull face ({@link Direction#get3DDataValue()}, or {@link #NO_CULL}). */
    static List<BakedQuad>[] get(BlockState facade, Direction side, int trim, @Nullable RenderType renderType) {
        return CACHE.computeIfAbsent(new Key(facade, side, trim, renderType), FacadeQuads::build);
    }

    @SuppressWarnings("unchecked")
    private static List<BakedQuad>[] build(Key key) {
        AABB box = Facades.box(key.side, THICKNESS);
        for (Direction other : Direction.values()) {
            if ((key.trim & 1 << other.get3DDataValue()) != 0) {
                box = shrink(box, other, THICKNESS);
            }
        }
        List<BakedQuad>[] bySide = new List[NO_CULL + 1];
        for (int i = 0; i < bySide.length; i++) {
            bySide[i] = new ArrayList<>();
        }
        BakedModel model = model(key.facade);
        for (int index = 0; index <= NO_CULL; index++) {
            Direction cullFace = index == NO_CULL ? null : Direction.from3DDataValue(index);
            for (BakedQuad quad : model.getQuads(key.facade, cullFace, random(), ModelData.EMPTY, key.renderType)) {
                BakedQuad clamped = clamp(quad, box);
                if (clamped == null) {
                    continue;
                }
                Direction cull = cullFace != null && onBoundary(clamped, cullFace) ? cullFace : null;
                bySide[cull == null ? NO_CULL : cull.get3DDataValue()].add(clamped);
            }
        }
        for (int i = 0; i < bySide.length; i++) {
            bySide[i] = List.copyOf(bySide[i]);
        }
        return bySide;
    }

    private static AABB shrink(AABB box, Direction side, double amount) {
        return switch (side) {
            case DOWN -> box.setMinY(box.minY + amount);
            case UP -> box.setMaxY(box.maxY - amount);
            case NORTH -> box.setMinZ(box.minZ + amount);
            case SOUTH -> box.setMaxZ(box.maxZ - amount);
            case WEST -> box.setMinX(box.minX + amount);
            case EAST -> box.setMaxX(box.maxX - amount);
        };
    }

    /** Whether all of the quad's vertices are on the block's face on the side. */
    static boolean onBoundary(BakedQuad quad, Direction side) {
        int[] vertices = quad.getVertices();
        int stride = vertices.length / 4;
        int axis = side.getAxis().ordinal();
        float plane = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0;
        for (int v = 0; v < 4; v++) {
            if (Math.abs(Float.intBitsToFloat(vertices[v * stride + axis]) - plane) > EPSILON) {
                return false;
            }
        }
        return true;
    }

    /**
     * The quad clipped to the box, with texture coordinates interpolated for the new corners; null if nothing of it
     * is left or it isn't an axis aligned rectangle (which full blocks' models practically never have).
     */
    static @Nullable BakedQuad clamp(BakedQuad quad, AABB box) {
        int[] source = quad.getVertices();
        int stride = source.length / 4;
        int normal = quad.getDirection().getAxis().ordinal();
        int a = (normal + 1) % 3;
        int b = (normal + 2) % 3;
        float[][] pos = new float[4][3];
        float[][] uv = new float[4][2];
        for (int v = 0; v < 4; v++) {
            for (int i = 0; i < 3; i++) {
                pos[v][i] = Float.intBitsToFloat(source[v * stride + i]);
            }
            uv[v][0] = Float.intBitsToFloat(source[v * stride + 4]);
            uv[v][1] = Float.intBitsToFloat(source[v * stride + 5]);
        }
        float minA = Float.MAX_VALUE, maxA = -Float.MAX_VALUE, minB = Float.MAX_VALUE, maxB = -Float.MAX_VALUE;
        for (int v = 0; v < 4; v++) {
            if (Math.abs(pos[v][normal] - pos[0][normal]) > EPSILON) {
                return null;
            }
            minA = Math.min(minA, pos[v][a]);
            maxA = Math.max(maxA, pos[v][a]);
            minB = Math.min(minB, pos[v][b]);
            maxB = Math.max(maxB, pos[v][b]);
        }
        if (maxA - minA < EPSILON || maxB - minB < EPSILON) {
            return null;
        }
        // Texture coordinates at the rectangle's corners, by (a, b) at min (0) or max (1).
        float[][][] corners = new float[2][2][];
        for (int v = 0; v < 4; v++) {
            int ca = corner(pos[v][a], minA, maxA);
            int cb = corner(pos[v][b], minB, maxB);
            if (ca < 0 || cb < 0 || corners[ca][cb] != null) {
                return null;
            }
            corners[ca][cb] = uv[v];
        }
        float boxMinA = (float) min(box, a), boxMaxA = (float) max(box, a);
        float boxMinB = (float) min(box, b), boxMaxB = (float) max(box, b);
        if (Math.min(maxA, boxMaxA) - Math.max(minA, boxMinA) < EPSILON ||
                Math.min(maxB, boxMaxB) - Math.max(minB, boxMinB) < EPSILON) {
            return null;
        }
        int[] vertices = source.clone();
        for (int v = 0; v < 4; v++) {
            float[] p = pos[v];
            for (int i = 0; i < 3; i++) {
                p[i] = Math.max((float) min(box, i), Math.min((float) max(box, i), p[i]));
                vertices[v * stride + i] = Float.floatToRawIntBits(p[i]);
            }
            float s = (p[a] - minA) / (maxA - minA);
            float t = (p[b] - minB) / (maxB - minB);
            for (int c = 0; c < 2; c++) {
                float value = (1 - s) * (1 - t) * corners[0][0][c] + s * (1 - t) * corners[1][0][c] +
                        (1 - s) * t * corners[0][1][c] + s * t * corners[1][1][c];
                vertices[v * stride + 4 + c] = Float.floatToRawIntBits(value);
            }
        }
        return new BakedQuad(vertices, quad.getTintIndex(), quad.getDirection(), quad.getSprite(), quad.isShade(),
                quad.hasAmbientOcclusion());
    }

    private static int corner(float value, float min, float max) {
        if (Math.abs(value - min) <= EPSILON) {
            return 0;
        }
        return Math.abs(value - max) <= EPSILON ? 1 : -1;
    }

    private static double min(AABB box, int axis) {
        return axis == 0 ? box.minX : axis == 1 ? box.minY : box.minZ;
    }

    private static double max(AABB box, int axis) {
        return axis == 0 ? box.maxX : axis == 1 ? box.maxY : box.maxZ;
    }

    /** The quad with the tint color baked into its vertex colors, so it needs no color handler. */
    static BakedQuad tinted(BakedQuad quad, int rgb) {
        if (rgb == -1) {
            return quad;
        }
        int[] vertices = quad.getVertices().clone();
        int stride = vertices.length / 4;
        for (int v = 0; v < 4; v++) {
            int abgr = vertices[v * stride + 3];
            int r = (abgr & 0xFF) * (rgb >> 16 & 0xFF) / 255;
            int g = (abgr >> 8 & 0xFF) * (rgb >> 8 & 0xFF) / 255;
            int b = (abgr >> 16 & 0xFF) * (rgb & 0xFF) / 255;
            vertices[v * stride + 3] = abgr & 0xFF000000 | b << 16 | g << 8 | r;
        }
        return new BakedQuad(vertices, -1, quad.getDirection(), quad.getSprite(), quad.isShade(),
                quad.hasAmbientOcclusion());
    }
}
