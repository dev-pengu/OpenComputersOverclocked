package io.pengudev.opencomputers.integration;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.IntegrationConfig;

import net.minecraftforge.fml.ModList;

import lombok.Getter;
import org.jetbrains.annotations.Nullable;

@Getter
public enum ModIntegration {

    AE2("ae2", true),
    EMI("emi", false),
    JEI("jei", false),
    REI("roughlyenoughitems", false),
    TOP("theoneprobe", false),
    JADE("jade", false),
    POWAH("powah", false),
    COMPUTERCRAFT("computercraft", true),
    MORERED("morered", true),
    WIRELESSREDSTONE("wirelessredstone", true),
    CREATE("create", true),
    EXTENDEDAE("expatternprovider", true),
    GTCEU("gtceu", true),
    FORESTRY("forestry", true),
    ENDERSTORAGE("enderstorage", true),
    ADASTRA("ad_astra", true),
    MEKANISM("mekanism", true),
    AGRICRAFT("agricraft", true),
    COFH("cofh_core", true),
    TCONSTRUCT("tconstruct", true),
    BLOODMAGIC("bloodmagic", true),
    PROJECTRED("projectred_core", true),
    RAILCRAFT("railcraft", true),
    TIS3D("tis3d", true);

    private final String modId;
    @Nullable
    private final String manualFlag;

    ModIntegration(String modId, boolean configurable) {
        this.modId = modId;
        this.manualFlag = configurable ? manualFlag(modId) : null;
    }

    public boolean isLoaded() {
        return ModList.get().isLoaded(modId);
    }

    public boolean isEnabled() {
        return isLoaded() && ConfigModules.get(IntegrationConfig.class).isEnabled(this);
    }

    private static String manualFlag(String modId) {
        return Constants.MOD_ID + "_integration_" + modId;
    }
}
