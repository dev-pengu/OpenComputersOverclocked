package io.pengudev.opencomputers.server.fs;

import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.fs.Mode;

import net.minecraft.nbt.CompoundTag;

import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileTime;

/**
 * Writable file system that works directly on a folder in the save directory. Changes are written immediately,
 * unlike {@link BufferedFileSystem}, so they can get out of sync with the world if the game crashes.
 */
public final class ReadWriteFileSystem extends OutputStreamFileSystem {

    private final PathOps files;

    public ReadWriteFileSystem(Path root, long capacity) {
        super(capacity);
        this.files = new PathOps(root);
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
    public synchronized boolean setLastModified(String path, long time) {
        return files.setLastModified(path, time);
    }

    // ----------------------------------------------------------------------- //

    @Override
    protected boolean deleteEntry(String path) {
        Path file = files.resolve(path);
        if (file == null) {
            return false;
        }
        if (file.equals(files.root())) {
            return true; // "Deleting" the root succeeds without removing anything.
        }
        try {
            return Files.deleteIfExists(file);
        } catch (IOException e) {
            return false; // E.g. a non-empty directory.
        }
    }

    @Override
    protected boolean renameEntry(String from, String to) {
        Path source = files.resolve(from);
        Path target = files.resolve(to);
        if (source == null || target == null || !Files.exists(source)) {
            return false;
        }
        try {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    @Override
    protected boolean createDirectory(String path) {
        Path file = files.resolve(path);
        if (file == null) {
            return false;
        }
        try {
            Files.createDirectory(file);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    @Override
    protected @Nullable InputChannel openInputChannel(String path) throws IOException {
        return files.openInputChannel(path);
    }

    @Override
    protected @Nullable OutputHandle openOutputHandle(int id, String path, Mode mode) throws IOException {
        Path file = files.resolve(path);
        if (file == null || mode == Mode.Read || Files.isDirectory(file)) {
            return null;
        }
        return new FileHandle(id, path, new RandomAccessFile(file.toFile(), "rw"), mode);
    }

    // ----------------------------------------------------------------------- //

    @Override
    protected void saveContents(CompoundTag nbt) {
        try {
            Files.createDirectories(files.root());
            Files.setLastModifiedTime(files.root(), FileTime.fromMillis(System.currentTimeMillis()));
        } catch (IOException e) {
            OpenComputers.log().warn("Failed updating file system folder {}.", files.root(), e);
        }
    }

    private final class FileHandle extends OutputHandle {

        private final RandomAccessFile file;

        FileHandle(int id, String path, RandomAccessFile file, Mode mode) throws IOException {
            super(id, path);
            this.file = file;
            if (mode == Mode.Write) {
                file.setLength(0);
            }
        }

        @Override
        public long position() {
            try {
                return file.getFilePointer();
            } catch (IOException e) {
                return 0;
            }
        }

        @Override
        public long length() {
            try {
                return file.length();
            } catch (IOException e) {
                return 0;
            }
        }

        @Override
        public long seek(long to) throws IOException {
            if (to < 0) {
                throw new IOException("invalid offset");
            }
            file.seek(to);
            return to;
        }

        @Override
        protected void writeBytes(byte[] value) throws IOException {
            file.write(value);
        }

        @Override
        protected void closeImpl() {
            try {
                file.close();
            } catch (IOException ignored) {}
        }
    }
}
