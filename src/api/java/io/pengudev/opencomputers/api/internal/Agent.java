package io.pengudev.opencomputers.api.internal;

import io.pengudev.opencomputers.api.machine.MachineHost;
import java.util.UUID;
import net.minecraft.world.Container;
import net.minecraftforge.common.util.FakePlayer;

/**
 * Marker interface for autonomous agents such as robots and drones
 */
public interface Agent extends MachineHost, Rotatable {
  /**
   * The equipment inventory of this agent. If an agent has no equipment slots this will be a
   * zero-sized inventory
   */
  Container equipmentInventory();

  /**
   * The main inventory of this agent, which it (usually) also can interact with on its own.
   * If an agent has no inventory slots this will be a zero-sized inventory.
   */
  Container mainInventory();

  /**
   * Provides access to the tanks of the agent. If an agent has no tanks this will be a zero-sized
   * multi-tank.
   */
  MultiTank tank();

  /**
   * Gets the index of the currently selected slot in the agent's inventory
   */
  int selectedSlot();

  /**
   * Set the index of the currently selected slot
   */
  void setSelectedSlot(int index);

  /**
   * Get the index of the currently selected tank
   */
  int selectedTank();

  /**
   * Set the index of the currently selected tank
   */
  void setSelectedTank(int index);

  /**
   * Returns the fake player used to represnt the agent as an entity for certain actions that
   * require one. This may be the common OpenComputers fake player
   */
  FakePlayer player();

  /**
   * Get the name of this agent
   */
  String name();

  /**
   * Set the name of the agent
   */
  void setName(String name);

  /**
   * The name of the player owning this agent
   */
  String ownerName();

  /**
   * The UUID of the player owning this agent
   */
  UUID ownerUUID();
}
