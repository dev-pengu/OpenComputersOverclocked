package io.pengudev.opencomputers.server.fs;

import io.pengudev.opencomputers.api.fs.FileSystem;
import io.pengudev.opencomputers.api.fs.Handle;
import io.pengudev.opencomputers.api.fs.Mode;

import net.minecraft.nbt.CompoundTag;

import org.jetbrains.annotations.Nullable;

import java.io.FileNotFoundException;

/** Makes a writable file system read-only. */
final class ReadOnlyWrapper implements FileSystem {

    private final FileSystem fileSystem;

    ReadOnlyWrapper(FileSystem fileSystem) {
        this.fileSystem = fileSystem;
    }

    @Override
    public boolean isReadOnly() {
        return true;
    }

    @Override
    public long spaceTotal() {
        return fileSystem.spaceUsed();
    }

    @Override
    public long spaceUsed() {
        return fileSystem.spaceUsed();
    }

    @Override
    public boolean exists(String path) {
        return fileSystem.exists(path);
    }

    @Override
    public long size(String path) {
        return fileSystem.size(path);
    }

    @Override
    public boolean isDirectory(String path) {
        return fileSystem.isDirectory(path);
    }

    @Override
    public long lastModified(String path) {
        return fileSystem.lastModified(path);
    }

    @Override
    public @Nullable String[] list(String path) {
        return fileSystem.list(path);
    }

    @Override
    public boolean delete(String path) {
        return false;
    }

    @Override
    public boolean makeDirectory(String path) {
        return false;
    }

    @Override
    public boolean rename(String from, String to) {
        return false;
    }

    @Override
    public boolean setLastModified(String path, long time) {
        return false;
    }

    @Override
    public int open(String path, Mode mode) throws FileNotFoundException {
        return switch (mode) {
            case Read -> fileSystem.open(path, mode);
            case Write -> throw new FileNotFoundException("read-only filesystem; cannot open for writing: " + path);
            case Append -> throw new FileNotFoundException("read-only filesystem; cannot open for appending: " + path);
        };
    }

    @Override
    public @Nullable Handle getHandle(int handle) {
        return fileSystem.getHandle(handle);
    }

    @Override
    public void close() {
        fileSystem.close();
    }

    @Override
    public void load(CompoundTag nbt) {
        fileSystem.load(nbt);
    }

    @Override
    public void save(CompoundTag nbt) {
        fileSystem.save(nbt);
    }
}
