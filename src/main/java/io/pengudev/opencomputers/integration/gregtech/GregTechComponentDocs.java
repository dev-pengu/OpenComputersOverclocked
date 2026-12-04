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
                .example(
                        "local machine = require(\"component\").gt_machine\n" +
                                "if machine.isActive() then\n" +
                                "  print((\"Working: %d / %d ticks\"):format(machine.getProgress(), machine.getMaxProgress()))\n" +
                                "end\n" +
                                "-- Stop after the current recipe.\n" +
                                "machine.setSuspendAfterFinish(true)")
                .guide("extensions/adapter"));
        add("gregtech", "gt_energycontainer", doc -> doc.from(DriverEnergyContainer.Environment.class)
                .obtain(ADAPTER + "a GregTech machine, cable or battery buffer storing EU.")
                .summary("The EU a GregTech block stores: its amount, capacity, voltages, amperages and flow." +
                        COMBINED)
                .example(
                        "local energy = require(\"component\").gt_energycontainer\n" +
                                "print((\"%d / %d EU\"):format(energy.getStoredEU(), energy.getEUCapacity()))\n" +
                                "print((\"In %d, out %d EU/t on average\"):format(energy.getAverageElectricInput(),\n" +
                                "  energy.getAverageElectricOutput()))")
                .guide("extensions/adapter"));
        add("gregtech", "gt_energyinfo", doc -> doc.from(DriverEnergyInfo.Environment.class)
                .obtain(ADAPTER + "a GregTech block reporting energy, such as a power substation.")
                .summary("The energy a GregTech block reports: stored, capacity, and flow per second." + COMBINED)
                .example(
                        "local info = require(\"component\").gt_energyinfo\n" +
                                "print((\"%.0f / %.0f EU\"):format(info.getEnergyStored(), info.getEnergyCapacity()))\n" +
                                "print((\"Net %d EU/s\"):format(info.getInputPerSec() - info.getOutputPerSec()))")
                .guide("extensions/adapter"));
        add("gregtech", "gt_turbine", doc -> doc.from(DriverTurbine.Environment.class)
                .obtain(ADAPTER + "a GregTech large turbine's controller.")
                .summary("A large turbine: its rotor, speed, efficiency and production." + COMBINED)
                .example(
                        "local turbine = require(\"component\").gt_turbine\n" +
                                "if not turbine.hasRotor() then\n" +
                                "  print(\"No rotor\")\n" +
                                "else\n" +
                                "  print((\"%d / %d EU/t, rotor at %d%%\"):format(turbine.getCurrentProduction(),\n" +
                                "    turbine.getOverclockVoltage(), turbine.getRotorDurabilityPercent()))\n" +
                                "end")
                .guide("extensions/adapter"));
    }
}
