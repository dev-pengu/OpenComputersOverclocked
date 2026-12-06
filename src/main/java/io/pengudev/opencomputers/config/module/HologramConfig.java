package io.pengudev.opencomputers.config.module;

import io.pengudev.opencomputers.Constants;

import dev.toma.configuration.config.Config;
import dev.toma.configuration.config.Configurable;

@Config(
        id = Constants.MOD_ID + "_hologram",
        group = Constants.MOD_ID,
        filename = Constants.MOD_ID + "/hologram")
public class HologramConfig {

    @Configurable
    @Configurable.Comment({
            "The maximum scales of holograms, by tier. The size at scale 1 is 3x2x3 blocks, at scale 3 the hologram",
            "spans up to 9x6x9 blocks. Very large values may lead to rendering or performance issues, due to the",
            "high view distance."
    })
    public double[] maxScale = { 3, 4 };

    @Configurable
    @Configurable.Comment({
            "The maximum translation of holograms, by tier, in hologram sizes: 1 allows moving a hologram once by",
            "its own size."
    })
    public double[] maxTranslation = { 0.25, 0.5 };

    @Configurable
    @Configurable.Comment({
            "The delay forced on computers between calls to hologram.setRaw, in seconds. Lower it for faster",
            "updates, raise it if you're worried about bandwidth. In normal use this is never an issue."
    })
    @Configurable.DecimalRange(min = 0, max = 10)
    public double setRawDelay = 0.2;

    @Configurable
    @Configurable.Comment("Whether hologram projectors give off light. Takes effect after a restart.")
    public boolean emitLight = true;

    @Configurable
    @Configurable.Comment({
            "The energy a hologram projector uses per tick when every column of it is lit, times its scale. An",
            "empty hologram uses none."
    })
    @Configurable.DecimalRange(min = 0, max = 1000)
    public double cost = 0.2;

    @Configurable
    @Configurable.Comment({
            "How far away holograms are drawn, for a highest tier projector at its maximum scale; smaller ones",
            "are drawn as much less far as they're smaller. Client side."
    })
    @Configurable.DecimalRange(min = 0, max = 1024)
    public double renderDistance = 64;

    @Configurable
    @Configurable.Comment({
            "From how far away holograms start to fade out, scaled like renderDistance, so they don't vanish",
            "suddenly. Purely cosmetic. Client side."
    })
    @Configurable.DecimalRange(min = 0, max = 1024)
    public double fadeStartDistance = 48;

    @Configurable
    @Configurable.Comment({
            "The chance per frame that a hologram flickers a little, because that's what holograms do. At high",
            "frame rates you may want to lower it. 0 disables it. Client side."
    })
    @Configurable.DecimalRange(min = 0, max = 1)
    public double flickerFrequency = 0.025;

    /** The maximum scale for the tier. */
    public double maxScale(int tier) {
        return maxScale.length == 0 ? 3 : maxScale[Math.max(0, Math.min(maxScale.length - 1, tier))];
    }

    /** The largest maximum scale of all tiers, which render distances are relative to. */
    public double largestMaxScale() {
        double largest = 1;
        for (double scale : maxScale) {
            largest = Math.max(largest, scale);
        }
        return largest;
    }

    /** The maximum translation for the tier. */
    public double maxTranslation(int tier) {
        return maxTranslation.length == 0 ? 0.25 :
                maxTranslation[Math.max(0, Math.min(maxTranslation.length - 1, tier))];
    }
}
