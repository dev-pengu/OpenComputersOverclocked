package io.pengudev.opencomputers.integration.vanilla;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.driver.NamedBlock;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.api.prefab.DriverSidedBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

public final class DriverNoteBlock extends DriverSidedBlock {

    public DriverNoteBlock() {
        super(Blocks.NOTE_BLOCK);
    }

    @Override
    public ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        return new Environment(new Location(level, pos));
    }

    public record Location(Level level, BlockPos pos) {}

    public static final class Environment extends ManagedBlockEntityEnvironment<Location> implements NamedBlock {

        public Environment(Location location) {
            super(location, "note_block");
        }

        @Override
        public String preferredName() {
            return "note_block";
        }

        private BlockState state() throws Exception {
            BlockState state = target.level().getBlockState(target.pos());
            if (!(state.getBlock() instanceof NoteBlock)) {
                throw new Exception(ErrorMessage.NOTE_BLOCK_IS_GONE);
            }
            return state;
        }

        @Callback(doc = "function():number -- Get the currently set pitch on this note block.")
        public Object[] getPitch(Context context, Arguments args) throws Exception {
            return new Object[] { state().getValue(NoteBlock.NOTE) + 1 };
        }

        @Callback(doc = "function(value:number) -- Set the pitch for this note block. Must be in the interval [1, 25].")
        public Object[] setPitch(Context context, Arguments args) throws Exception {
            setPitch(args.checkInteger(0));
            return new Object[] { true };
        }

        @Callback(doc = "function([pitch:number]):boolean -- Triggers the note block if possible. Allows setting the pitch for to save a tick.")
        public Object[] trigger(Context context, Arguments args) throws Exception {
            if (args.count() > 0 && args.checkAny(0) != null) {
                setPitch(args.checkInteger(0));
            }
            BlockState state = state();
            Level level = target.level();
            BlockPos pos = target.pos();
            boolean canTrigger = !state.getValue(NoteBlock.INSTRUMENT).worksAboveNoteBlock() ||
                    level.getBlockState(pos.above()).isAir();
            if (canTrigger) {
                level.blockEvent(pos, state.getBlock(), 0, 0);
                level.gameEvent(null, GameEvent.NOTE_BLOCK_PLAY, pos);
            }
            return new Object[] { canTrigger };
        }

        private void setPitch(int value) throws Exception {
            if (value < 1 || value > 25) {
                throw new IllegalArgumentException(ErrorMessage.INVALID_PITCH);
            }
            target.level().setBlock(target.pos(), state().setValue(NoteBlock.NOTE, value - 1), Block.UPDATE_ALL);
        }
    }
}
