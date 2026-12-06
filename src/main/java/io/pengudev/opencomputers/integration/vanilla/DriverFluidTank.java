package io.pengudev.opencomputers.integration.vanilla;

import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.api.prefab.DriverSidedBlockEntity;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.IntegrationConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraftforge.fluids.IFluidTank;

/** Block entities that are tanks themselves, if the tank driver is enabled in the config. */
public final class DriverFluidTank extends DriverSidedBlockEntity {

    @Override
    public Class<?> getBlockEntityClass() {
        return IFluidTank.class;
    }

    @Override
    public boolean worksWith(Level level, BlockPos pos, Direction side) {
        return ConfigModules.get(IntegrationConfig.class).enableTankDriver && super.worksWith(level, pos, side);
    }

    @Override
    public ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        return new Environment((IFluidTank) level.getBlockEntity(pos));
    }

    public static final class Environment extends ManagedBlockEntityEnvironment<IFluidTank> {

        public Environment(IFluidTank tank) {
            super(tank, "fluid_tank");
        }

        @Callback(doc = "function():table -- Get some information about this tank.")
        public Object[] getInfo(Context context, Arguments args) {
            return new Object[] { new FluidTankInfo(target.getFluid().copy(), target.getCapacity()) };
        }
    }
}
