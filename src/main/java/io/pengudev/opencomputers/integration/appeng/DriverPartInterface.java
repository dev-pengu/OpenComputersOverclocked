package io.pengudev.opencomputers.integration.appeng;

import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

import appeng.helpers.InterfaceLogicHost;

/** ME interface parts (AE2's and ExtendedAE's): the config of what they keep in stock. */
public final class DriverPartInterface extends PartEnvironment.Driver {

    public DriverPartInterface() {
        super(InterfaceLogicHost.class);
    }

    @Override
    public ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        return new Environment(level, pos);
    }

    public static final class Environment extends PartEnvironment {

        public Environment(Level level, BlockPos pos) {
            super(level, pos, "me_interface", 0);
        }

        @Callback(doc = "function(side:number[, slot:number]):table -- Get the configuration of the interface on the specified side.")
        public Object[] getInterfaceConfiguration(Context context, Arguments args) {
            return AEUtil.getConfig(part(args, 0, InterfaceLogicHost.class).getConfig(), args, 1);
        }

        @Callback(doc = "function(side:number[, slot:number][, database:address, entry:number[, size:number]]):boolean -- Configure the interface on the specified side.")
        public Object[] setInterfaceConfiguration(Context context, Arguments args) {
            Object[] result = AEUtil.setConfig(node(), part(args, 0, InterfaceLogicHost.class).getConfig(), args, 1);
            context.pause(0.5);
            return result;
        }
    }
}
