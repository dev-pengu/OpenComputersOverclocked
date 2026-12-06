package io.pengudev.opencomputers.integration.forestry;

import io.pengudev.opencomputers.api.driver.NamedBlock;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.api.prefab.DriverSidedBlockEntity;
import io.pengudev.opencomputers.integration.vanilla.ManagedBlockEntityEnvironment;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

import forestry.api.genetics.capability.IIndividualHandlerItem;
import forestry.core.tiles.TileAnalyzer;

/** The analyzer: whether it works and on what. */
public final class DriverAnalyzer extends DriverSidedBlockEntity {

    @Override
    public Class<?> getBlockEntityClass() {
        return TileAnalyzer.class;
    }

    @Override
    public ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        return new Environment((TileAnalyzer) level.getBlockEntity(pos));
    }

    public static final class Environment extends ManagedBlockEntityEnvironment<TileAnalyzer> implements NamedBlock {

        public Environment(TileAnalyzer analyzer) {
            super(analyzer, "forestry_analyzer");
        }

        @Override
        public String preferredName() {
            return "forestry_analyzer";
        }

        @Callback(doc = "function():boolean -- Get whether the analyzer can work.")
        public Object[] isWorking(Context context, Arguments args) {
            return new Object[] { target.hasWork() };
        }

        @Callback(doc = "function():number -- Get the progress of the current operation, from 1 down to 0.")
        public Object[] getProgress(Context context, Arguments args) {
            return new Object[] { 1.0 - target.getProgressScaled(100) / 100.0 };
        }

        @Callback(doc = "function():table -- Get info on the specimen being analyzed.")
        public Object[] getIndividualOnDisplay(Context context, Arguments args) {
            return new Object[] { IIndividualHandlerItem.getIndividual(target.getIndividualOnDisplay()) };
        }
    }
}
