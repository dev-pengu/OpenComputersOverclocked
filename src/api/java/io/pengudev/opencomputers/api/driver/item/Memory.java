package io.pengudev.opencomputers.api.driver.item;

import io.pengudev.opencomputers.api.driver.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Use this interface to implement item drivers extend the memory of a computer. The item must
 * be installed in the actual computer's inventory to work. If it is installed in an external
 * inventory the computer will not recognize the memory
 */
public interface Memory extends Item {
  /**
   * The amount of RAM this component provides, as a generic scaling factor
   * <br>
   * This factor has to be interpreted by each individual architecture to fit its own memory needs.
   * The acutal values returned here should roughly be equivalent to the item's tier. eg: built-in
   * memory modules provide 192 for tier 1, 256 for tier 1.5 and 384 for tier 2, etc.
   * @param stack the item to get the provided memory for
   * @return the amount of memory the specified component provides
   */
  double amount(ItemStack stack);
}
