package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.common.agent.AgentHost;
import io.pengudev.opencomputers.integration.vanilla.FluidTankInfo;

import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.IFluidTank;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;

import java.util.Optional;

/**
 * A tank controller in an agent (a drone; robots have {@link RobotTankController}): the adapter's inspection of the
 * tanks around it, by the agent's sides, and its own tanks and fluid containers in its inventory: inspecting them,
 * and moving fluid between the selected item and the selected tank.
 */
public class AgentTankController extends UpgradeTankController {

    protected final AgentHost agent;

    public AgentTankController(AgentHost agent) {
        super(agent, Visibility.Neighbors);
        this.agent = agent;
    }

    @Override
    public Direction checkSide(Arguments args, int index) {
        int side = args.checkInteger(index);
        if (side < 0 || side > 5) {
            throw new IllegalArgumentException(ErrorMessage.INVALID_SIDE);
        }
        return agent.toGlobal(Direction.from3DDataValue(side));
    }

    private int optSlot(Arguments args, int n) {
        if (args.count() > n && args.checkAny(n) != null) {
            int slot = args.checkInteger(n) - 1;
            if (slot < 0 || slot >= agent.inventory().inventorySize()) {
                throw new IllegalArgumentException(ErrorMessage.INVALID_SLOT);
            }
            return slot;
        }
        return agent.inventory().selectedSlot();
    }

    private Optional<IFluidHandlerItem> handlerIn(int slot) {
        ItemStack stack = agent.inventory().inventoryItem(slot);
        return stack.isEmpty() ? Optional.empty() : FluidUtil.getFluidHandler(stack.copyWithCount(1)).resolve();
    }

    @Callback(doc = "function([slot:number]):number -- Get the amount of fluid in the tank item in the specified slot or the selected slot.")
    public Object[] getTankLevelInSlot(Context context, Arguments args) {
        return new Object[] { handlerIn(optSlot(args, 0)).map(handler -> handler.getFluidInTank(0).getAmount())
                .orElse(0) };
    }

    @Callback(doc = "function([slot:number]):number -- Get the capacity of the tank item in the specified slot of the robot or the selected slot.")
    public Object[] getTankCapacityInSlot(Context context, Arguments args) {
        return new Object[] { handlerIn(optSlot(args, 0)).map(handler -> handler.getTankCapacity(0)).orElse(0) };
    }

    @Callback(doc = "function([slot:number]):table -- Get a description of the fluid in the tank item in the specified slot or the selected slot.")
    public Object[] getFluidInTankInSlot(Context context, Arguments args) {
        if (!inspectionAllowed()) {
            return NOT_ENABLED;
        }
        return handlerIn(optSlot(args, 0))
                .map(handler -> new Object[] { new FluidTankInfo(handler.getFluidInTank(0).copy(),
                        handler.getTankCapacity(0)) })
                .orElse(new Object[] { null, ErrorMessage.NO_TANK });
    }

    @Callback(doc = "function([tank:number]):table -- Get a description of the fluid in the tank in the specified slot or the selected slot.")
    public Object[] getFluidInInternalTank(Context context, Arguments args) {
        if (!inspectionAllowed()) {
            return NOT_ENABLED;
        }
        int index = args.count() > 0 && args.checkAny(0) != null ? args.checkInteger(0) - 1 : agent.selectedTank();
        IFluidTank tank = agent.tank().getFluidTank(index);
        return tank == null ? new Object[] { null, ErrorMessage.NO_TANK } :
                new Object[] { new FluidTankInfo(tank.getFluid().copy(), tank.getCapacity()) };
    }

    private Object[] transfer(Arguments args, boolean intoTank) {
        int amount = Math.max(0, args.optInteger(0, 1000));
        IFluidTank tank = agent.tank().getFluidTank(agent.selectedTank());
        if (tank == null) {
            return new Object[] { null, ErrorMessage.NO_TANK_SELECTED };
        }
        int slot = agent.inventory().selectedSlot();
        ItemStack stack = agent.inventory().inventoryItem(slot);
        if (stack.isEmpty()) {
            return new Object[] { null, ErrorMessage.NOTHING_SELECTED };
        }
        ItemStack single = stack.copyWithCount(1);
        Optional<IFluidHandlerItem> found = FluidUtil.getFluidHandler(single).resolve();
        if (found.isEmpty()) {
            return new Object[] { null, ErrorMessage.NOT_A_FLUID_CONTAINER };
        }
        IFluidHandlerItem item = found.get();
        int moved;
        if (intoTank) {
            FluidStack drained = item.drain(amount, IFluidHandler.FluidAction.SIMULATE);
            moved = tank.fill(drained, IFluidHandler.FluidAction.SIMULATE);
            if (moved <= 0) {
                return new Object[] { null, ErrorMessage.INCOMPATIBLE_OR_NO_FLUID };
            }
            tank.fill(item.drain(moved, IFluidHandler.FluidAction.EXECUTE), IFluidHandler.FluidAction.EXECUTE);
        } else {
            FluidStack offered = tank.drain(amount, IFluidHandler.FluidAction.SIMULATE);
            moved = item.fill(offered, IFluidHandler.FluidAction.EXECUTE);
            if (moved <= 0) {
                return new Object[] { null, ErrorMessage.INCOMPATIBLE_OR_NO_SPACE };
            }
            tank.drain(moved, IFluidHandler.FluidAction.EXECUTE);
        }
        ItemStack result = item.getContainer();
        stack.shrink(1);
        agent.inventory().setInventoryItem(slot, stack);
        if (stack.isEmpty()) {
            agent.inventory().setInventoryItem(slot, result);
        } else {
            agent.spawnStack(agent.inventory().insert(result), null);
        }
        return new Object[] { true, moved };
    }

    @Callback(doc = "function([amount:number]):boolean -- Transfers fluid from a tank item in the selected slot into the selected tank.")
    public Object[] drain(Context context, Arguments args) {
        return transfer(args, true);
    }

    @Callback(doc = "function([amount:number]):boolean -- Transfers fluid from the selected tank into a tank item in the selected slot.")
    public Object[] fill(Context context, Arguments args) {
        return transfer(args, false);
    }
}
