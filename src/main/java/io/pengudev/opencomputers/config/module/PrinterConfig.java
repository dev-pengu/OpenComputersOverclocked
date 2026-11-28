package io.pengudev.opencomputers.config.module;

import io.pengudev.opencomputers.Constants;

import dev.toma.configuration.config.Config;
import dev.toma.configuration.config.Configurable;

@Config(
        id = Constants.MOD_ID + "_printer",
        group = Constants.MOD_ID,
        filename = Constants.MOD_ID + "/printer")
public class PrinterConfig {

    @Configurable
    @Configurable.Comment({
            "Whether chamelium is edible. When eaten, it gives a (short) invisibility buff, and (slightly longer)",
            "blindness debuff."
    })
    public boolean chameliumEdible = true;
}
