package io.pengudev.opencomputers.integration.appeng;

import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

import appeng.helpers.patternprovider.PatternProviderLogicHost;

/** Pattern provider parts (AE2's and ExtendedAE's): the patterns they hold. */
public final class DriverPartPatternProvider extends PartEnvironment.Driver {

    public DriverPartPatternProvider() {
        super(PatternProviderLogicHost.class);
    }

    @Override
    public ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        return new Environment(level, pos);
    }

    public static final class Environment extends PartEnvironment {

        public Environment(Level level, BlockPos pos) {
            super(level, pos, "me_pattern_provider", 0);
        }

        @Callback(doc = "function(side:number):table -- Get the patterns in the pattern provider on the specified side, by slot, with their inputs and outputs.")
        public Object[] getPatterns(Context context, Arguments args) {
            PatternProviderLogicHost host = part(args, 0, PatternProviderLogicHost.class);
            return new Object[] { Patterns.of(host.getLogic().getPatternInv(), level) };
        }
    }
}
