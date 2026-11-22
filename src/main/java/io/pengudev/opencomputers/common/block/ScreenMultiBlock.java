package io.pengudev.opencomputers.common.block;

import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ComputerConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

/**
 * Multi-block screens: neighboring screens of the same tier and orientation merge into rectangles.
 * The layout is stored in the block states ({@link ScreenBlock#HORIZONTAL}, {@link ScreenBlock#VERTICAL}),
 * so it's saved with the world and known on clients. The server rebuilds it when screens are placed or removed.
 */
public final class ScreenMultiBlock {

    /** The most screens to consider at once, to bound the work for huge walls of screens. */
    private static final int MAX_SCREENS = 4096;

    private ScreenMultiBlock() {}

    /**
     * A multi-block screen: the origin is its bottom left block (the one with the text buffer that's used).
     */
    public record Layout(BlockPos origin, int width, int height, ScreenFrame frame) {

        public boolean isOrigin(BlockPos pos) {
            return origin.equals(pos);
        }

        public List<BlockPos> blocks() {
            List<BlockPos> blocks = new ArrayList<>(width * height);
            for (int x = 0; x < width; x++) {
                for (int y = 0; y < height; y++) {
                    blocks.add(frame.offset(origin, x, y));
                }
            }
            return blocks;
        }
    }

    private static boolean compatible(BlockState a, BlockState b) {
        return a.getBlock() == b.getBlock() && a.getValue(ScreenBlock.FACING) == b.getValue(ScreenBlock.FACING) &&
                a.getValue(ScreenBlock.YAW) == b.getValue(ScreenBlock.YAW);
    }

    /** The screen the block at the position is part of, from the block states, or null if it's no screen. */
    public static @Nullable Layout layout(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof ScreenBlock)) {
            return null;
        }
        ScreenFrame frame = ScreenFrame.of(state);
        int maxSteps = Math.max(maxWidth(), maxHeight());
        BlockPos origin = pos;
        for (int i = 0; i < maxSteps &&
                level.getBlockState(origin).getValue(ScreenBlock.HORIZONTAL).hasPrevious(); i++) {
            BlockPos next = frame.offset(origin, -1, 0);
            if (!compatible(state, level.getBlockState(next))) break;
            origin = next;
        }
        for (int i = 0; i < maxSteps && level.getBlockState(origin).getValue(ScreenBlock.VERTICAL).hasPrevious(); i++) {
            BlockPos next = frame.offset(origin, 0, -1);
            if (!compatible(state, level.getBlockState(next))) break;
            origin = next;
        }
        int width = 1;
        while (width < maxSteps && level.getBlockState(frame.offset(origin, width - 1, 0))
                .getValue(ScreenBlock.HORIZONTAL).hasNext() &&
                compatible(state, level.getBlockState(frame.offset(origin, width, 0)))) {
            width++;
        }
        int height = 1;
        while (height < maxSteps && level.getBlockState(frame.offset(origin, 0, height - 1))
                .getValue(ScreenBlock.VERTICAL).hasNext() &&
                compatible(state, level.getBlockState(frame.offset(origin, 0, height)))) {
            height++;
        }
        return new Layout(origin, width, height, frame);
    }

    private static int maxWidth() {
        return ConfigModules.get(ComputerConfig.class).maxScreenWidth;
    }

    private static int maxHeight() {
        return ConfigModules.get(ComputerConfig.class).maxScreenHeight;
    }

    // ----------------------------------------------------------------------- //

    /** A group of screens being merged: a rectangle from its origin, in screen coordinates. */
    private static final class Group {

        BlockPos origin;
        int x;
        int y;
        int width = 1;
        int height = 1;
        final Set<BlockPos> blocks = new HashSet<>();
    }

    /**
     * Rebuilds the screens connected to the screen at the position, after one was placed or removed. Returns the
     * layouts, so hosts can update which screen is the origin.
     */
    public static List<Layout> rebuild(Level level, BlockPos start) {
        BlockState startState = level.getBlockState(start);
        if (!(startState.getBlock() instanceof ScreenBlock)) {
            return List.of();
        }
        ScreenFrame frame = ScreenFrame.of(startState);

        // All screens connected to this one in its plane, in a deterministic order.
        List<BlockPos> connected = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        Queue<BlockPos> queue = new ArrayDeque<>();
        queue.add(start);
        seen.add(start);
        while (!queue.isEmpty() && connected.size() < MAX_SCREENS) {
            BlockPos pos = queue.remove();
            connected.add(pos);
            for (BlockPos next : new BlockPos[] { frame.offset(pos, -1, 0), frame.offset(pos, 1, 0),
                    frame.offset(pos, 0, -1), frame.offset(pos, 0, 1) }) {
                if (level.isLoaded(next) && !seen.contains(next) &&
                        compatible(startState, level.getBlockState(next))) {
                    seen.add(next);
                    queue.add(next);
                }
            }
        }
        connected.sort(Comparator.<BlockPos>comparingInt(BlockPos::getX).thenComparingInt(BlockPos::getY)
                .thenComparingInt(BlockPos::getZ));

        List<Layout> layouts = merge(connected, frame);

        // Store the layout in the block states.
        for (Layout layout : layouts) {
            for (BlockPos pos : layout.blocks()) {
                BlockState state = level.getBlockState(pos);
                BlockState updated = state
                        .setValue(ScreenBlock.HORIZONTAL,
                                ScreenPart.of(frame.x(pos) - frame.x(layout.origin()), layout.width()))
                        .setValue(ScreenBlock.VERTICAL,
                                ScreenPart.of(frame.y(pos) - frame.y(layout.origin()), layout.height()));
                if (updated != state) {
                    level.setBlock(pos, updated, Block.UPDATE_CLIENTS);
                }
            }
        }
        return layouts;
    }

    /**
     * Merges the screens at the positions, all in the frame's plane, into rectangles: greedily, in the order of the
     * positions, like the original.
     */
    static List<Layout> merge(List<BlockPos> screens, ScreenFrame frame) {
        Map<BlockPos, Group> groups = new HashMap<>();
        for (BlockPos pos : screens) {
            Group group = new Group();
            group.origin = pos;
            group.x = frame.x(pos);
            group.y = frame.y(pos);
            group.blocks.add(pos);
            groups.put(pos, group);
        }
        Set<Group> done = new HashSet<>();
        for (BlockPos pos : screens) {
            Group group = groups.get(pos);
            if (done.contains(group)) {
                continue;
            }
            Group merged;
            while ((merged = tryMerge(group, groups, frame)) != null) {
                group = merged;
            }
            done.add(group);
        }
        List<Layout> layouts = new ArrayList<>();
        for (Group group : new HashSet<>(groups.values())) {
            layouts.add(new Layout(group.origin, group.width, group.height, frame));
        }
        return layouts;
    }

    /**
     * Merges the group with a neighboring one, if they form a rectangle within the size limits. Returns the merged
     * group, or null if it couldn't merge.
     */
    private static @Nullable Group tryMerge(Group group, Map<BlockPos, Group> groups, ScreenFrame frame) {
        int[][] directions = { { 0, group.height }, { 0, -1 }, { group.width, 0 }, { -1, 0 } };
        for (int[] direction : directions) {
            Group other = groups.get(frame.offset(group.origin, direction[0], direction[1]));
            if (other == null || other == group) {
                continue;
            }
            boolean alongX = other.y == group.y && other.height == group.height &&
                    other.width + group.width <= maxWidth();
            boolean alongY = other.x == group.x && other.width == group.width &&
                    other.height + group.height <= maxHeight();
            if (!alongX && !alongY) {
                continue;
            }
            Group merged = new Group();
            Group first = alongX ? (other.x < group.x ? other : group) : (other.y < group.y ? other : group);
            merged.origin = first.origin;
            merged.x = first.x;
            merged.y = first.y;
            merged.width = alongX ? group.width + other.width : group.width;
            merged.height = alongX ? group.height : group.height + other.height;
            merged.blocks.addAll(group.blocks);
            merged.blocks.addAll(other.blocks);
            for (BlockPos pos : merged.blocks) {
                groups.put(pos, merged);
            }
            return merged;
        }
        return null;
    }
}
