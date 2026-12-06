package io.pengudev.opencomputers.api.internal;

import io.pengudev.opencomputers.api.OpenComputersAPI;

import org.jetbrains.annotations.ApiStatus;

/**
 * Holds the implementation of {@link OpenComputersAPI}, which Open Computers installs during its mod constructor.
 * Addons use {@link OpenComputersAPI#get()} instead.
 */
@ApiStatus.Internal
public final class OpenComputersAPIHolder {

    private static volatile OpenComputersAPI instance;

    private OpenComputersAPIHolder() {}

    public static OpenComputersAPI get() {
        OpenComputersAPI api = instance;
        if (api == null) {
            throw new IllegalStateException("The Open Computers API was accessed before Open Computers was constructed. " +
                    "Declare a dependency on '" + OpenComputersAPI.MOD_ID + "' with ordering=\"AFTER\" in your mods.toml.");
        }
        return api;
    }

    public static synchronized void install(OpenComputersAPI api) {
        if (instance != null) {
            throw new IllegalStateException("The Open Computers API is already installed");
        }
        instance = api;
    }
}
