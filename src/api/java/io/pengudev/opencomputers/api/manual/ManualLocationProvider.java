package io.pengudev.opencomputers.api.manual;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Optional;

/**
 * Finds the manual page documenting an item or block, for addons whose things aren't found from the pages showing
 * them, e.g. items documented in an entry about something else. Registered with
 * {@link io.pengudev.opencomputers.api.module.ManualAPI#addLocationProvider}.
 */
@FunctionalInterface
public interface ManualLocationProvider {

    /** The page documenting the item, or empty to leave it to other providers. */
    Optional<ManualLocation> locate(ItemStack stack);

    /**
     * The page documenting the block at the position, or empty to leave it to other providers. By default, no
     * page: blocks are then looked up by the item they're picked as.
     */
    default Optional<ManualLocation> locate(Level level, BlockPos pos) {
        return Optional.empty();
    }
}
