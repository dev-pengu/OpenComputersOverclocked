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
            "The most shapes a state of a 3D print may have. This is per state (off and on), so a print may have",
            "this many shapes in each, as only one state is ever visible at a time."
    })
    @Configurable.Range(min = 1, max = 256)
    public int maxShapes = 24;

    @Configurable
    @Configurable.Comment({
            "How much of the chamelium used for a print is refunded when it's put into a printer's material slot.",
            "This multiplies the original cost: 1 is a full refund, 0 stops prints being recycled."
    })
    @Configurable.DecimalRange(min = 0, max = 1)
    public double recycleRate = 0.75;

    @Configurable
    @Configurable.Comment({
            "The highest light level a print can be printed with. Like a redstone torch by default, since the",
            "material prints are made of has redstone, but no glowstone, in it. Crafting prints with glowstone",
            "raises it further, up to 15."
    })
    @Configurable.Range(min = 0, max = 15)
    public int maxBaseLightLevel = 8;

    @Configurable
    @Configurable.Comment("The extra chamelium a print with a custom redstone output strength (1 to 14) costs.")
    @Configurable.Range(min = 0, max = 100000)
    public int customRedstoneCost = 300;

    @Configurable
    @Configurable.Comment("How much a printer's material buffer fills from one chamelium.")
    @Configurable.Range(min = 1, max = 256000)
    public int materialValue = 2000;

    @Configurable
    @Configurable.Comment({
            "How much a printer's ink buffer fills from one ink cartridge. A single dye adds a tenth of this."
    })
    @Configurable.Range(min = 1, max = 100000)
    public int inkValue = 50000;

    @Configurable
    @Configurable.Comment({
            "By what factor the chamelium cost of a print goes up when one or both of its states don't collide",
            "(entities can move through them)."
    })
    @Configurable.DecimalRange(min = 1, max = 100)
    public double noclipMultiplier = 2;

    @Configurable
    @Configurable.Comment("The energy needed to print one model.")
    @Configurable.DecimalRange(min = 0, max = 1000000)
    public double printCost = 100;

    @Configurable
    @Configurable.Comment("The energy a printer puts into a print per tick. This sets how fast prints are made.")
    @Configurable.DecimalRange(min = 1, max = 1000000)
    public double printerTickAmount = 1;

    @Configurable
    @Configurable.Comment("The most energy per tick a printer takes as RF from other mods.")
    @Configurable.DecimalRange(min = 0, max = 1000000)
    public double printerRate = 100;
}
