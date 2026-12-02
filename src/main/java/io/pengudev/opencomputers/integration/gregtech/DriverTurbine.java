package io.pengudev.opencomputers.integration.gregtech;

import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;

import com.gregtechceu.gtceu.api.capability.ITurbineMachine;
import com.gregtechceu.gtceu.api.capability.forge.GTCapability;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/** Large turbines' controllers: their rotor and production. */
public final class DriverTurbine extends MachineEnvironment.Driver<ITurbineMachine> {

    public DriverTurbine() {
        super(GTCapability.CAPABILITY_TURBINE_MACHINE);
    }

    @Override
    public ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        return new Environment(level, pos);
    }

    public static final class Environment extends MachineEnvironment<ITurbineMachine> {

        public Environment(Level level, BlockPos pos) {
            super(level, pos, GTCapability.CAPABILITY_TURBINE_MACHINE, "gt_turbine", 3);
        }

        @Callback(doc = "function():boolean -- Whether there's a rotor in the rotor holder.")
        public Object[] hasRotor(Context context, Arguments args) {
            return new Object[] { machine().hasRotor() };
        }

        @Callback(doc = "function():number -- The rotor's current speed, 0 without a rotor.")
        public Object[] getRotorSpeed(Context context, Arguments args) {
            return new Object[] { machine().getRotorSpeed() };
        }

        @Callback(doc = "function():number -- The highest speed the rotor holder allows.")
        public Object[] getMaxRotorHolderSpeed(Context context, Arguments args) {
            return new Object[] { machine().getMaxRotorHolderSpeed() };
        }

        @Callback(doc = "function():number -- The rotor and rotor holder's efficiency, in percent, or -1 without a rotor.")
        public Object[] getTotalEfficiency(Context context, Arguments args) {
            return new Object[] { machine().getTotalEfficiency() };
        }

        @Callback(doc = "function():number -- The EU/t currently produced.")
        public Object[] getCurrentProduction(Context context, Arguments args) {
            return new Object[] { machine().getCurrentProduction() };
        }

        @Callback(doc = "function():number -- The highest EU/t the turbine can produce, at full speed.")
        public Object[] getOverclockVoltage(Context context, Arguments args) {
            return new Object[] { machine().getOverclockVoltage() };
        }

        @Callback(doc = "function():number -- The rotor's remaining durability, in percent, or -1 without a rotor.")
        public Object[] getRotorDurabilityPercent(Context context, Arguments args) {
            return new Object[] { machine().getRotorDurabilityPercent() };
        }
    }
}
