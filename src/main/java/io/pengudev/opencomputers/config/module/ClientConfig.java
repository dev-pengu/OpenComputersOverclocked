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
