package io.pengudev.opencomputers;

import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.IntegrationConfig;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.ModList;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class Constants {

    public static final String MOD_ID = "open_computers_rebooted";
    public static final String MOD_NAME = "Open Computers: Rebooted";

    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class DeviceInfo {

        public static final String DEFAULT_VENDOR = "MightyPirates GmbH & Co. KG";
        public static final String SCUMMTECH = "Scummtech, Inc.";
    }

    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class Integrations {

        public static final String AE2 = "ae2";
        public static final String TOP = "theoneprobe";
        public static final String EMI = "emi";
        public static final String REI = "roughlyenoughitems";
        public static final String PATCHOULI = "patchouli";
        public static final String COMPUTERCRAFT = "computercraft";
        public static final String JEI = "jei";
        public static final String JADE = "jade";
        public static final String POWAH = "powah";
        /** The Patchouli flag of manual pages only shown with the CC: Tweaked integration enabled. */
        public static final String CC_MANUAL_FLAG = manualFlag(COMPUTERCRAFT);

        /**
         * Whether the mod is installed.
         */
        public static boolean isModLoaded(String modId) {
            return ModList.get().isLoaded(modId);
        }

        /**
         * Whether to integrate with the mod: it's installed and its integration isn't turned off in the config (see
         * {@link IntegrationConfig#isEnabled}). Integrations with an option (like CC: Tweaked's) check this before
         * doing anything.
         */
        public static boolean isEnabled(String modId) {
            return isModLoaded(modId) && ConfigModules.get(IntegrationConfig.class).isEnabled(modId);
        }

        /** The Patchouli config flag that's set while the integration is enabled, for manual pages about it. */
        public static String manualFlag(String modId) {
            return MOD_ID + "_integration_" + modId;
        }
    }

    public static ResourceLocation resource(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public static ResourceLocation resource(String modId, String path) {
        return ResourceLocation.fromNamespaceAndPath(modId, path);
    }

    public static ResourceLocation parseResource(String resourceLocation) {
        return ResourceLocation.parse(resourceLocation);
    }
}
