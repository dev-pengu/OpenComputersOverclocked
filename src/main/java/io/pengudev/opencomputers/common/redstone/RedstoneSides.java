package io.pengudev.opencomputers.common.redstone;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.Arrays;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/**
 * The redstone signals on the sides of a block entity: the inputs it reads, by global side, and the outputs it
 * emits, by local side. Inputs are read on the tick after a neighbor changed; changes are reported with local
 * sides. Outputs are only emitted while enabled.
 */
public final class RedstoneSides {

    private static final String TAG_INPUT = "oc:rs.input";
    private static final String TAG_OUTPUT = "oc:rs.output";

    private final BlockEntity owner;
    private final UnaryOperator<Direction> toGlobal;
    private final UnaryOperator<Direction> toLocal;
    private final Consumer<RedstoneChangedEventArgs> onInputChanged;

    /** By global side; -1 until first read, so the first read isn't a change. */
    private final int[] input = { -1, -1, -1, -1, -1, -1 };
    /** By local side. */
    private final int[] output = new int[6];
    private boolean outputEnabled;
    private boolean shouldUpdateInput = true;

    public RedstoneSides(BlockEntity owner, UnaryOperator<Direction> toGlobal, UnaryOperator<Direction> toLocal,
                         Consumer<RedstoneChangedEventArgs> onInputChanged) {
        this.owner = owner;
        this.toGlobal = toGlobal;
        this.toLocal = toLocal;
        this.onInputChanged = onInputChanged;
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
        owner.setChanged();
        Level level = owner.getLevel();
        if (level != null) {
            Direction global = toGlobal.apply(side);
            BlockPos pos = owner.getBlockPos();
            BlockPos neighbor = pos.relative(global);
            level.neighborChanged(neighbor, owner.getBlockState().getBlock(), pos);
            level.updateNeighborsAtExceptFromFacing(neighbor, owner.getBlockState().getBlock(), global.getOpposite());
        }
        return true;
    }

    /** The signal emitted on the global side, for the block. */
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
    }

    public void save(CompoundTag tag) {
        tag.putIntArray(TAG_INPUT, input.clone());
        tag.putIntArray(TAG_OUTPUT, output.clone());
    }
}
