package io.pengudev.opencomputers.integration.bloodmagic;

import static io.pengudev.opencomputers.common.apidoc.ComponentDocs.add;
import static io.pengudev.opencomputers.common.apidoc.ComponentDocs.group;
import static io.pengudev.opencomputers.common.apidoc.ComponentDocs.icon;

/** Docs of the components adapters make of Blood Magic's blocks. */
final class BloodMagicComponentDocs {

    private static final String ADAPTER = "Place an $(l:extensions/adapter)adapter$(/l) next to ";

    private BloodMagicComponentDocs() {}

    static void register() {
        group("bloodmagic", "Blood Magic", icon("bloodmagic:altar"));
        add("bloodmagic", "blood_altar", doc -> doc.from(DriverBloodAltar.Environment.class)
                .obtain(ADAPTER + "a blood altar.")
                .summary("A blood altar: its blood, tier, crafting progress, the multipliers its runes give, and " +
                        "charging.")
                .guide("extensions/adapter"));
        add("bloodmagic", "master_ritual_stone", doc -> doc.from(DriverMasterRitualStone.Environment.class)
                .obtain(ADAPTER + "a master ritual stone.")
                .summary("A master ritual stone: its owner and their life essence, and the ritual running, its " +
                        "cooldown and running time.")
                .guide("extensions/adapter"));
    }
}
