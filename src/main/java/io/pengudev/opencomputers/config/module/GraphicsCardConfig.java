package io.pengudev.opencomputers.config.module;

import io.pengudev.opencomputers.Constants;

import dev.toma.configuration.config.Config;
import dev.toma.configuration.config.Configurable;

@Config(
        id = Constants.MOD_ID + "_gpu",
        group = Constants.MOD_ID,
        filename = Constants.MOD_ID + "/gpu")
public class GraphicsCardConfig {

    @Configurable
    @Configurable.Comment({
            "The video memory of the three tiers of graphics cards, as multiples of their maximum resolution. For",
            "example, a tier 2 graphics card with 2 can allocate buffers with up to 80*25*2 characters in total."
    })
    @Configurable.FixedSize
    @Configurable.DecimalRange(min = 0, max = 64)
    public double[] vramSizes = { 1, 2, 3 };

    @Configurable
    @Configurable.Comment({
            "The call budget cost of copying video memory to a screen (bitblt), which can cause a lot of network",
            "traffic. The cost for tier N is bitbltCost * 2^N. Increase this to throttle bitblt more."
    })
    @Configurable.DecimalRange(min = 0, max = Double.MAX_VALUE)
    public double bitbltCost = 0.5;

    /** The video memory multiplier of the tier, clamped to the configured tiers. */
    public double vramSize(int tier) {
        return vramSizes[Math.max(0, Math.min(vramSizes.length - 1, tier))];
    }
}
