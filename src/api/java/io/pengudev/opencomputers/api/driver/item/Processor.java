package io.pengudev.opencomputers.api.driver.item;

import io.pengudev.opencomputers.api.driver.Item;
import io.pengudev.opencomputers.api.machine.Architecture;
import net.minecraft.world.item.ItemStack;

/**
 * Use this interface to implement item drivers extending the number of components a server can
 * control. The item must be installed in the actual server's inventory to work. If it is installed
 * in an external inventory the server will not recognize the memory.
 */
public interface Processor extends Item {
  /**
   * The additional number of components supported if this processor is installed in the server
   * @param stack the processor to get the number of supported components for
   * @return the number of additionally supported components
   */
  int supportedComponents(ItemStack stack);

  /**
   * The architecture of this CPU. This usually controls which architecture is created for a machine
   * the CPU is installed in
   * @param stack the stack representing the CPU to get the architecture for
   * @return the type of this CPU's architecture
   */
  Class<? extends Architecture> architecture(ItemStack stack);
}
