package io.pengudev.opencomputers.server.component.gpu;

/**
 * Implemented by screens that want to know when video memory was copied onto them ({@code bitblt}), e.g. to send
 * the changed area to clients. Screens don't keep copies of graphics cards' buffers: clients only ever get the
 * result of a copy.
 */
public interface VideoRamRasterizer {

    /** Called after a graphics card's buffer was copied onto the screen. Positions are zero-based. */
    void onVideoRamCopied(int col, int row, int w, int h);
}
