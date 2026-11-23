package io.pengudev.opencomputers.integration.vanilla;

import io.pengudev.opencomputers.api.driver.NamedBlock;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.api.prefab.DriverSidedBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.RecordItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;

public final class DriverJukebox extends DriverSidedBlockEntity {

    @Override
    public Class<?> getBlockEntityClass() {
        return JukeboxBlockEntity.class;
    }

    @Override
    public ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        return new Environment((JukeboxBlockEntity) level.getBlockEntity(pos));
    }

    public static final class Environment extends ManagedBlockEntityEnvironment<JukeboxBlockEntity>
                                          implements NamedBlock {

        public Environment(JukeboxBlockEntity jukebox) {
            super(jukebox, "jukebox");
        }

        @Override
        public String preferredName() {
            return "jukebox";
        }

        private ItemStack record() {
            ItemStack record = target.getItem(0);
            return record.getItem() instanceof RecordItem ? record : ItemStack.EMPTY;
        }

        @Callback(doc = "function():string -- Get the title of the record currently in the jukebox.")
        public Object[] getRecord(Context context, Arguments args) {
            ItemStack record = record();
            return record.isEmpty() ? null :
                    new Object[] { ((RecordItem) record.getItem()).getDisplayName().getString() };
        }

        @Callback(doc = "function() -- Start playing the record currently in the jukebox.")
        public Object[] play(Context context, Arguments args) {
            ItemStack record = record();
            Level level = target.getLevel();
            if (record.isEmpty() || level == null) {
                return null;
            }
            level.levelEvent(null, LevelEvent.SOUND_PLAY_JUKEBOX_SONG, target.getBlockPos(),
                    Item.getId(record.getItem()));
            return new Object[] { true };
        }

        @Callback(doc = "function() -- Stop playing the record currently in the jukebox.")
        public Object[] stop(Context context, Arguments args) {
            Level level = target.getLevel();
            if (level != null) {
                level.levelEvent(LevelEvent.SOUND_STOP_JUKEBOX_SONG, target.getBlockPos(), 0);
            }
            return null;
        }
    }
}
