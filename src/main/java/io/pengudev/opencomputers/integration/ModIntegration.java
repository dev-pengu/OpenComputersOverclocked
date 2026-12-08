package io.pengudev.opencomputers.integration;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.IntegrationConfig;
import io.pengudev.opencomputers.integration.adastra.ModAdAstra;
import io.pengudev.opencomputers.integration.agricraft.ModAgriCraft;
import io.pengudev.opencomputers.integration.appeng.ModAppEng;
import io.pengudev.opencomputers.integration.bloodmagic.ModBloodMagic;
import io.pengudev.opencomputers.integration.cofh.ModCoFH;
import io.pengudev.opencomputers.integration.computercraft.ModComputerCraft;
import io.pengudev.opencomputers.integration.create.ModCreate;
import io.pengudev.opencomputers.integration.enderstorage.ModEnderStorage;
import io.pengudev.opencomputers.integration.extendedae.ModExtendedAE;
import io.pengudev.opencomputers.integration.forestry.ModForestry;
import io.pengudev.opencomputers.integration.gregtech.ModGregTech;
import io.pengudev.opencomputers.integration.mekanism.ModMekanism;
import io.pengudev.opencomputers.integration.morered.ModMoreRed;
import io.pengudev.opencomputers.integration.powah.PowahIntegration;
import io.pengudev.opencomputers.integration.projectred.ModProjectRed;
import io.pengudev.opencomputers.integration.railcraft.ModRailcraft;
import io.pengudev.opencomputers.integration.tconstruct.ModTinkersConstruct;
import io.pengudev.opencomputers.integration.tis3d.ModTIS3D;
import io.pengudev.opencomputers.integration.vanilla.ModVanilla;
import io.pengudev.opencomputers.integration.wirelessredstone.ModWirelessRedstone;
import io.pengudev.opencomputers.server.driver.DriverRegistry;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;

import lombok.Getter;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.function.Supplier;

@Getter
// Content suppliers must stay lambdas, never method references: a method reference resolves its target class when
// this enum initializes, and the Mod* classes link against their optional mod, so a missing mod would crash load.
@SuppressWarnings("Convert2MethodRef")
public enum ModIntegration {

    AE2("ae2", () -> ModAppEng.instance()),
    EMI("emi"),
    JEI("jei"),
    REI("roughlyenoughitems"),
    TOP("theoneprobe"),
    JADE("jade"),
    POWAH("powah", false, null, () -> PowahIntegration.instance()),
    COMPUTERCRAFT("computercraft", () -> ModComputerCraft.instance()),
    MORERED("morered", () -> ModMoreRed.instance()),
    WIRELESSREDSTONE("wirelessredstone", () -> ModWirelessRedstone.instance()),
    CREATE("create", () -> ModCreate.instance()),
    EXTENDEDAE("expatternprovider", true, ModIntegration.AE2::isEnabled, () -> ModExtendedAE.instance()),
    GTCEU("gtceu", () -> ModGregTech.instance()),
    FORESTRY("forestry", () -> ModForestry.instance()),
    ENDERSTORAGE("enderstorage", () -> ModEnderStorage.instance()),
    ADASTRA("ad_astra", () -> ModAdAstra.instance()),
    MEKANISM("mekanism", () -> ModMekanism.instance()),
    AGRICRAFT("agricraft", () -> ModAgriCraft.instance()),
    COFH("cofh_core", () -> ModCoFH.instance()),
    TCONSTRUCT("tconstruct", () -> ModTinkersConstruct.instance()),
    BLOODMAGIC("bloodmagic", () -> ModBloodMagic.instance()),
    PROJECTRED("projectred_core", () -> ModProjectRed.instance()),
    RAILCRAFT("railcraft", () -> ModRailcraft.instance()),
    TIS3D("tis3d", () -> ModTIS3D.instance()),
    VANILLA("minecraft", false, null, () -> ModVanilla.instance());

    private final String modId;
    @Nullable
    private final String manualFlag;
    private final Supplier<Boolean> additionalEnablementChecks;
    @Nullable
    private final LazyInitializer<ContentIntegration<? extends ContentIntegration<?>>> integration;

    /** A display-only integration, always on while the mod is loaded. */
    ModIntegration(String modId) {
        this(modId, false, null, null);
    }

    /** A configurable content integration. */
    ModIntegration(String modId, Supplier<ContentIntegration<? extends ContentIntegration<?>>> contentIntegration) {
        this(modId, true, null, contentIntegration);
    }

    ModIntegration(String modId, boolean configurable, @Nullable Supplier<Boolean> additionalEnablementChecks,
                   @Nullable Supplier<ContentIntegration<? extends ContentIntegration<?>>> contentIntegration) {
        this.modId = modId;
        this.manualFlag = configurable ? manualFlag(modId) : null;
        this.additionalEnablementChecks = additionalEnablementChecks == null ? () -> true : additionalEnablementChecks;
        this.integration = contentIntegration == null ? null : new LazyInitializer<>(contentIntegration);
    }

    public boolean isLoaded() {
        return ModList.get().isLoaded(modId);
    }

    public boolean isEnabled() {
        return isLoaded() && ConfigModules.get(IntegrationConfig.class).isEnabled(this) &&
                additionalEnablementChecks.get();
    }

    public void registerIfEnabled(DriverRegistry registry) {
        if (isEnabled() && integration != null) {
            integration.get().registerDrivers(registry);
        }
    }

    public void registerIfEnabled(IEventBus modBus, IEventBus forgeBus) {
        if (isEnabled() && integration != null) {
            integration.get().registerEvents(modBus, forgeBus);
        }
    }

    public static void registerAll(DriverRegistry registry) {
        Arrays.stream(values())
                .forEach(integration -> integration.registerIfEnabled(registry));
    }

    public static void registerAll(IEventBus modBus, IEventBus forgeBus) {
        Arrays.stream(values())
                .forEach(integration -> integration.registerIfEnabled(modBus, forgeBus));
    }

    private static String manualFlag(String modId) {
        return Constants.MOD_ID + "_integration_" + modId;
    }
}
