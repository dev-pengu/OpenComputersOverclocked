package io.pengudev.opencomputers.common.block;

import net.minecraft.core.Direction;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ToolRotatableTest {

    @Test
    void rotatesAQuarterTurnAroundTheFace() {
        // Clockwise seen from above: north, east, south, west.
        assertEquals(Direction.EAST, ToolRotatable.rotate(Direction.NORTH, Direction.UP));
        assertEquals(Direction.WEST, ToolRotatable.rotate(Direction.NORTH, Direction.DOWN));
        for (Direction face : Direction.values()) {
            for (Direction direction : Direction.values()) {
                Direction turned = direction;
                for (int i = 0; i < 4; i++) {
                    turned = ToolRotatable.rotate(turned, face);
                }
                assertEquals(direction, turned, "four turns around " + face);
                if (direction.getAxis() == face.getAxis()) {
                    assertEquals(direction, ToolRotatable.rotate(direction, face), "the axis stays");
                } else {
                    assertNotEquals(face.getAxis(), ToolRotatable.rotate(direction, face).getAxis());
                }
            }
        }
    }

    @Test
    void horizontalBlocksTurnFromAnyFace() {
        assertEquals(Direction.EAST, ToolRotatable.rotateHorizontal(Direction.NORTH, Direction.SOUTH));
        assertEquals(Direction.EAST, ToolRotatable.rotateHorizontal(Direction.NORTH, Direction.UP));
        assertEquals(Direction.WEST, ToolRotatable.rotateHorizontal(Direction.NORTH, Direction.DOWN));
    }
}
