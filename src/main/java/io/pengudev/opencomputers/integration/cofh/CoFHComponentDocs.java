package io.pengudev.opencomputers.integration.cofh;

import io.pengudev.opencomputers.Constants.ErrorMessage;

import static io.pengudev.opencomputers.common.apidoc.ComponentDocs.add;
import static io.pengudev.opencomputers.common.apidoc.ComponentDocs.group;
import static io.pengudev.opencomputers.common.apidoc.ComponentDocs.icon;

/** Docs of the components adapters make of CoFH (Thermal) machines. */
final class CoFHComponentDocs {

    private static final String ADAPTER = "Place an $(l:extensions/adapter)adapter$(/l) next to ";

    private CoFHComponentDocs() {}

    static void register() {
        group("cofh", "Thermal Series", icon("thermal:machine_frame"));
        add("cofh", "redstone_control", doc -> doc.from(DriverRedstoneControl.Environment.class)
                .obtain(ADAPTER + "a Thermal machine or device with redstone control.")
                .summary("A machine's redstone control: whether redstone turns it on or off, the threshold, and the " +
                        "signal it gets.")
                .raises("getControlName", ErrorMessage.INVALID_CONTROL_SETTING, "the setting isn't one of the modes.")
                .raises("setControlSetting", ErrorMessage.INVALID_CONTROL_SETTING,
                        "the setting isn't one of the modes, by number or name.")
                .raises("setControlSetting", ErrorMessage.INVALID_THRESHOLD, "the threshold isn't 0 to 15.")
                .example(
                        "local control = require(\"component\").redstone_control\n" +
                                "print(\"Mode: \" .. control.getControlSettingName())\n" +
                                "-- Run only while there's a redstone signal.\n" +
                                "control.setControlSetting(\"high\")\n" +
                                "print(\"Powered: \" .. tostring(control.isPowered()))")
                .guide("extensions/adapter"));
        add("cofh", "secure_tile", doc -> doc.from(DriverSecureTile.Environment.class)
                .obtain(ADAPTER + "a Thermal block that can be secured.")
                .summary("A secured block: its owner, who may use it, and whether a player can.")
                .fails("canPlayerAccess", ErrorMessage.PLAYER_NOT_ONLINE,
                        "the block is shared with friends or a team, and the player " +
                                "isn't online to check.")
                .example(
                        "local secure = require(\"component\").secure_tile\n" +
                                "print(\"Owner: \" .. secure.getOwnerName() .. \", access: \" .. secure.getAccess())\n" +
                                "print(\"Steve may use it: \" .. tostring(secure.canPlayerAccess(\"Steve\")))")
                .guide("extensions/adapter"));
    }
}
