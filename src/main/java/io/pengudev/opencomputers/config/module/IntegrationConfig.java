package io.pengudev.opencomputers.config.module;

import io.pengudev.opencomputers.Constants;

import dev.toma.configuration.config.Config;
import dev.toma.configuration.config.Configurable;

@Config(
        id = Constants.MOD_ID + "_integration",
        group = Constants.MOD_ID,
        filename = Constants.MOD_ID + "/integration")
public class IntegrationConfig {

    @Configurable
    @Configurable.Comment({
            "The name of the fake player used by OpenComputers, e.g. for the debug card's commands, and for",
            "permission checks of other mods."
    })
    public String fakePlayerName = "[OpenComputers]";

    @Configurable
    @Configurable.Comment("The UUID of the fake player used by OpenComputers.")
    public String fakePlayerUuid = "7e506b5d-2ccb-4ac4-a249-5624925b0c67";

    public com.mojang.authlib.GameProfile fakePlayerProfile() {
        java.util.UUID uuid;
        try {
            uuid = java.util.UUID.fromString(fakePlayerUuid);
        } catch (IllegalArgumentException e) {
            uuid = java.util.UUID.fromString("7e506b5d-2ccb-4ac4-a249-5624925b0c67");
        }
        return new com.mojang.authlib.GameProfile(uuid, fakePlayerName);
    }
}
