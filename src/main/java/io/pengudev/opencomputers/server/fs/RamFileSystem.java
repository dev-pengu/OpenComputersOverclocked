package io.pengudev.opencomputers.server.fs;

/**
 * In-memory file system, e.g. a computer's {@code /tmp}. Its contents are saved with the world, but cleared when
 * the file system is closed (e.g. the computer is powered off).
 */
public final class RamFileSystem extends VirtualFileSystem {

    public RamFileSystem(long capacity) {
        super(capacity);
    }

    @Override
    protected void onClose() {
        root.children.clear();
    }
}
