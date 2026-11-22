package io.pengudev.opencomputers.config.module;

import io.pengudev.opencomputers.Constants;

import dev.toma.configuration.config.Config;
import dev.toma.configuration.config.Configurable;

@Config(
        id = Constants.MOD_ID + "_power",
        group = Constants.MOD_ID,
        filename = Constants.MOD_ID + "/power")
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

    @Configurable
    @Configurable.Comment({
            "The number of ticks between applying passive energy costs, such as the one of running computers. Costs",
            "are scaled accordingly, so this only trades accuracy for performance."
    })
    @Configurable.DecimalRange(min = 1, max = 200)
    public double tickFrequency = 10;

    @Configurable
    @Configurable.Comment({
            "The amount of energy a computer can store, so it can be started without a capacitor."
    })
    @Configurable.DecimalRange(min = 0, max = Double.MAX_VALUE)
    public double computerBuffer = 500;

    @Configurable
    @Configurable.Comment({ "The amount of energy a computer consumes per tick while running." })
    @Configurable.DecimalRange(min = 0, max = Double.MAX_VALUE)
    public double computerCost = 0.5;

    @Configurable
    @Configurable.Comment({
            "The factor applied to the energy cost of computers while they are sleeping (waiting for a signal or a",
            "timeout)."
    })
    @Configurable.DecimalRange(min = 0, max = Double.MAX_VALUE)
    public double sleepCostFactor = 0.1;

    @Configurable
    @Configurable.Comment({
            "Energy it takes to read one kilobyte from a file system. Applied per byte internally; specified per",
            "kilobyte to be more intuitive."
    })
    @Configurable.DecimalRange(min = 0, max = Double.MAX_VALUE)
    public double hddReadCost = 0.1;

    @Configurable
    @Configurable.Comment({
            "Energy it takes to write one kilobyte to a file system. Applied per byte internally; specified per",
            "kilobyte to be more intuitive."
    })
    @Configurable.DecimalRange(min = 0, max = Double.MAX_VALUE)
    public double hddWriteCost = 0.25;

    @Configurable
    @Configurable.Comment({
            "Energy it costs to re-program an EEPROM. This is deliberately expensive, to discourage frequent",
            "re-writing of EEPROMs."
    })
    @Configurable.DecimalRange(min = 0, max = Double.MAX_VALUE)
    public double eepromWriteCost = 50;

    @Configurable
    @Configurable.Comment({
            "Energy it takes to change a whole tier 1 screen with the set command. Applied per character changed, so",
            "this implicitly defines the cost for higher tier screens."
    })
    @Configurable.DecimalRange(min = 0, max = Double.MAX_VALUE)
    public double gpuSetCost = 2.0;

    @Configurable
    @Configurable.Comment({
            "Energy it takes to change a whole tier 1 screen with the fill command. Applied per character changed."
    })
    @Configurable.DecimalRange(min = 0, max = Double.MAX_VALUE)
    public double gpuFillCost = 1.0;

    @Configurable
    @Configurable.Comment({
            "Energy it takes to clear a whole tier 1 screen, i.e. to fill it with spaces. Applied per character."
    })
    @Configurable.DecimalRange(min = 0, max = Double.MAX_VALUE)
    public double gpuClearCost = 0.1;

    @Configurable
    @Configurable.Comment({
            "Energy it takes to copy a whole tier 1 screen with the copy command. Applied per character copied."
    })
    @Configurable.DecimalRange(min = 0, max = Double.MAX_VALUE)
    public double gpuCopyCost = 0.25;

    @Configurable
    @Configurable.Comment({
            "Energy a tier 1 screen consumes per tick if every character is lit (not blank). Screens consume energy",
            "relative to how much of them is lit, and their maximum resolution, so higher tiers consume more. Each",
            "block of a multi-block screen consumes this. Screens without enough energy stop showing their text,",
            "but keep it, and show it again once they have energy."
    })
    @Configurable.DecimalRange(min = 0, max = Double.MAX_VALUE)
    public double screenCost = 0.05;
}
