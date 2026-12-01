package io.pengudev.opencomputers.integration.appeng;

import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.api.prefab.DriverSidedBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

import appeng.helpers.patternprovider.PatternProviderLogicHost;

/** Pattern provider blocks (AE2's and ExtendedAE's): their network, and the patterns they hold. */
public final class DriverBlockPatternProvider extends DriverSidedBlockEntity {

    @Override
    public Class<?> getBlockEntityClass() {
        return PatternProviderLogicHost.class;
    }

    @Override
    public ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        return new Environment(level, pos);
    }

    public static final class Environment extends NetworkControl {

        public Environment(Level level, BlockPos pos) {
            super(level, pos, "me_pattern_provider");
        }

        @Override
        public int priority() {
            return 5;
        }

        @Callback(doc = "function():table -- Get the patterns in the pattern provider, by slot, with their inputs and outputs.")
        public Object[] getPatterns(Context context, Arguments args) {
            if (!(level.getBlockEntity(target) instanceof PatternProviderLogicHost host)) {
                throw new IllegalStateException("no pattern provider");
            }
            return new Object[] { Patterns.of(host.getLogic().getPatternInv(), level) };
        }
    }
}
