package io.pengudev.opencomputers.api.machine;

import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.Node;
import net.minecraft.world.item.ItemStack;

/**
 * Implemented by 'hosts' of machine instances. It provides some context for the machine.
 */
public interface MachineHost extends EnvironmentHost {

  /**
   * The machine currently hosted
   */
  Machine machine();

  /**
   * List of all components that are built into this machine directly
   */
  Iterable<ItemStack> internalComponents();

  /**
   * Get the slot a component with the specified address is in. Intended to allow determining the
   * slot of <em>item</em> components sitting in computers.
   * @param address the address of the component to get the slot for
   * @return the index of the slot the component is in
   */
  int componentSlot(String address);

  /**
   * Called on the owner when the machine's {@link io.pengudev.opencomputers.api.network.Environment#onConnect(Node)}
   * method gets called
   * @param node the node that was connected to the network
   */
  void onMachineConnect(Node node);

  /**
   * Called on the owner when the machine's {@link io.pengudev.opencomputers.api.network.Environment#onDisconnect(Node)}
   * method gets called
   * @param node the node that was disconnected from the network
   */
  void onMachineDisconnect(Node node);

  /**
   * Helper method for printing the machine position
   */
  default String machinePosition() {
    if (level() != null && level().dimension() != null) {
      return "(%g, %g, %g, %s)".formatted(xPosition(), yPosition(), zPosition(), level().dimension().location());
    } else {
      return "(%g %g %g)".formatted(xPosition(), yPosition(), zPosition());
    }
  }
}
