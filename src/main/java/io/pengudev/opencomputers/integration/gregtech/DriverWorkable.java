package io.pengudev.opencomputers.integration.gregtech;

import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;

import com.gregtechceu.gtceu.api.capability.IWorkable;
import com.gregtechceu.gtceu.api.capability.forge.GTCapability;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/** Machines that run recipes (or other work): their progress. */
public final class DriverWorkable extends MachineEnvironment.Driver<IWorkable> {

    public DriverWorkable() {
        super(GTCapability.CAPABILITY_WORKABLE);
    }

    @Override
    public ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        return new Environment(level, pos);
    }

    public static final class Environment extends MachineEnvironment<IWorkable> {

        public Environment(Level level, BlockPos pos) {
            super(level, pos, GTCapability.CAPABILITY_WORKABLE, "gt_machine", 2);
        }

        @Callback(doc = "function():number -- The progress of the current work, in ticks.")
        public Object[] getProgress(Context context, Arguments args) {
            return new Object[] { machine().getProgress() };
        }

        @Callback(doc = "function():number -- The ticks the current work takes in all.")
        public Object[] getMaxProgress(Context context, Arguments args) {
            return new Object[] { machine().getMaxProgress() };
        }

        @Callback(doc = "function():boolean -- Whether the machine is working.")
        public Object[] isActive(Context context, Arguments args) {
            return new Object[] { machine().isActive() };
        }
    }
}
