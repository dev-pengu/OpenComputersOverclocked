package io.pengudev.opencomputers.integration.gregtech;

import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;

import com.gregtechceu.gtceu.api.capability.IControllable;
import com.gregtechceu.gtceu.api.capability.forge.GTCapability;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/** Machines that can be paused, like with a soft mallet. */
public final class DriverControllable extends MachineEnvironment.Driver<IControllable> {

    public DriverControllable() {
        super(GTCapability.CAPABILITY_CONTROLLABLE);
    }

    @Override
    public ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        return new Environment(level, pos);
    }

    public static final class Environment extends MachineEnvironment<IControllable> {

        public Environment(Level level, BlockPos pos) {
            super(level, pos, GTCapability.CAPABILITY_CONTROLLABLE, "gt_machine", 2);
        }

        @Callback(doc = "function():boolean -- Whether the machine is allowed to work.")
        public Object[] isWorkingEnabled(Context context, Arguments args) {
            return new Object[] { machine().isWorkingEnabled() };
        }

        @Callback(doc = "function(enabled:boolean):boolean -- Allow or stop the machine working. Returns the previous state.")
        public Object[] setWorkingEnabled(Context context, Arguments args) {
            IControllable machine = machine();
            boolean previous = machine.isWorkingEnabled();
            machine.setWorkingEnabled(args.checkBoolean(0));
            return new Object[] { previous };
        }

        @Callback(doc = "function():boolean -- Whether the machine stops working once its current work is done.")
        public Object[] isSuspendAfterFinish(Context context, Arguments args) {
            return new Object[] { machine().isSuspendAfterFinish() };
        }

        @Callback(doc = "function(suspend:boolean) -- Make the machine stop working once its current work is done, or not.")
        public Object[] setSuspendAfterFinish(Context context, Arguments args) {
            machine().setSuspendAfterFinish(args.checkBoolean(0));
            return new Object[0];
        }
    }
}
