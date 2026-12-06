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
import io.pengudev.opencomputers.server.component.AgentInventoryController;
import io.pengudev.opencomputers.server.component.RobotInventoryController;
import io.pengudev.opencomputers.server.component.UpgradeInventoryController;

import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** The driver for inventory controller upgrades, a tier 2 upgrade: in adapters, robots and drones. */
public class DriverInventoryControllerUpgrade extends ItemDriver implements HostAware {

    public static final DriverInventoryControllerUpgrade INSTANCE = new DriverInventoryControllerUpgrade();
    public static final EnvironmentProvider PROVIDER = stack -> INSTANCE.worksWith(stack) ?
            UpgradeInventoryController.class : null;

    private DriverInventoryControllerUpgrade() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.is(OCItems.INVENTORY_CONTROLLER_UPGRADE.get());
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
            return new RobotInventoryController(robot);
        }
        if (host instanceof AgentHost agent) {
            return new AgentInventoryController(agent);
        }
        return host instanceof Adapter ? new UpgradeInventoryController(host) : null;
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
