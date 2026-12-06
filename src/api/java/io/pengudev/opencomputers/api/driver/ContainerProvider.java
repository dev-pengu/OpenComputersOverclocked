package io.pengudev.opencomputers.api.driver;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Container providers are used to access contents of item containers. Examples of this are servers, backpacks, etc.
 * Container providers are used to allow agents (robots, drones) to interact with such containers using the inventory
 * controller upgrade.
 * <br>
 * Implementations returned by {@link #getContainer(ItemStack, Player)} should save changes back to the item stack when
 * {@link Container#setChanged()} is called.
 */
public interface ContainerProvider {

    /**
     * Checks whether this provider works for the specified item stack.
     * @param stack the item stack to check for
     * @param player the player holding the item, may be <tt>null</tt>
     * @return <tt>true</tt> if the stack is supported; <tt>false</tt> otherwise
     */
    boolean worksWith(ItemStack stack, @Nullable Player player);

    /**
     * Get a container implementation that allows interfacing with the item container represented by the specified item
     * stack. The specified player may be <tt>null</tt>, but will usually be a <em>fake player</em> of the agent using
     * the inventory controller upgrade to access the item container.
     * @param stack the item stack to get the container for
     * @param player the player holding the item, may be <tt>null</tt>
     * @return the container representing the contents, or <tt>null</tt>
     */
    Container getContainer(ItemStack stack, @Nullable Player player);
}
