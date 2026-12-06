package io.pengudev.opencomputers.config.module;

import io.pengudev.opencomputers.Constants;

import dev.toma.configuration.config.Config;
import dev.toma.configuration.config.Configurable;

@Config(
        id = Constants.MOD_ID + "_client",
        group = Constants.MOD_ID,
        filename = Constants.MOD_ID + "/client")
public class ClientConfig {

    @Configurable
    @Configurable.Comment({
            "The volume multiplier applied to sounds from this mod, like disk access sounds. Disable sounds by",
            "setting this to zero."
    })
    @Configurable.DecimalRange(min = 0, max = 2)
    public double soundVolume = 1.0;

    @Configurable
    @Configurable.Comment({
            "The loudness of computers' speaker beeps, from 0 (muted, not even generated) to 127 (full amplitude)."
    })
    @Configurable.Range(min = 0, max = 127)
    public int beepVolume = 32;

    @Configurable
    @Configurable.Comment("The distance in blocks within which computer beeps can be heard.")
    @Configurable.DecimalRange(min = 0, max = 64)
    public double beepRadius = 16;

    @Configurable
    @Configurable.Comment({
            "The color of monochrome text, i.e. on tier one screens and GPUs, or higher tiers set to 1-bit color",
            "depth. Defaults to white."
    })
    @Configurable.Gui.ColorValue
    public int monochromeColor = 0xFFFFFF;

    @Configurable
    @Configurable.Comment("Whether to show robots' names above them.")
    public boolean robotLabels = true;

    @Configurable
    @Configurable.Comment("Whether to not show your special thinger (if you have one you know it).")
    public boolean hideOwnPet = false;

    @Configurable
    @Configurable.Comment({
            "Whether recipe viewers (JEI, REI, EMI) show only one facade (stone's) instead of one per block. The",
            "facades creative tab still has them all. Takes effect when the recipe viewer reloads, e.g. on rejoining."
    })
    public boolean condenseFacades = false;
}
