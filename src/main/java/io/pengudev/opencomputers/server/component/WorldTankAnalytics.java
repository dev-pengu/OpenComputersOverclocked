package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.integration.vanilla.FluidTankInfo;
import io.pengudev.opencomputers.util.WorldInventories;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraftforge.fluids.capability.IFluidHandler;

/**
 * The callbacks of components that inspect the tanks around their host: the transposer and the tank
 * controller. Callbacks of interfaces are found like those of classes, see {@code Callbacks}.
 */
public interface WorldTankAnalytics {

    BlockPos position();

    Level level() throws Exception;

    Direction checkSide(Arguments args, int index);

    interface TankFunction {

        Object[] apply(IFluidHandler tank) throws Exception;
    }

    private Object[] withTank(Arguments args, TankFunction f) throws Exception {
        Direction side = checkSide(args, 0);
        IFluidHandler handler = WorldInventories.fluidHandlerAt(level(), position().relative(side), side.getOpposite());
        return handler == null ? new Object[] { null, ErrorMessage.NO_TANK } : f.apply(handler);
    }

    private static int optTank(IFluidHandler handler, Arguments args, int index) {
        if (args.count() <= index || args.checkAny(index) == null) {
            return -1;
        }
        int tank = args.checkInteger(index) - 1;
        if (tank < 0 || tank >= handler.getTanks()) {
            throw new IllegalArgumentException(ErrorMessage.INVALID_TANK_INDEX);
        }
        return tank;
    }

    @Callback(
              doc = "function(side:number [, tank:number]):number -- Get the amount of fluid in the specified tank on the specified side.")
    default Object[] getTankLevel(Context context, Arguments args) throws Exception {
        return withTank(
                args,
                tank -> {
                    int index = optTank(tank, args, 1);
                    if (index >= 0) {
                        return new Object[] { tank.getFluidInTank(index).getAmount() };
                    }
                    int total = 0;
                    for (int i = 0; i < tank.getTanks(); i++) {
                        total += tank.getFluidInTank(i).getAmount();
                    }
                    return new Object[] { total };
                });
    }

    @Callback(
              doc = "function(side:number [, tank:number]):number -- Get the capacity of the specified tank on the specified side.")
    default Object[] getTankCapacity(Context context, Arguments args) throws Exception {
        return withTank(
                args,
                tank -> {
                    int index = optTank(tank, args, 1);
                    if (index >= 0) {
                        return new Object[] { tank.getTankCapacity(index) };
                    }
                    int max = 0;
                    for (int i = 0; i < tank.getTanks(); i++) {
                        max = Math.max(max, tank.getTankCapacity(i));
                    }
                    return new Object[] { max };
                });
    }

    @Callback(
              doc = "function(side:number [, tank:number]):table -- Get a description of the fluid in the the specified tank on the specified side.")
    default Object[] getFluidInTank(Context context, Arguments args) throws Exception {
        if (!WorldAware.inspectionAllowed()) {
            return WorldAware.NOT_ENABLED;
        }
        return withTank(
                args,
                tank -> {
                    int index = optTank(tank, args, 1);
                    if (index >= 0) {
                        return new Object[] { info(tank, index) };
                    }
                    FluidTankInfo[] tanks = new FluidTankInfo[tank.getTanks()];
                    for (int i = 0; i < tanks.length; i++) {
                        tanks[i] = info(tank, i);
                    }
                    return new Object[] { tanks };
                });
    }

    private static FluidTankInfo info(IFluidHandler tank, int index) {
        return new FluidTankInfo(tank.getFluidInTank(index).copy(), tank.getTankCapacity(index));
    }

    @Callback(
              doc = "function(side:number):number -- Get the number of tanks available on the specified side.")
    default Object[] getTankCount(Context context, Arguments args) throws Exception {
        return withTank(args, tank -> new Object[] { tank.getTanks() });
    }
}
