package io.pengudev.opencomputers.integration.gregtech;

import static io.pengudev.opencomputers.common.apidoc.ComponentDocs.add;
import static io.pengudev.opencomputers.common.apidoc.ComponentDocs.group;
import static io.pengudev.opencomputers.common.apidoc.ComponentDocs.icon;

/**
 * Docs of the components adapters make of GregTech's machines. A machine shows up as one component combining what
 * it can do, named after the most specific part.
 */
final class GregTechComponentDocs {

    private static final String ADAPTER = "Place an $(l:extensions/adapter)adapter$(/l) next to ";
    private static final String COMBINED = " A machine doing several of these is one component with all their " +
            "methods, named after the most specific.";

    private GregTechComponentDocs() {}

    static void register() {
        group("gregtech", "GregTech", icon("gtceu:lv_machine_hull"));
        add("gregtech", "gt_machine", doc -> doc.from("Workable", DriverWorkable.Environment.class)
                .from("Controllable", DriverControllable.Environment.class)
                .obtain(ADAPTER + "a GregTech machine.")
                .summary("A GregTech machine: its progress, whether it's active, and turning it on and off." +
                        COMBINED)
                .guide("extensions/adapter"));
        add("gregtech", "gt_energycontainer", doc -> doc.from(DriverEnergyContainer.Environment.class)
                .obtain(ADAPTER + "a GregTech machine, cable or battery buffer storing EU.")
                .summary("The EU a GregTech block stores: its amount, capacity, voltages, amperages and flow." +
                        COMBINED)
                .guide("extensions/adapter"));
        add("gregtech", "gt_energyinfo", doc -> doc.from(DriverEnergyInfo.Environment.class)
                .obtain(ADAPTER + "a GregTech block reporting energy, such as a power substation.")
                .summary("The energy a GregTech block reports: stored, capacity, and flow per second." + COMBINED)
                .guide("extensions/adapter"));
        add("gregtech", "gt_turbine", doc -> doc.from(DriverTurbine.Environment.class)
                .obtain(ADAPTER + "a GregTech large turbine's controller.")
                .summary("A large turbine: its rotor, speed, efficiency and production." + COMBINED)
                .guide("extensions/adapter"));
    }
}
