package io.pengudev.opencomputers.config.module;

import io.pengudev.opencomputers.Constants;

import dev.toma.configuration.config.Config;
import dev.toma.configuration.config.Configurable;

@Config(id = Constants.MOD_ID + "_power", group = Constants.MOD_ID)
public class PowerConfig {

    @Configurable
    @Configurable.Comment({
            "Whether to ignore any power requirements. Whenever something requires power to function, it will try to",
            "get the needed energy from the buffer of its connector node, and in case it fails it won't perform the",
            "action / trigger a shutdown / whatever. Setting this to true will simply make the check 'is there enough",
            "energy' succeed unconditionally. Buffers are still filled and emptied following the usual rules, there just",
            "is no failure case anymore. The converter will however not accept power from other mods."
    })
    public boolean ignorePower = false;
}
