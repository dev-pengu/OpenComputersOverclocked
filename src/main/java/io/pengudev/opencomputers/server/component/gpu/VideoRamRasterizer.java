package io.pengudev.opencomputers.server.component.gpu;

import net.minecraft.nbt.CompoundTag;

/**
 * Implemented by screens that know about video memory: graphics cards tell them about their buffers, so screens
 * can keep copies (e.g. for clients to render {@code bitblt}s without the whole screen being resent).
 * <p>
 * TODO Implement in the screen's text buffer once screens are ported, like the original's VideoRamRasterizer.
 */
public interface VideoRamRasterizer {

    /** Adds or updates the buffer. Returns true if the screen already had it. */
    boolean addBuffer(GpuTextBuffer buffer);

    /** Removes a buffer of the graphics card with the address. Returns true if the screen had it. */
    boolean removeBuffer(String owner, int id);

    /** Removes all buffers of all graphics cards. Returns the number of buffers removed. */
    int removeAllBuffers();

    /** Loads a buffer of the graphics card with the address. Returns true if the screen already had it. */
    boolean loadBuffer(String owner, int id, CompoundTag nbt);

    /** Called after a buffer was copied to the screen. Positions are one-based. */
    void onBufferBitBlt(int col, int row, int w, int h, GpuTextBuffer buffer, int fromCol, int fromRow);
}
