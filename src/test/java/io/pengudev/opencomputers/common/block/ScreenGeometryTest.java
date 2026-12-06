package io.pengudev.opencomputers.common.block;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ScreenGeometryTest {

    @Test
    void textFitsInsideTheBorderKeepingItsAspectRatio() {
        // 80x25 characters are 640x400 pixels: wider than tall, so the width fills the face.
        ScreenGeometry geometry = ScreenGeometry.of(1, 1, 80, 25);
        float inner = 1 - 2 * ScreenGeometry.BORDER;

        assertEquals(inner / 640, geometry.scale(), 1e-6);
        assertEquals(ScreenGeometry.BORDER, geometry.left(), 1e-6);
        assertEquals(ScreenGeometry.BORDER + (inner - 400 * geometry.scale()) / 2, geometry.top(), 1e-6);
    }

    @Test
    void touchesMapToTheCharacterDrawnThere() {
        ScreenGeometry geometry = ScreenGeometry.of(2, 1, 80, 25);
        // The middle of the character at column 10, row 3.
        double fromLeft = geometry.left() + (10.5 * ScreenGeometry.CHAR_WIDTH) * geometry.scale();
        double fromTop = geometry.top() + (3.5 * ScreenGeometry.CHAR_HEIGHT) * geometry.scale();

        double[] position = geometry.toBuffer(fromLeft, fromTop);

        assertNotNull(position);
        assertEquals(10, (int) position[0]);
        assertEquals(3, (int) position[1]);
    }

    @Test
    void touchesOutsideTheTextAreIgnored() {
        ScreenGeometry geometry = ScreenGeometry.of(1, 1, 80, 25);

        assertNull(geometry.toBuffer(0.01, 0.5), "on the border");
        assertNull(geometry.toBuffer(0.5, 0.01), "above the text");
        assertNotNull(geometry.toBuffer(0.5, 0.5));
    }
}
