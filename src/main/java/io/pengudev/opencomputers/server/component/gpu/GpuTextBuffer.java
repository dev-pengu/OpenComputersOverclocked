package io.pengudev.opencomputers.server.component.gpu;

import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.util.TextBufferData;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

import org.jetbrains.annotations.Nullable;

/**
 * A buffer in a graphics card's video memory. It's a text buffer programs can draw to like a screen, and then
 * {@code bitblt} to the screen. It's not in the network, so it has no node.
 */
public final class GpuTextBuffer implements TextBufferProxy {

    private final String owner;
    private final int id;
    private final TextBufferData data;

    /** Whether it changed since screens last got it, which makes copying it to a screen more expensive. */
    private boolean dirty = true;

    /**
     * @param owner the address of the graphics card
     * @param id    the index of the buffer on the graphics card, starting at 1
     */
    public GpuTextBuffer(String owner, int id, TextBufferData data) {
        this.owner = owner;
        this.id = id;
        this.data = data;
    }

    public String owner() {
        return owner;
    }

    public int id() {
        return id;
    }

    @Override
    public TextBufferData data() {
        return data;
    }

    public boolean isDirty() {
        return dirty;
    }

    public void setDirty(boolean value) {
        dirty = value;
    }

    @Override
    public void onBufferSet(int col, int row, String s, boolean vertical) {
        dirty = true;
    }

    @Override
    public void onBufferColorChange() {
        dirty = true;
    }

    @Override
    public void onBufferCopy(int col, int row, int w, int h, int tx, int ty) {
        dirty = true;
    }

    @Override
    public void onBufferFill(int col, int row, int w, int h, int c) {
        dirty = true;
    }

    @Override
    public void onBufferPaletteChange(int index) {
        dirty = true;
    }

    // ----------------------------------------------------------------------- //

    /**
     * Copies an area from one buffer to another, clipped to both. Positions are one-based. At least one of the
     * buffers must be video memory, and the other must hold its data in a {@link TextBufferData}.
     */
    public static void bitblt(TextBufferProxy dst, int col, int row, int w, int h, TextBufferProxy src, int fromCol,
                              int fromRow) {
        int dstX = col - 1;
        int dstY = row - 1;
        int srcX = fromCol - 1;
        int srcY = fromRow - 1;
        int width = w;
        int height = h;

        if (dstX < 0) {
            width += dstX;
            srcX -= dstX;
            dstX = 0;
        }
        if (dstY < 0) {
            height += dstY;
            srcY -= dstY;
            dstY = 0;
        }
        if (srcX < 0) {
            width += srcX;
            dstX -= srcX;
            srcX = 0;
        }
        if (srcY < 0) {
            height += srcY;
            dstY -= srcY;
            srcY = 0;
        }
        width -= Math.max(0, dstX + width - dst.getWidth());
        width -= Math.max(0, srcX + width - src.getWidth());
        height -= Math.max(0, dstY + height - dst.getHeight());
        height -= Math.max(0, srcY + height - src.getHeight());
        if (width <= 0 || height <= 0) {
            return;
        }

        if (dst instanceof GpuTextBuffer ram) {
            if (ram.data.rawCopy(dstX + 1, dstY + 1, width, height, src.data(), srcX + 1, srcY + 1)) {
                ram.dirty = true;
            }
        } else if (src instanceof GpuTextBuffer ram) {
            if (dst.data().rawCopy(dstX + 1, dstY + 1, width, height, ram.data, srcX + 1, srcY + 1) &&
                    dst instanceof VideoRamRasterizer screen) {
                screen.addBuffer(ram);
                screen.onBufferBitBlt(dstX + 1, dstY + 1, width, height, ram, srcX + 1, srcY + 1);
            }
        } else {
            throw new UnsupportedOperationException("Source buffer does not support bitblt operations to a screen");
        }
    }

    // ----------------------------------------------------------------------- //
    // Video memory is just data: no power, input, rendering or network.

    @Override
    public @Nullable Node node() {
        return null;
    }

    @Override
    public void load(CompoundTag nbt) {
        // Initially dirty, since other devices don't know about it yet.
        data.load(nbt);
        dirty = true;
    }

    @Override
    public void save(CompoundTag nbt) {
        data.save(nbt);
    }

    @Override
    public void setEnergyCostPerTick(double value) {}

    @Override
    public double getEnergyCostPerTick() {
        return 0;
    }

    @Override
    public void setPowerState(boolean value) {}

    @Override
    public boolean getPowerState() {
        return false;
    }

    @Override
    public void setMaximumResolution(int width, int height) {}

    @Override
    public int getMaximumWidth() {
        return data.width();
    }

    @Override
    public int getMaximumHeight() {
        return data.height();
    }

    @Override
    public void setAspectRatio(double width, double height) {}

    @Override
    public double getAspectRatio() {
        return 1;
    }

    @Override
    public boolean setResolution(int width, int height) {
        return false;
    }

    @Override
    public boolean setViewport(int width, int height) {
        return false;
    }

    @Override
    public int getViewportWidth() {
        return data.width();
    }

    @Override
    public int getViewportHeight() {
        return data.height();
    }

    @Override
    public void setMaximumColorDepth(ColorDepth depth) {}

    @Override
    public ColorDepth getMaximumColorDepth() {
        return data.format().depth();
    }

    @Override
    public boolean renderText() {
        return false;
    }

    @Override
    public int renderWidth() {
        return 0;
    }

    @Override
    public int renderHeight() {
        return 0;
    }

    @Override
    public void setRenderingEnabled(boolean enabled) {}

    @Override
    public boolean isRenderingEnabled() {
        return false;
    }

    @Override
    public void keyDown(char character, int code, Player player) {}

    @Override
    public void keyUp(char character, int code, Player player) {}

    @Override
    public void clipboard(String value, Player player) {}

    @Override
    public void mouseDown(double x, double y, int button, Player player) {}

    @Override
    public void mouseDrag(double x, double y, int button, Player player) {}

    @Override
    public void mouseUp(double x, double y, int button, Player player) {}

    @Override
    public void mouseScroll(double x, double y, int delta, Player player) {}

    @Override
    public boolean canUpdate() {
        return false;
    }

    @Override
    public void update() {}

    @Override
    public void onConnect(Node node) {}

    @Override
    public void onDisconnect(Node node) {}

    @Override
    public void onMessage(Message message) {}
}
