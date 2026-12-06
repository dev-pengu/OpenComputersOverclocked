package io.pengudev.opencomputers.api.driver.item;

import io.pengudev.opencomputers.api.driver.Item;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import net.minecraft.world.item.ItemStack;

/**
 * This interface can be added to item drivers to allow them to be picky about their supported host
 * environment. Useful for drivers for components that should only go into certain environments,
 * such as robot specific upgrades.
 */
public interface HostAware extends Item {
  /**
   * Used to determine the item types this driver handles
   *
   * @param stack the item to check
   * @param host the type of host the environment would live in
   * @return <tt>true</tt> if the item is supported; <tt>false</tt> otherwise
   */
  boolean worksWith(ItemStack stack, Class<? extends EnvironmentHost> host);
}
