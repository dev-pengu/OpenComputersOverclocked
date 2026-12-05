package io.pengudev.opencomputers.api;

import io.pengudev.opencomputers.api.internal.OpenComputersAPIHolder;
import io.pengudev.opencomputers.api.module.*;

import org.jetbrains.annotations.ApiStatus;

import java.util.Map;

/**
 * Entry point of the OpenComputers: Overclocked addon API.
 * <p>
 * Get the instance with {@link #get()}. It's available from the moment Open Computers' mod constructor runs, so
 * addons should declare a dependency on {@value #MOD_ID} with {@code ordering="AFTER"} in their mods.toml.
 * <p>
 * Everything in the {@code io.pengudev.opencomputers.api} package is public API. Anything in
 * {@code io.pengudev.opencomputers.api.internal} or marked {@link ApiStatus.Internal} is not, and may change at any
 * time.
 */
@ApiStatus.NonExtendable
public interface OpenComputersAPI {

    /** Mod id of OpenComputers: Overclocked. */
    String MOD_ID = "oc_overclocked";

    /**
     * Returns the API instance.
     *
     * @throws IllegalStateException if Open Computers hasn't been constructed yet (or isn't installed)
     */
    static OpenComputersAPI get() {
        return OpenComputersAPIHolder.get();
    }

    /** Version of the installed Open Computers mod, e.g. {@code "1.0.0"}. */
    String getModVersion();

    /**
     * Get a loaded config module by module class
     * 
     * @param configModule The type of module to fetch
     * @return the loaded config module
     */
    <T> T configModule(Class<T> configModule);

    /**
     * Fetches the entire loaded config map keyed by module class.
     * 
     * @return The loaded config map keyed by module class.
     */
    Map<Class<?>, Object> config();

    // ----------------------------------------------------------------------- //
    // API Modules
    // ----------------------------------------------------------------------- //

    DriverAPI driver();

    FileSystemAPI fileSystem();

    ItemAPI items();

    MachineAPI machine();

    ManualAPI manual();

    NanomachinesAPI nanomachines();

    NetworkAPI network();
}
