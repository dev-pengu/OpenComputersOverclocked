package io.pengudev.opencomputers.api.network;

/**
 * Implemented by ComputerCraft peripherals (or the block entities offering them) that shouldn't be accessible from
 * OpenComputers through adapters, e.g. because they only work with CC's Lua. Checked before the
 * {@code peripheralBlacklist} config option.
 */
public interface BlacklistedPeripheral {

    /** Whether to keep it from being used by adapters right now. */
    boolean isPeripheralBlacklisted();
}
