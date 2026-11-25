package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.driver.EnvironmentProvider;
import io.pengudev.opencomputers.api.driver.item.HostAware;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.internal.Adapter;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.common.agent.AgentHost;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.common.robot.Robot;
import io.pengudev.opencomputers.server.component.AgentTankController;
import io.pengudev.opencomputers.server.component.RobotTankController;
import io.pengudev.opencomputers.server.component.UpgradeTankController;

import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** The driver for tank controller upgrades, a tier 2 upgrade: in adapters, robots and drones. */
public class DriverTankControllerUpgrade extends ItemDriver implements HostAware {

    public static final DriverTankControllerUpgrade INSTANCE = new DriverTankControllerUpgrade();
    public static final EnvironmentProvider PROVIDER = stack -> INSTANCE.worksWith(stack) ?
            UpgradeTankController.class : null;

    private DriverTankControllerUpgrade() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.is(OCItems.TANK_CONTROLLER_UPGRADE.get());
    }

    @Override
    public boolean worksWith(ItemStack stack, Class<? extends EnvironmentHost> host) {
        return worksWith(stack) && (Adapter.class.isAssignableFrom(host) ||
                io.pengudev.opencomputers.api.internal.Agent.class.isAssignableFrom(host));
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host) {
        if (isClient(host)) {
            return null;
        }
        if (host instanceof Robot robot) {
            return new RobotTankController(robot);
        }
        if (host instanceof AgentHost agent) {
            return new AgentTankController(agent);
        }
        return host instanceof Adapter ? new UpgradeTankController(host) : null;
    }

    @Override
    public Slot slot(ItemStack stack) {
        return Slot.OCSlot.Upgrade;
    }

    @Override
    public int tier(ItemStack stack) {
        return 1;
    }
}
