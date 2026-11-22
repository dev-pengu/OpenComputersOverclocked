package io.pengudev.opencomputers.server.fs;

import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Read-only file system over a directory, which may be in the native file system or inside an archive such as a
 * mod jar. Used for built-in content like the BIOS and loot disks.
 * <p>
 * The original had separate implementations for folders and zip files; with {@link Path} both are the same.
 */
public final class PathFileSystem extends InputStreamFileSystem {

    private final PathOps files;
    private long spaceUsed = -1;

    public PathFileSystem(Path root) {
        this.files = new PathOps(root);
    }

    @Override
    public long spaceTotal() {
        return spaceUsed();
    }

    @Override
    public synchronized long spaceUsed() {
        if (spaceUsed < 0) {
            spaceUsed = files.totalSize();
        }
        return spaceUsed;
    }

    @Override
    public boolean exists(String path) {
        return files.exists(path);
    }

    @Override
    public long size(String path) {
        return files.size(path);
    }

    @Override
    public boolean isDirectory(String path) {
        return files.isDirectory(path);
    }

    @Override
    public long lastModified(String path) {
        return files.lastModified(path);
    }

    @Override
    public @Nullable String[] list(String path) {
        return files.list(path);
    }

    @Override
    protected @Nullable InputChannel openInputChannel(String path) throws IOException {
        return files.openInputChannel(path);
    }
}
