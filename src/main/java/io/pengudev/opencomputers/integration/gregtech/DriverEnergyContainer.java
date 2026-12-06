package io.pengudev.opencomputers.integration.gregtech;

import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;

import com.gregtechceu.gtceu.api.capability.IEnergyContainer;
import com.gregtechceu.gtceu.api.capability.forge.GTCapability;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Anything holding EU: machines, battery buffers, transformers, etc.
 */
public final class DriverEnergyContainer extends MachineEnvironment.Driver<IEnergyContainer> {

    public DriverEnergyContainer() {
        super(GTCapability.CAPABILITY_ENERGY_CONTAINER);
    }

    @Override
    public ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        return new Environment(level, pos);
    }

    public static final class Environment extends MachineEnvironment<IEnergyContainer> {

        public Environment(Level level, BlockPos pos) {
            super(level, pos, GTCapability.CAPABILITY_ENERGY_CONTAINER, "gt_energycontainer", 1);
        }

        @Callback(doc = "function():number -- The amount of EU stored.")
        public Object[] getStoredEU(Context context, Arguments args) {
            return new Object[] { machine().getEnergyStored() };
        }

        @Callback(doc = "function():number -- The amount of EU that can be stored.")
        public Object[] getEUCapacity(Context context, Arguments args) {
            return new Object[] { machine().getEnergyCapacity() };
        }

        @Callback(doc = "function():number -- The voltage of the energy put out, in EU/t per amp.")
        public Object[] getOutputVoltage(Context context, Arguments args) {
            return new Object[] { machine().getOutputVoltage() };
        }

        @Callback(doc = "function():number -- The amperage of the energy put out.")
        public Object[] getOutputAmperage(Context context, Arguments args) {
            return new Object[] { machine().getOutputAmperage() };
        }

        @Callback(doc = "function():number -- The highest voltage accepted, in EU/t per amp.")
        public Object[] getInputVoltage(Context context, Arguments args) {
            return new Object[] { machine().getInputVoltage() };
        }

        @Callback(doc = "function():number -- The highest amperage accepted.")
        public Object[] getInputAmperage(Context context, Arguments args) {
            return new Object[] { machine().getInputAmperage() };
        }

        @Callback(doc = "function():number -- The EU taken in over the last second.")
        public Object[] getInputPerSec(Context context, Arguments args) {
            return new Object[] { machine().getInputPerSec() };
        }

        @Callback(doc = "function():number -- The EU put out over the last second.")
        public Object[] getOutputPerSec(Context context, Arguments args) {
            return new Object[] { machine().getOutputPerSec() };
        }

        @Callback(doc = "function():number -- The average EU taken in per tick, over the last second.")
        public Object[] getAverageElectricInput(Context context, Arguments args) {
            return new Object[] { machine().getInputPerSec() / 20.0 };
        }

        @Callback(doc = "function():number -- The average EU put out per tick, over the last second.")
        public Object[] getAverageElectricOutput(Context context, Arguments args) {
            return new Object[] { machine().getOutputPerSec() / 20.0 };
        }
    }
}
