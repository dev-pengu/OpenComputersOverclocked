package io.pengudev.opencomputers.api.manual;

/**
 * Open Computers' groups in the Data Pad's API reference, which addons may put components in too. For an addon's
 * own group, see {@link io.pengudev.opencomputers.api.module.ManualAPI#addComponentGroup}.
 */
public final class ComponentGroups {

    /** Computers and what they run on: the computer, robots, drones, EEPROMs, file systems. */
    public static final String COMPUTERS = "computers";
    /** Screens, graphics, keyboards, redstone, holograms and printers. */
    public static final String IO = "io";
    public static final String CARDS = "cards";
    public static final String UPGRADES = "upgrades";
    /** Blocks that are components themselves. */
    public static final String BLOCKS = "blocks";
    /** Minecraft's blocks, and blocks with inventories, tanks or energy, through adapters. */
    public static final String VANILLA = "vanilla";

    private ComponentGroups() {}
}
