package io.pengudev.opencomputers.api.network;

import net.minecraft.world.level.Level;

/**
 * To be implemented by hosts of components and generally used to represent the components' location in the world.
 */
public interface EnvironmentHost {
    /**
     * The level the container lives in
     */
    Level level();

    /**
     * The container's X position in the world
     */
    double xPosition();

    /**
     * The container's Y position in the world
     */
    double yPosition();

    /**
     * The container's Z position in the world
     */
    double zPosition();

    /**
     * Marks the container as "changed" so that it knows that it has to be saved again in the next world save
     */
    void markDirty();
}
