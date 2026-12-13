package io.pengudev.opencomputers.api.prefab;

import io.pengudev.opencomputers.api.internal.Adapter;
import io.pengudev.opencomputers.api.internal.Case;
import io.pengudev.opencomputers.api.internal.Robot;
import io.pengudev.opencomputers.api.internal.Rotatable;
import io.pengudev.opencomputers.api.internal.Server;
import io.pengudev.opencomputers.api.internal.Tablet;
import io.pengudev.opencomputers.api.network.EnvironmentHost;

import net.minecraft.world.item.ItemStack;

/**
 * If you wish to create item components such as the network card or hard drives
 * you will need an item driver.
 * <br>
 * This prefab allows creating a driver that works for a specified list of item
 * stacks (to support different items with the same id but different damage
 * values). Item data is kept in the default <tt>oc:data</tt> tag; see
 * {@link io.pengudev.opencomputers.api.driver.Item#dataTag(ItemStack)}.
 * <br>
 * You still have to specify your component's slot type and provide the
 * implementation for creating its environment, if any.
 *
 * @see io.pengudev.opencomputers.api.network.ManagedEnvironment
 */
public abstract class DriverItem implements io.pengudev.opencomputers.api.driver.Item {

    protected final ItemStack[] items;

    protected DriverItem(final ItemStack... items) {
        this.items = items.clone();
    }

    @Override
    public boolean worksWith(ItemStack stack) {
        if (stack != null) {
            for (ItemStack item : items) {
                if (item != null && item.is(stack.getItem())) {
                    return true;
                }
            }
        }

        return false;
    }

    @Override
    public int tier(ItemStack stack) {
        return 0;
    }

    // Convenience methods

    protected boolean isAdapter(Class<? extends EnvironmentHost> host) {
        return Adapter.class.isAssignableFrom(host);
    }

    protected boolean isComputer(Class<? extends EnvironmentHost> host) {
        return Case.class.isAssignableFrom(host);
    }

    protected boolean isRobot(Class<? extends EnvironmentHost> host) {
        return Robot.class.isAssignableFrom(host);
    }

    protected boolean isRotatable(Class<? extends EnvironmentHost> host) {
        return Rotatable.class.isAssignableFrom(host);
    }

    protected boolean isServer(Class<? extends EnvironmentHost> host) {
        return Server.class.isAssignableFrom(host);
    }

    protected boolean isTablet(Class<? extends EnvironmentHost> host) {
        return Tablet.class.isAssignableFrom(host);
    }
}
