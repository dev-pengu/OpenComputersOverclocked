package io.pengudev.opencomputers.integration.gregtech;

import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;

import com.gregtechceu.gtceu.api.capability.IEnergyInfoProvider;
import com.gregtechceu.gtceu.api.capability.forge.GTCapability;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Energy storage that's no energy container, like the power substation, which can hold more EU than fit a long.
 * Energy containers provide this too, but are driven by {@link DriverEnergyContainer}.
 */
public final class DriverEnergyInfo extends MachineEnvironment.Driver<IEnergyInfoProvider> {

    public DriverEnergyInfo() {
        super(GTCapability.CAPABILITY_ENERGY_INFO_PROVIDER);
    }

    @Override
    public boolean worksWith(Level level, BlockPos pos, Direction side) {
        return super.worksWith(level, pos, side) &&
                MachineEnvironment.find(level, pos, GTCapability.CAPABILITY_ENERGY_CONTAINER) == null;
    }

    @Override
    public ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        return new Environment(level, pos);
    }

    public static final class Environment extends MachineEnvironment<IEnergyInfoProvider> {

        public Environment(Level level, BlockPos pos) {
            super(level, pos, GTCapability.CAPABILITY_ENERGY_INFO_PROVIDER, "gt_energyinfo", 1);
        }

        @Callback(doc = "function():number -- The amount of EU stored (approximate, for very large amounts).")
        public Object[] getEnergyStored(Context context, Arguments args) {
            return new Object[] { machine().getEnergyInfo().stored().doubleValue() };
        }

        @Callback(doc = "function():number -- The amount of EU that can be stored (approximate, for very large amounts).")
        public Object[] getEnergyCapacity(Context context, Arguments args) {
            return new Object[] { machine().getEnergyInfo().capacity().doubleValue() };
        }

        @Callback(doc = "function():number -- The EU taken in over the last second.")
        public Object[] getInputPerSec(Context context, Arguments args) {
            return new Object[] { machine().getInputPerSec() };
        }

        @Callback(doc = "function():number -- The EU put out over the last second.")
        public Object[] getOutputPerSec(Context context, Arguments args) {
            return new Object[] { machine().getOutputPerSec() };
        }
    }
}
