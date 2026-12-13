package io.pengudev.opencomputers.api.internal;

import io.pengudev.opencomputers.api.Persistable;
import io.pengudev.opencomputers.api.network.Environment;

import net.minecraft.world.entity.player.Player;

/**
 * This interface is implemented by the keyboard component, to allow more
 * flexible use of it.
 * <br>
 * You can obtain an instance of the keyboard component via the item driver
 * of the keyboard block, for example:
 * 
 * <pre>
 * 
 * final ItemStack stack = io.pengudev.opencomputers.api.Items.get("keyboard").createItemStack(1);
 * final Keyboard keyboard = (Keyboard) io.pengudev.opencomputers.api.Driver.driverFor(stack).createEnvironment(stack,
 *         this);
 * </pre>
 */
public interface Keyboard extends Environment, Persistable {

    /**
     * Sets a custom usability override. Instead of the default check, which is based on the player's reach to the
     * component's owner or to the screen block the input came through, the specified callback will be queried for
     * usability checks instead.
     * <br>
     * Pass <tt>null</tt> to unset a previously set override
     */
    void setUsableOverride(UsabilityChecker callback);

    /**
     * Contract interface that has to be implemented for usability check overrides
     *
     * @see #setUsableOverride(UsabilityChecker)
     */
    interface UsabilityChecker {

        /**
         * Whether the specified keyboard is usable by the specified player
         * 
         * @param keyboard the keyboard to check for
         * @param player   the player to check for
         * @return whether the keyboard is usable by the player
         */
        boolean isUsableByPlayer(Keyboard keyboard, Player player);
    }
}
