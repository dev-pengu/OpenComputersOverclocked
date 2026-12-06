package io.pengudev.opencomputers.integration.vanilla;

import io.pengudev.opencomputers.api.driver.SidedBlock;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.IntegrationConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.capability.IFluidHandler;

import org.jetbrains.annotations.Nullable;

/** Fluid tanks, of any block with a fluid handler, if enabled in the config. */
public final class DriverFluidHandler implements SidedBlock {

    static @Nullable IFluidHandler handler(@Nullable BlockEntity blockEntity, @Nullable Direction side) {
        return blockEntity == null ? null :
                blockEntity.getCapability(ForgeCapabilities.FLUID_HANDLER, side).resolve().orElse(null);
    }

    @Override
    public boolean worksWith(Level level, BlockPos pos, Direction side) {
        return ConfigModules.get(IntegrationConfig.class).enableTankDriver &&
                handler(level.getBlockEntity(pos), side) != null;
    }

    @Override
    public ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        return new Environment(level.getBlockEntity(pos));
    }

    public static final class Environment extends ManagedBlockEntityEnvironment<BlockEntity> {

        public Environment(BlockEntity blockEntity) {
            super(blockEntity, "fluid_handler");
        }

        @Callback(doc = "function([side:number=6]):table -- Get some information about the tanks accessible from the specified side.")
        public Object[] getTankInfo(Context context, Arguments args) {
            Direction side = null;
            if (args.count() > 0) {
                int value = args.checkInteger(0);
                side = value >= 0 && value < 6 ? Direction.from3DDataValue(value) : null;
            }
            IFluidHandler handler = handler(target, side);
            if (handler == null) {
                return new Object[0];
            }
            FluidTankInfo[] tanks = new FluidTankInfo[handler.getTanks()];
            for (int tank = 0; tank < tanks.length; tank++) {
                tanks[tank] = new FluidTankInfo(handler.getFluidInTank(tank).copy(), handler.getTankCapacity(tank));
            }
            return tanks;
        }
    }
}
