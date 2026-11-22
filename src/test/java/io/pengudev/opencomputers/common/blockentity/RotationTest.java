package io.pengudev.opencomputers.common.blockentity;

import net.minecraft.core.Direction;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RotationTest {

    @Test
    void theFrontIsLocalSouth() {
        for (Direction facing : Direction.values()) {
            assertEquals(facing, Rotation.toGlobal(facing, Direction.SOUTH));
            assertEquals(facing.getOpposite(), Rotation.toGlobal(facing, Direction.NORTH));
        }
    }

    @Test
    void horizontalBlocksTurnTheirSides() {
        assertEquals(Direction.WEST, Rotation.toGlobal(Direction.SOUTH, Direction.WEST));
        assertEquals(Direction.SOUTH, Rotation.toGlobal(Direction.EAST, Direction.WEST));
        assertEquals(Direction.UP, Rotation.toGlobal(Direction.EAST, Direction.UP));
    }

    @Test
    void toLocalIsTheInverse() {
        for (Direction facing : Direction.values()) {
            for (Direction local : Direction.values()) {
                assertEquals(local, Rotation.toLocal(facing, Rotation.toGlobal(facing, local)));
            }
        }
    }
}
