package io.pengudev.opencomputers.api.driver.item;

import net.minecraft.world.item.ItemStack;

/**
 * Common functionality provided by parts that influence a machine's speed. By default
 * this is implemented by OpenComputers' {@link Processor}s and {@link Memory}. The actual
 * call budget of a machine is set to the average of the specified call budget of all present
 * components.
 * <br>
 * If no component providing a call budget is present in a machine, a value of <tt>1.0</tt> will be
 * used
 */
public interface CallBudget {

  /**
   * The budget for direct calls provided by the specified component.
   * <br>
   * For reference the default budgets for OpenComputers' processors are 0.5, 1.0, and 1.5 for tier
   * one, two, and three, respectively.
   * @param stack the stack representing the part to get the call budget for
   * @return the budget for direct calls per tick provided
   */
  double getCallBudget(ItemStack stack);
}
