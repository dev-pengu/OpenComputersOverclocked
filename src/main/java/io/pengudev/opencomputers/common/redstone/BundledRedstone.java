package io.pengudev.opencomputers.common.redstone;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Bundled redstone from other mods: 16 colored signals per side, each in [0, 15] like plain redstone.
 * Integrations add a {@link InputProvider} to read the bundled signals coming into a block; they emit
 * a host's bundled outputs themselves, from {@link RedstoneSides#emittedBundledSignal}. With no provider,
 * there is no bundled redstone, and tier two redstone cards work like tier one ones.
 */
public final class BundledRedstone {

    public static final int COLORS = 16;
    public static final int MAX_SIGNAL = 15;

    private static final List<InputProvider> PROVIDERS = new CopyOnWriteArrayList<>();

    private BundledRedstone() {}

    public static void addProvider(InputProvider provider) {
        PROVIDERS.add(provider);
    }

    public static boolean isAvailable() {
        return !PROVIDERS.isEmpty();
    }

    public static int @Nullable [] computeInput(Level level, BlockPos pos, Direction side) {
        if (PROVIDERS.isEmpty() || !level.isLoaded(pos.relative(side))) {
            return null;
        }
        int[] result = null;
        for (InputProvider provider : PROVIDERS) {
            int[] input = provider.bundledInput(level, pos, side);
            if (input == null) {
                continue;
            }
            if (result == null) {
                result = new int[COLORS];
            }
            for (int color = 0; color < COLORS && color < input.length; color++) {
                result[color] = Math.max(result[color], input[color]);
            }
        }
        return result;
    }

    @FunctionalInterface
    public interface InputProvider {

        int @Nullable [] bundledInput(Level level, BlockPos pos, Direction side);
    }
}
