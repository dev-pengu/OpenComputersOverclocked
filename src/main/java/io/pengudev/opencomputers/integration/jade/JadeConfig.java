package io.pengudev.opencomputers.integration.jade;

import io.pengudev.opencomputers.Constants;

import net.minecraft.resources.ResourceLocation;

import java.util.Locale;

/** The ids of the Jade settings and their text. No Jade classes, so datagen can read it without Jade present. */
public final class JadeConfig {

    private JadeConfig() {}

    public static final ResourceLocation BLOCK_INFO = Constants.resource("block_info");
    public static final ResourceLocation ADDRESS = Constants.resource("address");
    public static final ResourceLocation ENERGY = Constants.resource("energy");
    public static final ResourceLocation COMPONENT_NAME = Constants.resource("component_name");

    /** The names of the settings in Jade's config screen. */
    public static final String[][] ENGLISH = {
            { key(BLOCK_INFO), "OpenComputers" },
            { key(ADDRESS), "Address" },
            { key(ENERGY), "Stored Energy" },
            { key(COMPONENT_NAME), "Component Name" },
    };

    private static String key(ResourceLocation id) {
        return String.format(Locale.ROOT, "config.jade.plugin_%s.%s", id.getNamespace(), id.getPath());
    }
}
