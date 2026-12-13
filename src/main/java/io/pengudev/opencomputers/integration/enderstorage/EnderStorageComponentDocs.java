package io.pengudev.opencomputers.integration.enderstorage;

import io.pengudev.opencomputers.Constants.ErrorMessage;

import static io.pengudev.opencomputers.common.apidoc.ComponentDocs.add;
import static io.pengudev.opencomputers.common.apidoc.ComponentDocs.group;
import static io.pengudev.opencomputers.common.apidoc.ComponentDocs.icon;

/** Docs of the components adapters make of EnderStorage's blocks. */
public final class EnderStorageComponentDocs {

    private EnderStorageComponentDocs() {}

    public static void register() {
        group("enderstorage", "EnderStorage", icon("enderstorage:ender_chest"));
        add("enderstorage", "ender_storage", doc -> doc.from(DriverFrequencyOwner.Environment.class)
                .obtain("Place an $(l:extensions/adapter)adapter$(/l) next to an ender chest or ender tank.")
                .summary("An ender chest or tank: read and set its frequency, as a number from 0 to 4095 or as its " +
                        "three colours, and its owner.")
                .raises("setFrequency", ErrorMessage.INVALID_FREQUENCY, "the frequency isn't 0 to 4095.")
                .raises("setFrequencyWithColor", ErrorMessage.INVALID_COLOR, "a colour isn't 0 to 15.")
                .example(
                        "local colors = require(\"colors\")\n" +
                                "local chest = require(\"component\").ender_storage\n" +
                                "chest.setFrequencyWithColor(colors.red, colors.white, colors.blue)\n" +
                                "print(\"Frequency \" .. chest.getFrequency() .. \", owner \" .. chest.getOwner())")
                .guide("extensions/adapter"));
    }
}
