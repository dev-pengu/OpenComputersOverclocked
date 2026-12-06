package io.pengudev.opencomputers.integration.appeng;

import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

import appeng.parts.automation.ImportBusPart;

/** Import buses (AE2's and ExtendedAE's): their config. */
public final class DriverImportBus extends PartEnvironment.Driver {

    public DriverImportBus() {
        super(ImportBusPart.class);
    }

    @Override
    public ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        return new Environment(level, pos);
    }

    public static final class Environment extends PartEnvironment {

        public Environment(Level level, BlockPos pos) {
            super(level, pos, "me_importbus", 1);
        }

        @Callback(doc = "function(side:number[, slot:number]):table -- Get the configuration of the import bus on the specified side.")
        public Object[] getImportConfiguration(Context context, Arguments args) {
            return AEUtil.getConfig(part(args, 0, ImportBusPart.class).getConfig(), args, 1);
        }

        @Callback(doc = "function(side:number[, slot:number][, database:address, entry:number]):boolean -- Configure the import bus on the specified side to import item stacks matching the specified descriptor.")
        public Object[] setImportConfiguration(Context context, Arguments args) {
            Object[] result = AEUtil.setConfig(node(), part(args, 0, ImportBusPart.class).getConfig(), args, 1);
            context.pause(0.5);
            return result;
        }
    }
}
