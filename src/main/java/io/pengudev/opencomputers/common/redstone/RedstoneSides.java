package io.pengudev.opencomputers.common.redstone;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.Arrays;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/**
 * The redstone signals on the sides of a block entity: the inputs it reads, by global side, and the outputs it
 * emits, by local side, both plain and, with a mod providing it, {@link BundledRedstone bundled}. Inputs are read on
 * the tick after a neighbor changed; changes are reported with local sides. Outputs are only emitted while enabled.
 */
public final class RedstoneSides {

    private static final String TAG_INPUT = "oc:rs.input";
    private static final String TAG_OUTPUT = "oc:rs.output";
    private static final String TAG_BUNDLED_INPUT = "oc:rs.bundledInput";
    private static final String TAG_BUNDLED_OUTPUT = "oc:rs.bundledOutput";
    private static final int COLORS = BundledRedstone.COLORS;

    /** Block entities with redstone sides, for integrations emitting their bundled outputs. */
    public interface Holder {

        RedstoneSides redstone();
    }

    private final BlockEntity owner;
    private final UnaryOperator<Direction> toGlobal;
    private final UnaryOperator<Direction> toLocal;
    private final Consumer<RedstoneChangedEventArgs> onInputChanged;

    /** By global side; -1 until first read, so the first read isn't a change. */
    private final int[] input = { -1, -1, -1, -1, -1, -1 };
    /** By local side. */
    private final int[] output = new int[6];
    /** By global side, then color; -1 until first read, like {@link #input}. */
    private final int[][] bundledInput = new int[6][COLORS];
    /** By local side, then color. */
    private final int[][] bundledOutput = new int[6][COLORS];
    private boolean outputEnabled;
    private boolean shouldUpdateInput = true;

    public RedstoneSides(BlockEntity owner, UnaryOperator<Direction> toGlobal, UnaryOperator<Direction> toLocal,
                         Consumer<RedstoneChangedEventArgs> onInputChanged) {
        this.owner = owner;
        this.toGlobal = toGlobal;
        this.toLocal = toLocal;
        this.onInputChanged = onInputChanged;
        for (int[] colors : bundledInput) {
            Arrays.fill(colors, -1);
        }
    }

    /** For blocks that don't rotate: local sides are global ones. */
    public RedstoneSides(BlockEntity owner, Consumer<RedstoneChangedEventArgs> onInputChanged) {
        this(owner, UnaryOperator.identity(), UnaryOperator.identity(), onInputChanged);
    }

    /** Reads the inputs if neighbors changed. Server tick. */
    public void tick() {
        if (shouldUpdateInput) {
            shouldUpdateInput = false;
            for (Direction side : Direction.values()) {
                updateInput(side);
            }
        }
    }

    public static void neighborBlockEntityChanged(LevelReader level, BlockPos pos) {
        if (BundledRedstone.isAvailable() && !level.isClientSide() &&
                level.getBlockEntity(pos) instanceof Holder holder) {
            holder.redstone().checkInputChanged();
        }
    }

    /** Neighbors changed: read the inputs again on the next tick. */
    public void checkInputChanged() {
        shouldUpdateInput = true;
    }

    private void updateInput(Direction side) {
        Level level = owner.getLevel();
        if (level == null) {
            return;
        }
        int value = level.getSignal(owner.getBlockPos().relative(side), side);
        int old = input[side.get3DDataValue()];
        input[side.get3DDataValue()] = value;
        if (old >= 0 && old != value) {
            onInputChanged.accept(new RedstoneChangedEventArgs(toLocal.apply(side), old, value, -1));
        }
        if (BundledRedstone.isAvailable()) {
            updateBundledInput(level, side);
        }
    }

    private void updateBundledInput(Level level, Direction side) {
        int[] values = BundledRedstone.computeInput(level, owner.getBlockPos(), side);
        int[] colors = bundledInput[side.get3DDataValue()];
        for (int color = 0; color < COLORS; color++) {
            int value = values == null ? 0 : Math.max(0, Math.min(BundledRedstone.MAX_SIGNAL, values[color]));
            int old = colors[color];
            colors[color] = value;
            if (old >= 0 && old != value) {
                onInputChanged.accept(new RedstoneChangedEventArgs(toLocal.apply(side), old, value, color));
            }
        }
    }

    /** The input on the local side. */
    public int getInput(Direction side) {
        return Math.max(0, input[toGlobal.apply(side).get3DDataValue()]);
    }

    /** The output on the local side. */
    public int getOutput(Direction side) {
        return output[side.get3DDataValue()];
    }

    /** Sets the output on the local side; returns whether it changed. Server thread only. */
    public boolean setOutput(Direction side, int value) {
        if (output[side.get3DDataValue()] == value) {
            return false;
        }
        output[side.get3DDataValue()] = value;
        notifyOutputChanged(side);
        return true;
    }

    private void notifyOutputChanged(Direction side) {
        owner.setChanged();
        Level level = owner.getLevel();
        if (level != null) {
            Direction global = toGlobal.apply(side);
            BlockPos pos = owner.getBlockPos();
            BlockPos neighbor = pos.relative(global);
            level.neighborChanged(neighbor, owner.getBlockState().getBlock(), pos);
            level.updateNeighborsAtExceptFromFacing(neighbor, owner.getBlockState().getBlock(), global.getOpposite());
        }
    }

    public int getBundledInput(Direction side, int color) {
        return Math.max(0, bundledInput[toGlobal.apply(side).get3DDataValue()][color]);
    }

    public int getBundledOutput(Direction side, int color) {
        return bundledOutput[side.get3DDataValue()][color];
    }

    public boolean setBundledOutput(Direction side, int[] values) {
        int[] colors = bundledOutput[side.get3DDataValue()];
        boolean changed = false;
        for (int color = 0; color < COLORS && color < values.length; color++) {
            if (values[color] >= 0 && colors[color] != values[color]) {
                colors[color] = values[color];
                changed = true;
            }
        }
        if (changed) {
            notifyOutputChanged(side);
        }
        return changed;
    }

    public int emittedBundledSignal(Direction side, int color) {
        return outputEnabled ? bundledOutput[toLocal.apply(side).get3DDataValue()][color] : 0;
    }

    public int emittedSignal(Direction side) {
        return outputEnabled ? output[toLocal.apply(side).get3DDataValue()] : 0;
    }

    public boolean isOutputEnabled() {
        return outputEnabled;
    }

    /** Enables or disables the outputs; disabling resets them. */
    public void setOutputEnabled(boolean value) {
        if (value == outputEnabled) {
            return;
        }
        outputEnabled = value;
        if (!value) {
            Arrays.fill(output, 0);
            for (int[] colors : bundledOutput) {
                Arrays.fill(colors, 0);
            }
        }
        owner.setChanged();
        Level level = owner.getLevel();
        if (level != null) {
            level.updateNeighborsAt(owner.getBlockPos(), owner.getBlockState().getBlock());
        }
    }

    public void load(CompoundTag tag) {
        int[] savedInput = tag.getIntArray(TAG_INPUT);
        System.arraycopy(savedInput, 0, input, 0, Math.min(savedInput.length, input.length));
        int[] savedOutput = tag.getIntArray(TAG_OUTPUT);
        System.arraycopy(savedOutput, 0, output, 0, Math.min(savedOutput.length, output.length));
        loadBundled(tag.getIntArray(TAG_BUNDLED_INPUT), bundledInput);
        loadBundled(tag.getIntArray(TAG_BUNDLED_OUTPUT), bundledOutput);
    }

    private static void loadBundled(int[] saved, int[][] target) {
        for (int side = 0; side < target.length; side++) {
            int offset = side * COLORS;
            if (offset < saved.length) {
                System.arraycopy(saved, offset, target[side], 0, Math.min(COLORS, saved.length - offset));
            }
        }
    }

    private static int[] saveBundled(int[][] values) {
        int[] flat = new int[values.length * COLORS];
        for (int side = 0; side < values.length; side++) {
            System.arraycopy(values[side], 0, flat, side * COLORS, COLORS);
        }
        return flat;
    }

    public void save(CompoundTag tag) {
        tag.putIntArray(TAG_INPUT, input.clone());
        tag.putIntArray(TAG_OUTPUT, output.clone());
        tag.putIntArray(TAG_BUNDLED_INPUT, saveBundled(bundledInput));
        tag.putIntArray(TAG_BUNDLED_OUTPUT, saveBundled(bundledOutput));
    }
}
