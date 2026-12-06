package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.server.component.gpu.TextBufferProxy;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.util.PackedColor;
import io.pengudev.opencomputers.util.TextBufferData;

import net.minecraft.world.entity.player.Player;

/** A minimal screen for graphics card tests: a text buffer component without rendering or input. */
final class TestScreen extends ManagedEnvironment implements TextBufferProxy {

    final TextBufferData data;
    private int maxWidth;
    private int maxHeight;
    private ColorDepth maxDepth;
    private int viewportWidth;
    private int viewportHeight;

    TestScreen(int maxWidth, int maxHeight, ColorDepth maxDepth) {
        this.maxWidth = maxWidth;
        this.maxHeight = maxHeight;
        this.maxDepth = maxDepth;
        this.data = new TextBufferData(maxWidth, maxHeight, PackedColor.format(maxDepth));
        this.viewportWidth = maxWidth;
        this.viewportHeight = maxHeight;
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network)
                .withComponent("screen")
                .create());
    }

    @Override
    public TextBufferData data() {
        return data;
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
        return true;
    }

    @Override
    public void setMaximumResolution(int width, int height) {
        maxWidth = width;
        maxHeight = height;
    }

    @Override
    public int getMaximumWidth() {
        return maxWidth;
    }

    @Override
    public int getMaximumHeight() {
        return maxHeight;
    }

    @Override
    public void setAspectRatio(double width, double height) {}

    @Override
    public double getAspectRatio() {
        return 1;
    }

    @Override
    public boolean setResolution(int width, int height) {
        if (width < 1 || height < 1 || width > maxWidth || height > maxHeight) {
            throw new IllegalArgumentException("unsupported resolution");
        }
        viewportWidth = width;
        viewportHeight = height;
        return data.setSize(width, height);
    }

    @Override
    public boolean setViewport(int width, int height) {
        boolean changed = width != viewportWidth || height != viewportHeight;
        viewportWidth = width;
        viewportHeight = height;
        return changed;
    }

    @Override
    public int getViewportWidth() {
        return viewportWidth;
    }

    @Override
    public int getViewportHeight() {
        return viewportHeight;
    }

    @Override
    public void setMaximumColorDepth(ColorDepth depth) {
        maxDepth = depth;
    }

    @Override
    public ColorDepth getMaximumColorDepth() {
        return maxDepth;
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
}
