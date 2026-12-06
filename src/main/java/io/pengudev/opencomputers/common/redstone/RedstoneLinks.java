package io.pengudev.opencomputers.common.redstone;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;

import org.jetbrains.annotations.Nullable;

/**
 * Redstone links from another mod (Create's): analog signals in [0, 15] on frequencies made of two items, between
 * endpoints in range of each other, per dimension. With no {@link System}, tier two redstone cards have no link
 * methods. All calls are on the server thread.
 */
public final class RedstoneLinks {

    private static volatile @Nullable System system;

    private RedstoneLinks() {}

    public static void setSystem(System value) {
        system = value;
    }

    public static @Nullable System system() {
        return system;
    }

    public static boolean isAvailable() {
        return system != null;
    }

    public interface Endpoint {

        Item first();

        Item second();

        int output();

        BlockPos position();

        boolean isAlive();
    }

    public interface System {

        void join(Endpoint endpoint, ServerLevel level);

        void leave(Endpoint endpoint);

        void outputChanged(Endpoint endpoint);

        int input(Endpoint endpoint);
    }
}
