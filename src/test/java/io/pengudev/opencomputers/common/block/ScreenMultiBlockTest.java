package io.pengudev.opencomputers.common.block;

import io.pengudev.opencomputers.config.module.ComputerConfig;
import io.pengudev.opencomputers.testutil.ServerSideExtension;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerSideExtension.class)
class ScreenMultiBlockTest {

    /** A wall facing south: right is east, up is up. */
    private static final ScreenFrame WALL = ScreenFrame.of(Direction.SOUTH, Direction.NORTH);

    private static List<BlockPos> grid(ScreenFrame frame, int width, int height) {
        List<BlockPos> screens = new ArrayList<>();
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                screens.add(frame.offset(BlockPos.ZERO, x, y));
            }
        }
        screens.sort(Comparator.<BlockPos>comparingInt(BlockPos::getX).thenComparingInt(BlockPos::getY)
                .thenComparingInt(BlockPos::getZ));
        return screens;
    }

    @Test
    void framesPointRightUpAndOut() {
        assertEquals(Direction.EAST, WALL.right());
        assertEquals(Direction.UP, WALL.up());
        ScreenFrame north = ScreenFrame.of(Direction.NORTH, Direction.NORTH);
        assertEquals(Direction.WEST, north.right());
        // Facing up with the top to the north, like a map on a table.
        ScreenFrame table = ScreenFrame.of(Direction.UP, Direction.NORTH);
        assertEquals(Direction.NORTH, table.up());
        assertEquals(Direction.EAST, table.right());
        ScreenFrame ceiling = ScreenFrame.of(Direction.DOWN, Direction.NORTH);
        assertEquals(Direction.WEST, ceiling.right());
    }

    @Test
    void framesAreRightHanded() {
        for (Direction facing : Direction.values()) {
            for (Direction yaw : Direction.Plane.HORIZONTAL) {
                ScreenFrame frame = ScreenFrame.of(facing, yaw);
                // right x up = front, so text isn't mirrored.
                assertEquals(frame.front().getNormal(), frame.right().getNormal().cross(frame.up().getNormal()),
                        facing + " / " + yaw);
            }
        }
    }

    @Test
    void aRectangleBecomesOneScreen() {
        List<ScreenMultiBlock.Layout> layouts = ScreenMultiBlock.merge(grid(WALL, 3, 2), WALL);

        assertEquals(1, layouts.size());
        ScreenMultiBlock.Layout layout = layouts.get(0);
        assertEquals(BlockPos.ZERO, layout.origin(), "the origin is the bottom left");
        assertEquals(3, layout.width());
        assertEquals(2, layout.height());
        assertEquals(6, layout.blocks().size());
    }

    @Test
    void screensAreLimitedInSize() {
        ServerSideExtension.config(ComputerConfig.class).maxScreenWidth = 2;

        List<ScreenMultiBlock.Layout> layouts = ScreenMultiBlock.merge(grid(WALL, 3, 1), WALL);

        assertEquals(2, layouts.size());
        assertEquals(3, layouts.stream().mapToInt(layout -> layout.width() * layout.height()).sum());
    }

    @Test
    void anLShapeSplitsIntoRectangles() {
        List<BlockPos> screens = new ArrayList<>(grid(WALL, 2, 1));
        screens.add(WALL.offset(BlockPos.ZERO, 0, 1));

        List<ScreenMultiBlock.Layout> layouts = ScreenMultiBlock.merge(screens, WALL);

        assertEquals(2, layouts.size());
        assertTrue(layouts.stream().allMatch(layout -> layout.width() * layout.height() <= 2));
    }

    @Test
    void screensFacingUpMergeAlongTheirFrame() {
        ScreenFrame table = ScreenFrame.of(Direction.UP, Direction.EAST);

        List<ScreenMultiBlock.Layout> layouts = ScreenMultiBlock.merge(grid(table, 2, 3), table);

        assertEquals(1, layouts.size());
        assertEquals(2, layouts.get(0).width());
        assertEquals(3, layouts.get(0).height());
        assertEquals(BlockPos.ZERO, layouts.get(0).origin());
    }

    @Test
    void partsDescribeThePosition() {
        assertEquals(ScreenPart.SINGLE, ScreenPart.of(0, 1));
        assertEquals(ScreenPart.FIRST, ScreenPart.of(0, 3));
        assertEquals(ScreenPart.MIDDLE, ScreenPart.of(1, 3));
        assertEquals(ScreenPart.LAST, ScreenPart.of(2, 3));
        assertTrue(ScreenPart.LAST.hasPrevious());
        assertFalse(ScreenPart.LAST.hasNext());
    }
}
