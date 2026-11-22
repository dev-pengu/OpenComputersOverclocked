package io.pengudev.opencomputers.api.driver.item;

import io.pengudev.opencomputers.api.machine.Architecture;
import java.util.Collection;
import net.minecraft.world.item.ItemStack;

/**
 * May be implemented in processor drivers of processors that can be reconfigured. This is the case
 * for OC's built-in CPUs which can be reconfigured to any registered architecture. If a CPU has
 * such a driver, it may also be configured by the machine it is running in
 */
public interface MutableProcessor extends Processor {
  /**
   * Get a list of all architectures supported by this processor
   */
  Collection<Class<? extends Architecture>> allArchitectures();

  /**
   * Set the architecture to use for the specified processor
   * @param stack the processor to set the architecture for
   * @param architecture the architecture to use on the processor
   */
  void setArchitecture(ItemStack stack, Class<? extends Architecture> architecture);
}
