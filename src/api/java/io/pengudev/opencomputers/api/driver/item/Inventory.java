package io.pengudev.opencomputers.api.driver.item;

import io.pengudev.opencomputers.api.driver.Item;
import net.minecraft.world.item.ItemStack;

/**
 * This interface marks drivers for robot upgrades that provide inventory space to the
 * robot. This is only queried upon robot assembly.
 */
public interface Inventory extends Item {
  /**
   * The additional amount of inventory space the specified item provides.
   * @param stack the item to get the provided inventory space for
   * @return the provided inventory space
   */
  int inventoryCapacity(ItemStack stack);
}
