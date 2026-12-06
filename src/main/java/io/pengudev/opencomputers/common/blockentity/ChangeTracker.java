package io.pengudev.opencomputers.common.blockentity;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Marks a block entity changed from any thread. Components call {@code EnvironmentHost.markDirty()} from computer
 * threads, but vanilla's {@code setChanged()} looks up the chunk, which off the server thread waits for the server
 * thread: a deadlock if that's waiting for the computer. So off the server thread, the change is applied on the
 * block entity's next tick.
 */
final class ChangeTracker {

    private final BlockEntity owner;
    private volatile boolean pending;

    ChangeTracker(BlockEntity owner) {
        this.owner = owner;
    }

    void markChanged() {
        Level level = owner.getLevel();
        MinecraftServer server = level == null ? null : level.getServer();
        if (server != null && server.isSameThread()) {
            owner.setChanged();
        } else {
            pending = true;
        }
    }

    /** Applies a change marked off the server thread. Call this from the server tick. */
    void apply() {
        if (pending) {
            pending = false;
            owner.setChanged();
        }
    }
}
