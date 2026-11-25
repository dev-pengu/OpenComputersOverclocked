package io.pengudev.opencomputers.common.agent;

import io.pengudev.opencomputers.api.internal.Agent;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/**
 * What robots and drones share for acting in the world, beyond {@link Agent}: the block they're in, the tool they
 * hold, their main inventory by index, and breaking blocks over time. {@link AgentPlayer} and
 * {@link io.pengudev.opencomputers.server.component.AgentComponent} work against this.
 */
public interface AgentHost extends Agent {

    /** The block the agent is in. */
    BlockPos pos();

    /** The equipped tool, or empty if it has none (drones never have one). */
    ItemStack tool();

    /** Replaces the equipped tool. Agents without a tool slot put the stack into their inventory instead. */
    void setTool(ItemStack stack);

    /** The number of usable slots in the main inventory. */
    int inventorySize();

    /** The stack in a slot of the main inventory, or empty if the slot isn't usable. */
    ItemStack inventoryItem(int slot);

    void setInventoryItem(int slot, ItemStack stack);

    /**
     * Puts the stack into the main inventory, stacking onto matching stacks first, starting at the selected slot.
     * May change the given stack; returns what didn't fit.
     */
    ItemStack insert(ItemStack stack);

    /** Drops the stack into the world, at the agent, or next to it towards the direction. */
    void spawnStack(ItemStack stack, @Nullable Direction direction);

    /** The block the agent is currently breaking, if any. */
    BlockBreaking breaking();

    /** Shows the agent swinging its tool for the time, if it can. */
    default void animateSwing(double seconds) {}
}
