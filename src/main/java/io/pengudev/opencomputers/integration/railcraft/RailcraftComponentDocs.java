package io.pengudev.opencomputers.integration.railcraft;

import static io.pengudev.opencomputers.common.apidoc.ComponentDocs.add;
import static io.pengudev.opencomputers.common.apidoc.ComponentDocs.group;
import static io.pengudev.opencomputers.common.apidoc.ComponentDocs.icon;

/** Docs of the components adapters make of Railcraft's blocks. */
final class RailcraftComponentDocs {

    private static final String ADAPTER = "Place an $(l:extensions/adapter)adapter$(/l) next to ";

    private RailcraftComponentDocs() {}

    static void register() {
        group("railcraft", "Railcraft", icon("railcraft:steam_turbine"));
        add("railcraft", "boiler_firebox", doc -> doc.from(DriverSteamBoiler.Environment.class)
                .obtain(ADAPTER + "a steam boiler's firebox.")
                .summary("A steam boiler, through its firebox: whether it's formed and burning, its fuel and its " +
                        "temperature.")
                .guide("extensions/adapter"));
        add("railcraft", "steam_turbine", doc -> doc.from(DriverSteamTurbine.Environment.class)
                .obtain(ADAPTER + "a steam turbine.")
                .summary("A steam turbine: whether it's formed, its output, and its rotor's state.")
                .guide("extensions/adapter"));
        add("railcraft", "world_spike", doc -> doc.from(DriverWorldSpike.Environment.class)
                .obtain(ADAPTER + "a world spike.")
                .summary("A world spike, which keeps chunks loaded: its type and who placed it.")
                .guide("extensions/adapter"));
    }
}
