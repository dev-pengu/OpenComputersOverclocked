package io.pengudev.opencomputers.server.fs;

import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.SeekableByteChannel;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.List;

/**
 * File system queries on {@link Path}s below a root, shared by the file systems backed by real files. Invalid paths
 * (bad characters, escaping the root) behave like missing files.
 */
final class PathOps {

    private final Path root;

    PathOps(Path root) {
        this.root = root;
    }

    @Nullable
    Path resolve(String path) {
        try {
            return FileSystems.resolve(root, path);
        } catch (IOException e) {
            return null;
        }
    }

    Path root() {
        return root;
    }

    boolean exists(String path) {
        Path file = resolve(path);
        return file != null && Files.exists(file);
    }

    long size(String path) {
        Path file = resolve(path);
        try {
            return file != null && Files.isRegularFile(file) ? Files.size(file) : 0;
        } catch (IOException e) {
            return 0;
        }
    }

    boolean isDirectory(String path) {
        Path file = resolve(path);
        return file != null && Files.isDirectory(file);
    }

    long lastModified(String path) {
        Path file = resolve(path);
        try {
            return file != null && Files.exists(file) ? Files.getLastModifiedTime(file).toMillis() : 0;
        } catch (IOException e) {
            return 0;
        }
    }

    /** Names in the directory (directories with a trailing slash), the name itself for files, null otherwise. */
    @Nullable
    String[] list(String path) {
        Path file = resolve(path);
        if (file == null || !Files.exists(file)) {
            return null;
        }
        if (!Files.isDirectory(file)) {
            return new String[] { fileName(file) };
        }
        List<String> names = new ArrayList<>();
        try (DirectoryStream<Path> children = Files.newDirectoryStream(file)) {
            for (Path child : children) {
                String name = fileName(child);
                names.add(Files.isDirectory(child) ? name + "/" : name);
            }
        } catch (IOException e) {
            return null;
        }
        return names.toArray(String[]::new);
    }

    boolean setLastModified(String path, long time) {
        Path file = resolve(path);
        if (file == null || time < 0 || !Files.exists(file)) {
            return false;
        }
        try {
            Files.setLastModifiedTime(file, FileTime.fromMillis(time));
            return true;
        } catch (IOException | UnsupportedOperationException e) {
            return false;
        }
    }

    /** Total size of all files below the root. */
    long totalSize() {
        try (var files = Files.walk(root)) {
            return files.filter(Files::isRegularFile).mapToLong(file -> {
                try {
                    return Files.size(file);
                } catch (IOException e) {
                    return 0;
                }
            }).sum();
        } catch (IOException e) {
            return 0;
        }
    }

    /** A channel for reading the file, seekable if the file is on the default (native) file system. */
    @Nullable
    InputStreamFileSystem.InputChannel openInputChannel(String path) throws IOException {
        Path file = resolve(path);
        if (file == null || !Files.isRegularFile(file)) {
            return null;
        }
        if (file.getFileSystem() == java.nio.file.FileSystems.getDefault()) {
            return new FileChannelInput(FileChannel.open(file, StandardOpenOption.READ));
        }
        // Archives (e.g. the mod jar) don't support seeking in their channels.
        return new InputStreamFileSystem.InputStreamChannel(() -> Files.newInputStream(file));
    }

    private static String fileName(Path path) {
        // Directory names in archives may carry a trailing separator.
        String name = path.getFileName().toString();
        return name.endsWith("/") ? name.substring(0, name.length() - 1) : name;
    }

    /** Input channel over a seekable byte channel. */
    static final class FileChannelInput implements InputStreamFileSystem.InputChannel {

        private final SeekableByteChannel channel;

        FileChannelInput(SeekableByteChannel channel) {
            this.channel = channel;
        }

        @Override
        public boolean isOpen() {
            return channel.isOpen();
        }

        @Override
        public void close() {
            try {
                channel.close();
            } catch (IOException ignored) {}
        }

        @Override
        public long position() {
            try {
                return channel.position();
            } catch (IOException e) {
                return 0;
            }
        }

        @Override
        public long position(long newPosition) throws IOException {
            channel.position(Math.max(newPosition, 0));
            return channel.position();
        }

        @Override
        public int read(byte[] into) throws IOException {
            ByteBuffer buffer = ByteBuffer.wrap(into);
            int total = 0;
            while (buffer.hasRemaining()) {
                int read = channel.read(buffer);
                if (read < 0) break;
                total += read;
            }
            return total == 0 && into.length > 0 ? -1 : total;
        }
    }
}
