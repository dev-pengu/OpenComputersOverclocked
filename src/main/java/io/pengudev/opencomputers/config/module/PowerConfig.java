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
    @Configurable.Comment({
            "The amount of energy a computer consumes per tick while running."
    })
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
}
