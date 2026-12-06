package io.pengudev.opencomputers.server.network;

import net.minecraft.world.item.DyeColor;

/**
 * Implemented by block entities whose network connections depend on a cable color, i.e. cables. Two neighbors
 * only connect if their colors match, or one of them is light gray (the default, which connects to everything).
 * Block entities that don't implement this count as light gray.
 */
public interface CableColored {

    DyeColor cableColor();
}
