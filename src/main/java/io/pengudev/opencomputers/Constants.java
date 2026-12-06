package io.pengudev.opencomputers;

import net.minecraft.resources.ResourceLocation;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class Constants {

    public static final String MOD_ID = "oc_overclocked";
    public static final String MOD_NAME = "OpenComputers: Overclocked";

    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class DeviceInfo {

        public static final String DEFAULT_VENDOR = "MightyPirates GmbH & Co. KG";
        public static final String SCUMMTECH = "Scummtech, Inc.";
    }

    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class Model {

        public static final float TRIM_OFFSET = 0.005f;
        public static final float RECESS_DEPTH = 1;
        /** The recessed glass plate on the case's front, in texture pixels (see {@link #recessedCube}). */
        public static final int[] CASE_FRONT_RECESS = { 2, 2, 14, 12 };
        public static final float KEY_HEIGHT = 0.5f;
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
