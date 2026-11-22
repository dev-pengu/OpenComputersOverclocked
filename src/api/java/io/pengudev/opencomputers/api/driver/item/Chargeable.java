package io.pengudev.opencomputers.api.driver.item;

import net.minecraft.world.item.ItemStack;

/**
 * This interface can be implemented on items that go into a charger. This provides a generic way
 * of charging items.
 */
public interface Chargeable {
  /**
   * Whether the specified item stack can be charged.
   * @param stack the stack to check for
   * @return whether the specified item stack is chargeable
   */
  boolean canCharge(ItemStack stack);

  /**
   * Called when checking if an item can be charged or should be charged. To discharge an item, pass
   * a negative value.
   * @param stack the item to charge
   * @param amount the amount to inject into the item
   * @param simulate whether to only simulate injection
   * @return the remainder of the energy that could not be injected
   */
  long charge(ItemStack stack, long amount, boolean simulate);
}
