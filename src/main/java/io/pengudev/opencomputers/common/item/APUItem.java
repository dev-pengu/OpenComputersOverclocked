package io.pengudev.opencomputers.common.item;

import net.minecraft.MethodsReturnNonnullByDefault;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * An APU: a CPU with integrated graphics. Its processor is one tier above its graphics (tier 0 is a tier 2 CPU
 * with tier 1 graphics); the creative APU (tier 2) has a tier 3 CPU and tier 3 graphics.
 */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class APUItem extends ProcessorItem {

    private final int tier;

    public APUItem(Properties properties, int tier) {
        super(properties);
        this.tier = tier;
    }

    @Override
    public int tier() {
        return tier;
    }

    @Override
    public int cpuTier() {
        return Math.min(2, tier + 1);
    }

    public int gpuTier() {
        return tier;
    }
}
