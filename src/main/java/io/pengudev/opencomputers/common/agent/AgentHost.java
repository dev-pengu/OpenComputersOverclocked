package io.pengudev.opencomputers.common.agent;

import io.pengudev.opencomputers.api.internal.Agent;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/**
 * What robots and drones share for acting in the world, beyond {@link Agent}: the block they're in, their inventory,
 * and breaking blocks over time. {@link AgentPlayer} and
 * {@link io.pengudev.opencomputers.server.component.AgentComponent} work against this.
 */
public interface AgentHost extends Agent {

    /** The block the agent is in. */
    BlockPos pos();

    /** The agent's inventory: its equipment (drones have none), then its main inventory. */
    AgentInventory inventory();

    /** Drops the stack into the world, at the agent, or next to it towards the direction. */
    void spawnStack(ItemStack stack, @Nullable Direction direction);

    /** The block the agent is currently breaking, if any. */
    BlockBreaking breaking();

    /** Shows the agent swinging its tool for the time, if it can. */
    default void animateSwing(double seconds) {}

    @Override
    default Container equipmentInventory() {
        return inventory().equipmentInventory();
    }

    @Override
    default Container mainInventory() {
        return inventory().mainInventory();
    }

    @Override
    default int selectedSlot() {
        return inventory().selectedSlot();
    }

    @Override
    default void setSelectedSlot(int index) {
        inventory().setSelectedSlot(index);
    }
}
