package io.pengudev.opencomputers.api.event;

import io.pengudev.opencomputers.api.internal.Agent;

import net.minecraft.world.item.ItemStack;

/**
 * Fired when a robot reads the durability of its tool (<tt>robot.durability()</tt>), after the default
 * computation: what's left of a damageable tool's durability, or else of its Forge Energy charge.
 * <br>
 * Use this for tools whose durability doesn't fit that, e.g. tools that break without disappearing should report
 * <tt>0</tt> when broken. This replaces the original's tool durability providers.
 */
public class RobotToolDurabilityEvent extends RobotEvent {

    /**
     * The robot's tool (not empty). Don't change it.
     */
    public final ItemStack tool;

    private double durability;

    public RobotToolDurabilityEvent(Agent agent, ItemStack tool, double durability) {
        super(agent);
        this.tool = tool;
        this.durability = durability;
    }

    /**
     * @return the tool's durability in [0, 1], or {@link Double#NaN} if the tool can't be damaged
     */
    public double getDurability() {
        return durability;
    }

    /**
     * @param durability the tool's durability, clamped to [0, 1], or {@link Double#NaN} if it can't be damaged
     */
    public void setDurability(double durability) {
        this.durability = Double.isNaN(durability) ? Double.NaN : Math.max(0, Math.min(1, durability));
    }
}
