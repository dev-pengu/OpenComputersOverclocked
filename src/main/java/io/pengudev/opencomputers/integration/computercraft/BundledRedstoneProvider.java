package io.pengudev.opencomputers.integration.computercraft;

import io.pengudev.opencomputers.common.redstone.BundledRedstone;
import io.pengudev.opencomputers.common.redstone.RedstoneSides;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

import dan200.computercraft.api.ComputerCraftAPI;
import org.jetbrains.annotations.Nullable;

/**
 * Bundled redstone with CC: Tweaked, both ways: CC computers (and anything else using CC's bundled redstone) read
 * our blocks' bundled outputs, and our blocks read CC's. CC's bundled signals are on or off per color, so ours are
 * on if above 0, and CC's read as 15.
 */
final class BundledRedstoneProvider implements dan200.computercraft.api.redstone.BundledRedstoneProvider {

    private BundledRedstoneProvider() {}

    static void register() {
        ComputerCraftAPI.registerBundledRedstoneProvider(new BundledRedstoneProvider());
        BundledRedstone.addProvider(BundledRedstoneProvider::bundledInput);
    }

    @Override
    public int getBundledRedstoneOutput(Level level, BlockPos pos, Direction side) {
        if (!(level.getBlockEntity(pos) instanceof RedstoneSides.Holder holder)) {
            return -1;
        }
        int mask = 0;
        for (int color = 0; color < BundledRedstone.COLORS; color++) {
            if (holder.redstone().emittedBundledSignal(side, color) > 0) {
                mask |= 1 << color;
            }
        }
        return mask;
    }

    private static int @Nullable [] bundledInput(Level level, BlockPos pos, Direction side) {
        int mask = ComputerCraftAPI.getBundledRedstoneOutput(level, pos.relative(side), side.getOpposite());
        if (mask < 0) {
            return null;
        }
        int[] values = new int[BundledRedstone.COLORS];
        for (int color = 0; color < values.length; color++) {
            values[color] = (mask & (1 << color)) != 0 ? BundledRedstone.MAX_SIGNAL : 0;
        }
        return values;
    }
}
