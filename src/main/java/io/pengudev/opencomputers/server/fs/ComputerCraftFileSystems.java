package io.pengudev.opencomputers.server.fs;

import io.pengudev.opencomputers.api.fs.FileSystem;
import io.pengudev.opencomputers.api.fs.Mode;

import dan200.computercraft.api.filesystem.Mount;
import dan200.computercraft.api.filesystem.WritableMount;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SeekableByteChannel;
import java.util.ArrayList;
import java.util.List;

/**
 * ComputerCraft mounts (its disks, and what its peripherals mount) as OC file systems. Only loaded with CC: Tweaked
 * present, see {@link FileSystemAPIImpl#fromComputerCraft}.
 */
public final class ComputerCraftFileSystems {

    private ComputerCraftFileSystems() {}

    /** The mount as a file system, writable if the mount is; null if it's not a mount. */
    public static @Nullable FileSystem from(@Nullable Object mount) {
        if (mount instanceof WritableMount writable) {
            return new Writable(writable);
        }
        if (mount instanceof Mount readOnly) {
            return new ReadOnly(readOnly);
        }
        return null;
    }

    /** OC's paths may start or end with a slash; CC's are relative, the root being empty. */
    private static String path(String path) {
        int start = 0;
        int end = path.length();
        while (start < end && path.charAt(start) == '/') {
            start++;
        }
        while (end > start && path.charAt(end - 1) == '/') {
            end--;
        }
        return path.substring(start, end);
    }

    private static boolean exists(Mount mount, String path) {
        try {
            return mount.exists(path(path));
        } catch (IOException e) {
            return false;
        }
    }

    private static boolean isDirectory(Mount mount, String path) {
        try {
            return mount.isDirectory(path(path));
        } catch (IOException e) {
            return false;
        }
    }

    private static long size(Mount mount, String path) {
        try {
            String clean = path(path);
            return mount.exists(clean) && !mount.isDirectory(clean) ? mount.getSize(clean) : 0;
        } catch (IOException e) {
            return 0;
        }
    }

    private static long lastModified(Mount mount, String path) {
        try {
            return mount.getAttributes(path(path)).lastModifiedTime().toMillis();
        } catch (IOException | RuntimeException e) {
            return 0;
        }
    }

    /** Like OC's other file systems: directories with a trailing slash, null if there's nothing. */
    private static @Nullable String[] list(Mount mount, String path) {
        String clean = path(path);
        try {
            if (!mount.exists(clean)) {
                return null;
            }
            if (!mount.isDirectory(clean)) {
                return new String[] { clean.substring(clean.lastIndexOf('/') + 1) };
            }
            List<String> names = new ArrayList<>();
            mount.list(clean, names);
            String prefix = clean.isEmpty() ? "" : clean + "/";
            List<String> result = new ArrayList<>(names.size());
            for (String name : names) {
                result.add(mount.isDirectory(prefix + name) ? name + "/" : name);
            }
            return result.toArray(String[]::new);
        } catch (IOException e) {
            return null;
        }
    }

    private static @Nullable InputStreamFileSystem.InputChannel read(Mount mount, String path) throws IOException {
        String clean = path(path);
        if (!mount.exists(clean) || mount.isDirectory(clean)) {
            return null;
        }
        return new PathOps.FileChannelInput(mount.openForRead(clean));
    }

    /** A read-only mount, like CC's treasure disks. */
    private static final class ReadOnly extends InputStreamFileSystem {

        private final Mount mount;

        ReadOnly(Mount mount) {
            this.mount = mount;
        }

        @Override
        public long spaceTotal() {
            return 0;
        }

        @Override
        public long spaceUsed() {
            return 0;
        }

        @Override
        public boolean exists(String path) {
            return ComputerCraftFileSystems.exists(mount, path);
        }

        @Override
        public long size(String path) {
            return ComputerCraftFileSystems.size(mount, path);
        }

        @Override
        public boolean isDirectory(String path) {
            return ComputerCraftFileSystems.isDirectory(mount, path);
        }

        @Override
        public long lastModified(String path) {
            return ComputerCraftFileSystems.lastModified(mount, path);
        }

        @Override
        public @Nullable String[] list(String path) {
            return ComputerCraftFileSystems.list(mount, path);
        }

        @Override
        protected @Nullable InputChannel openInputChannel(String path) throws IOException {
            return read(mount, path);
        }
    }

    /** A writable mount, like a CC floppy. Its capacity is CC's; CC enforces it too. */
    private static final class Writable extends OutputStreamFileSystem {

        private final WritableMount mount;

        Writable(WritableMount mount) {
            super(mount.getCapacity());
            this.mount = mount;
        }

        @Override
        public boolean exists(String path) {
            return ComputerCraftFileSystems.exists(mount, path);
        }

        @Override
        public long size(String path) {
            return ComputerCraftFileSystems.size(mount, path);
        }

        @Override
        public boolean isDirectory(String path) {
            return ComputerCraftFileSystems.isDirectory(mount, path);
        }

        @Override
        public long lastModified(String path) {
            return ComputerCraftFileSystems.lastModified(mount, path);
        }

        @Override
        public @Nullable String[] list(String path) {
            return ComputerCraftFileSystems.list(mount, path);
        }

        @Override
        protected @Nullable InputChannel openInputChannel(String path) throws IOException {
            return read(mount, path);
        }

        @Override
        protected boolean deleteEntry(String path) {
            String clean = path(path);
            if (clean.isEmpty()) {
                return true;
            }
            try {
                if (!mount.exists(clean)) {
                    return false;
                }
                List<String> children = new ArrayList<>();
                if (mount.isDirectory(clean)) {
                    mount.list(clean, children);
                }
                if (!children.isEmpty()) {
                    return false;
                }
                mount.delete(clean);
                return true;
            } catch (IOException e) {
                return false;
            }
        }

        @Override
        protected boolean renameEntry(String from, String to) {
            try {
                String source = path(from);
                String target = path(to);
                if (!mount.exists(source)) {
                    return false;
                }
                if (mount.exists(target)) {
                    mount.delete(target);
                }
                mount.rename(source, target);
                return true;
            } catch (IOException e) {
                return false;
            }
        }

        @Override
        protected boolean createDirectory(String path) {
            try {
                String clean = path(path);
                if (mount.exists(clean)) {
                    return false;
                }
                mount.makeDirectory(clean);
                return true;
            } catch (IOException e) {
                return false;
            }
        }

        @Override
        protected @Nullable OutputHandle openOutputHandle(int id, String path, Mode mode) throws IOException {
            String clean = path(path);
            if (mode == Mode.Read || mount.isDirectory(clean)) {
                return null;
            }
            SeekableByteChannel channel = mode == Mode.Append ? mount.openForAppend(clean) : mount.openForWrite(clean);
            return new ChannelHandle(id, path, channel);
        }

        private final class ChannelHandle extends OutputHandle {

            private final SeekableByteChannel channel;

            ChannelHandle(int id, String path, SeekableByteChannel channel) {
                super(id, path);
                this.channel = channel;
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
            public long length() {
                try {
                    return channel.size();
                } catch (IOException e) {
                    return 0;
                }
            }

            @Override
            public long seek(long to) throws IOException {
                if (to < 0) {
                    throw new IOException("invalid offset");
                }
                channel.position(to);
                return channel.position();
            }

            @Override
            protected void writeBytes(byte[] value) throws IOException {
                ByteBuffer buffer = ByteBuffer.wrap(value);
                while (buffer.hasRemaining()) {
                    channel.write(buffer);
                }
            }

            @Override
            protected void closeImpl() {
                try {
                    channel.close();
                } catch (IOException ignored) {}
            }
        }
    }
}
