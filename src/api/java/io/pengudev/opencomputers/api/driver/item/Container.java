package io.pengudev.opencomputers.api.driver.item;

import io.pengudev.opencomputers.api.driver.Item;
import net.minecraft.world.item.ItemStack;

/**
 * May be implemented by drivers for robot upgrades that act as hotswap bays, which can be
 * installed into the 'dynamic' slots, and provide on-the-fly changeable upgrade slots. These
 * drivers will not be queried for environments. The reported tier is the maximum tier supported
 * in the dynamic slot they provide.
 */
public interface Container extends Item {
  /**
   * The type of slot provided as the dynamic slot. This will usually be for other upgrades, but
   * may be for any type of item component. While the driver's own type implicitly has to be
   * {@link io.pengudev.opencomputers.api.driver.item.Slot.OCSlot#Container} and could therefor be
   * used instead, this makes the intention more clear
   * @param stack the item stack to get the provided slot type for
   * @return the slot type provided that dynamic slot upgrade
   * @see Slot
   */
  Slot providedSlot(ItemStack stack);

  /**
   * The maximum item tier of the items that can be placed into the slot provided by the specified
   * container. This will usually be equal to the container's tier
   * @param stack the item stack to return the supported tier for
   * @return the maximum tier supported by that dynamic slot upgrade
   */
  int providedTier(ItemStack stack);
}
