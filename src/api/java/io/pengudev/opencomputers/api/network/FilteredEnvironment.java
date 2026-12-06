package io.pengudev.opencomputers.api.network;

/**
 * Allows selection of callbacks to be exposed to machines dynamically.
 * <br>
 * <em>Important</em>: while this allows dynamic selection of callbacks, if what the filter method returns changes
 * during the lifetime of the environment, these changes will not be reflected in already connected computers.
 */
public interface FilteredEnvironment {

    /**
     * Whether the callback with the specified name on this environment is enabled.
     *
     * @param name the name of the callback to check for
     * @return whether the callback should be visible or not
     */
    boolean isCallbackEnabled(String name);
}
