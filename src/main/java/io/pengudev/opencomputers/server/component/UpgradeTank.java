package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.internal.Agent;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidTank;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;

import java.util.Map;

/** A tank upgrade: a tank for the device it's in. Changes are signaled as {@code tank_changed}. */
public class UpgradeTank extends ManagedEnvironment implements IFluidTank, DeviceInfo {

    private final EnvironmentHost owner;
    private final FluidTank tank;

    public UpgradeTank(EnvironmentHost owner, int capacity) {
        this.owner = owner;
        this.tank = new FluidTank(capacity);
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.None).create());
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return Map.of(
                DeviceAttribute.Class, DeviceClass.Generic,
                DeviceAttribute.Description, "Tank upgrade",
                DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                DeviceAttribute.Product, "Superblubb V10",
                DeviceAttribute.Capacity, String.valueOf(tank.getCapacity()));
    }

    private int tankIndex() {
        if (owner instanceof Agent agent && agent.tank() != null) {
            for (int i = 0; i < agent.tank().tankCount(); i++) {
                if (agent.tank().getFluidTank(i) == this) {
                    return i + 1;
                }
            }
        }
        return 1;
    }

    @Override
    public FluidStack getFluid() {
        return tank.getFluid();
    }

    @Override
    public int getFluidAmount() {
        return tank.getFluidAmount();
    }

    @Override
    public int getCapacity() {
        return tank.getCapacity();
    }

    @Override
    public boolean isFluidValid(FluidStack stack) {
        return tank.isFluidValid(stack);
    }

    @Override
    public int fill(FluidStack resource, IFluidHandler.FluidAction action) {
        int amount = tank.fill(resource, action);
        if (action.execute() && amount > 0 && node() != null) {
            node().sendToVisible("computer.signal", "tank_changed", tankIndex(), amount);
        }
        return amount;
    }

    @Override
    public FluidStack drain(int maxDrain, IFluidHandler.FluidAction action) {
        FluidStack drained = tank.drain(maxDrain, action);
        if (action.execute() && !drained.isEmpty() && node() != null) {
            node().sendToVisible("computer.signal", "tank_changed", tankIndex(), -drained.getAmount());
        }
        return drained;
    }

    @Override
    public FluidStack drain(FluidStack resource, IFluidHandler.FluidAction action) {
        return resource.isFluidEqual(tank.getFluid()) ? drain(resource.getAmount(), action) : FluidStack.EMPTY;
    }

    @Override
    public void load(CompoundTag nbt) {
        super.load(nbt);
        tank.readFromNBT(nbt);
    }

    @Override
    public void save(CompoundTag nbt) {
        super.save(nbt);
        tank.writeToNBT(nbt);
    }
}
