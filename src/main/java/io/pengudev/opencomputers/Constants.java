package io.pengudev.opencomputers;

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
        /** The Patchouli flag of manual pages only shown with CC: Tweaked installed. */
        public static final String CC_MANUAL_FLAG = "mod:" + COMPUTERCRAFT;

        public static boolean isModLoaded(String modId) {
            return ModList.get().isLoaded(modId);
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
