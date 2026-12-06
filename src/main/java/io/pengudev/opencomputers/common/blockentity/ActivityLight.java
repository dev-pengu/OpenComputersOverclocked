package io.pengudev.opencomputers.common.blockentity;

/** Block entities with lights that flash on activity, like transposers and relays, told by the server. */
public interface ActivityLight {

    /** On the client: the activity happened now. */
    void onActivity();
}
