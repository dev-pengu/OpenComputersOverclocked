package io.pengudev.opencomputers.integration.railcraft;

import io.pengudev.opencomputers.Constants.ErrorMessage;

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
                .fails(null, ErrorMessage.BOILER_NOT_FORMED,
                        "the boiler isn't a complete multiblock; only isFormed works then.")
                .example(
                        "local boiler = require(\"component\").boiler_firebox\n" +
                                "if boiler.isFormed() then\n" +
                                "  print((\"%.0f / %.0f degrees\"):format(boiler.getTemperature(), boiler.getMaxHeat()))\n" +
                                "  if not boiler.hasFuel() then\n" +
                                "    print(\"Out of fuel!\")\n" +
                                "  end\n" +
                                "end")
                .guide("extensions/adapter"));
        add("railcraft", "steam_turbine", doc -> doc.from(DriverSteamTurbine.Environment.class)
                .obtain(ADAPTER + "a steam turbine.")
                .summary("A steam turbine: whether it's formed, its output, and its rotor's state.")
                .fails(null, ErrorMessage.TURBINE_NOT_FORMED,
                        "the turbine isn't a complete multiblock; only isFormed works then.")
                .example(
                        "local turbine = require(\"component\").steam_turbine\n" +
                                "if turbine.isFormed() then\n" +
                                "  print(\"Output: \" .. turbine.getTurbineOutput())\n" +
                                "  if turbine.needsMaintenance() then\n" +
                                "    print(\"Rotor at \" .. turbine.getTurbineRotorStatus() .. \"%, replace it\")\n" +
                                "  end\n" +
                                "end")
                .guide("extensions/adapter"));
        add("railcraft", "world_spike", doc -> doc.from(DriverWorldSpike.Environment.class)
                .obtain(ADAPTER + "a world spike.")
                .summary("A world spike, which keeps chunks loaded: its type and who placed it.")
                .example(
                        "local spike = require(\"component\").world_spike\n" +
                                "print(spike.getType() .. \" world spike placed by \" .. (spike.getOwner() or \"someone unknown\"))")
                .guide("extensions/adapter"));
    }
}
