package io.pengudev.opencomputers.integration.computercraft;

import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

/**
 * Blocks other integrations drive themselves, so adapters don't get their ComputerCraft peripherals too, which would
 * duplicate their methods. Free of ComputerCraft classes, so it can be used without it.
 */
public final class PeripheralExclusions {

    private static final List<Predicate<BlockEntity>> EXCLUSIONS = new CopyOnWriteArrayList<>();

    private PeripheralExclusions() {}

    public static void add(Predicate<BlockEntity> drivenNatively) {
        EXCLUSIONS.add(drivenNatively);
    }

    static boolean isExcluded(BlockEntity blockEntity) {
        for (Predicate<BlockEntity> exclusion : EXCLUSIONS) {
            if (exclusion.test(blockEntity)) {
                return true;
            }
        }
        return false;
    }
}
