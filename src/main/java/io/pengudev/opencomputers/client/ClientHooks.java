package io.pengudev.opencomputers.client;

import net.minecraft.client.Minecraft;

/**
 * Client state needed by common code. Only call this on the physical client: loading this class on a dedicated
 * server fails.
 */
public final class ClientHooks {

    private ClientHooks() {}

    /** Whether the single player game is paused, in which case machines pause too. */
    public static boolean isGamePaused() {
        return Minecraft.getInstance().isPaused();
    }
}
