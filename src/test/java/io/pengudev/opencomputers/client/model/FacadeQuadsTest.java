package io.pengudev.opencomputers.client.model;

import io.pengudev.opencomputers.common.facade.Facades;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Clipping block model quads to facade slabs: positions, re-mapped texture coordinates, tints and trimming. */
class FacadeQuadsTest {

    private static final int STRIDE = 8;
    private static final double T = 1 / 16.0;

    /** A quad from vertices of {x, y, z, u, v}. */
    private static BakedQuad quad(Direction direction, int tint, float[]... vertices) {
        int[] data = new int[4 * STRIDE];
        for (int v = 0; v < 4; v++) {
            data[v * STRIDE] = Float.floatToRawIntBits(vertices[v][0]);
            data[v * STRIDE + 1] = Float.floatToRawIntBits(vertices[v][1]);
            data[v * STRIDE + 2] = Float.floatToRawIntBits(vertices[v][2]);
            data[v * STRIDE + 3] = -1;
            data[v * STRIDE + 4] = Float.floatToRawIntBits(vertices[v][3]);
            data[v * STRIDE + 5] = Float.floatToRawIntBits(vertices[v][4]);
        }
        return new BakedQuad(data, tint, direction, null, true);
    }

    /** A block's north face: z = 0, u along x, v down from the top, in a sprite at u 0.5..0.75, v 0..0.25. */
    private static BakedQuad north() {
        return quad(Direction.NORTH, -1,
                new float[] { 1, 1, 0, 0.5f, 0 }, new float[] { 1, 0, 0, 0.5f, 0.25f },
                new float[] { 0, 0, 0, 0.75f, 0.25f }, new float[] { 0, 1, 0, 0.75f, 0 });
    }

    private static float get(BakedQuad quad, int vertex, int index) {
        return Float.intBitsToFloat(quad.getVertices()[vertex * STRIDE + index]);
    }

    @Test
    void sideFaceBecomesAStripWithItsTextureRow() {
        // A floor facade: the north face is cut to the bottom pixel row, with the texture's bottom row.
        BakedQuad clamped = FacadeQuads.clamp(north(), Facades.box(Direction.DOWN, T));
        assertNotNull(clamped);
        for (int v = 0; v < 4; v++) {
            float y = get(clamped, v, 1);
            float texV = get(clamped, v, 5);
            assertEquals(y > 0.5 * T ? T : 0, y, 1e-6);
            assertEquals(y > 0.5 * T ? 0.25 - 0.25 * T : 0.25, texV, 1e-6);
            assertEquals(get(north(), v, 4), get(clamped, v, 4), 1e-6, "u changed");
        }
        assertEquals(true, FacadeQuads.onBoundary(clamped, Direction.NORTH));
    }

    @Test
    void oppositeFaceMovesToTheInside() {
        BakedQuad top = quad(Direction.UP, -1,
                new float[] { 0, 1, 0, 0, 0 }, new float[] { 0, 1, 1, 0, 1 },
                new float[] { 1, 1, 1, 1, 1 }, new float[] { 1, 1, 0, 1, 0 });
        BakedQuad clamped = FacadeQuads.clamp(top, Facades.box(Direction.DOWN, T));
        assertNotNull(clamped);
        for (int v = 0; v < 4; v++) {
            assertEquals(T, get(clamped, v, 1), 1e-6);
            assertEquals(get(top, v, 4), get(clamped, v, 4), 1e-6);
            assertEquals(get(top, v, 5), get(clamped, v, 5), 1e-6);
        }
        assertEquals(false, FacadeQuads.onBoundary(clamped, Direction.UP));
    }

    @Test
    void nothingLeftIsDropped() {
        BakedQuad upperHalf = quad(Direction.NORTH, -1,
                new float[] { 1, 1, 0, 0, 0 }, new float[] { 1, 0.5f, 0, 0, 1 },
                new float[] { 0, 0.5f, 0, 1, 1 }, new float[] { 0, 1, 0, 1, 0 });
        assertNull(FacadeQuads.clamp(upperHalf, Facades.box(Direction.DOWN, T)));
        BakedQuad slanted = quad(Direction.NORTH, -1,
                new float[] { 1, 1, 0, 0, 0 }, new float[] { 1, 0, 0.5f, 0, 1 },
                new float[] { 0, 0, 0.5f, 1, 1 }, new float[] { 0, 1, 0, 1, 0 });
        assertNull(FacadeQuads.clamp(slanted, Facades.box(Direction.DOWN, T)));
    }

    @Test
    void tintIsBakedIntoVertexColors() {
        BakedQuad tinted = FacadeQuads.tinted(quad(Direction.UP, 0, new float[5], new float[5], new float[5],
                new float[5]), 0x80FF40);
        assertEquals(-1, tinted.getTintIndex());
        int abgr = tinted.getVertices()[3];
        assertEquals(0x80, abgr & 0xFF);
        assertEquals(0xFF, abgr >> 8 & 0xFF);
        assertEquals(0x40, abgr >> 16 & 0xFF);
        assertEquals(0xFF, abgr >>> 24);
    }

    @Test
    void lowerPriorityAxesAreTrimmed() {
        int all = 0b111111;
        assertEquals(0, FacadeQuads.trim(Direction.UP, all));
        int ys = 1 << Direction.DOWN.get3DDataValue() | 1 << Direction.UP.get3DDataValue();
        int zs = 1 << Direction.NORTH.get3DDataValue() | 1 << Direction.SOUTH.get3DDataValue();
        assertEquals(ys, FacadeQuads.trim(Direction.NORTH, all));
        assertEquals(ys | zs, FacadeQuads.trim(Direction.EAST, all));
        assertEquals(0, FacadeQuads.trim(Direction.EAST, 1 << Direction.WEST.get3DDataValue()));
    }

    @Test
    void boxesAreOnTheirSide() {
        AABB east = Facades.box(Direction.EAST, T);
        assertEquals(1 - T, east.minX, 1e-9);
        assertEquals(1, east.maxX, 1e-9);
        assertEquals(new AABB(0, 0, 0, 1, 1, 1).maxY, east.maxY, 1e-9);
    }
}
