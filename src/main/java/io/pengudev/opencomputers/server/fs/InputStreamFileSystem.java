package io.pengudev.opencomputers.server.fs;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.fs.FileSystem;
import io.pengudev.opencomputers.api.fs.Handle;
import io.pengudev.opencomputers.api.fs.Mode;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import org.jetbrains.annotations.Nullable;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntPredicate;

/**
 * Base for file systems whose files can be opened for reading. Read-only unless a subclass says otherwise.
 * <p>
 * Open read handles are persisted (path and position) and re-opened on load, so programs keep reading across
 * world reloads.
 */
public abstract class InputStreamFileSystem implements FileSystem {

    private final Map<Integer, InputHandle> inputHandles = new HashMap<>();

    // ----------------------------------------------------------------------- //

    @Override
    public boolean isReadOnly() {
        return true;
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
    public boolean rename(String from, String to) throws FileNotFoundException {
        return false;
    }

    @Override
    public boolean setLastModified(String path, long time) {
        return false;
    }

    // ----------------------------------------------------------------------- //

    @Override
    public int open(String path, Mode mode) throws FileNotFoundException {
        try {
            FileSystems.validatePath(path);
        } catch (IOException e) {
            throw fileNotFound(path, e);
        }
        synchronized (this) {
            if (mode != Mode.Read || !exists(path) || isDirectory(path)) {
                throw new FileNotFoundException(path);
            }
            int id = newHandleId(this::isHandleInUse);
            InputChannel channel = openChannel(path);
            if (channel == null) {
                throw new FileNotFoundException(path);
            }
            inputHandles.put(id, new InputHandle(id, path, channel));
            return id;
        }
    }

    @Override
    public synchronized @Nullable Handle getHandle(int handle) {
        return inputHandles.get(handle);
    }

    @Override
    public synchronized void close() {
        for (InputHandle handle : new ArrayList<>(inputHandles.values())) {
            handle.close();
        }
        inputHandles.clear();
    }

    /** Whether the id is used by any handle of this file system. Subclasses with more handle types extend this. */
    protected boolean isHandleInUse(int id) {
        return inputHandles.containsKey(id);
    }

    /** A random, positive handle id not accepted by {@code inUse}, to make conflicts between file systems unlikely. */
    protected static int newHandleId(IntPredicate inUse) {
        int id;
        do {
            id = ThreadLocalRandom.current().nextInt(Integer.MAX_VALUE) + 1;
        } while (inUse.test(id));
        return id;
    }

    static FileNotFoundException fileNotFound(String path, Throwable cause) {
        FileNotFoundException e = new FileNotFoundException(path);
        e.initCause(cause);
        return e;
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void load(CompoundTag nbt) {
        ListTag handlesNbt = nbt.getList("input", Tag.TAG_COMPOUND);
        synchronized (this) {
            for (int i = 0; i < handlesNbt.size(); i++) {
                CompoundTag handleNbt = handlesNbt.getCompound(i);
                int id = handleNbt.getInt("handle");
                String path = handleNbt.getString("path");
                long position = handleNbt.getLong("position");
                InputChannel channel = openChannel(path);
                if (channel == null) {
                    continue; // The file seems to have disappeared since last time.
                }
                try {
                    channel.position(position);
                } catch (IOException e) {
                    channel.close();
                    continue;
                }
                inputHandles.put(id, new InputHandle(id, path, channel));
            }
        }
    }

    @Override
    public synchronized void save(CompoundTag nbt) {
        ListTag handlesNbt = new ListTag();
        for (InputHandle handle : inputHandles.values()) {
            CompoundTag handleNbt = new CompoundTag();
            handleNbt.putInt("handle", handle.id);
            handleNbt.putString("path", handle.path);
            handleNbt.putLong("position", handle.position());
            handlesNbt.add(handleNbt);
        }
        nbt.put("input", handlesNbt);
    }

    // ----------------------------------------------------------------------- //

    /** Opens a channel for reading the file at the specified path, or returns null if that isn't possible. */
    protected abstract @Nullable InputChannel openInputChannel(String path) throws IOException;

    private @Nullable InputChannel openChannel(String path) {
        try {
            return openInputChannel(path);
        } catch (IOException e) {
            return null;
        }
    }

    /** A seekable source of bytes for a read handle. */
    protected interface InputChannel {

        boolean isOpen();

        void close();

        long position();

        /** Moves to the specified position and returns the resulting one, which is less at the end of the file. */
        long position(long newPosition) throws IOException;

        /** Reads up to {@code into.length} bytes, returning the number read, or -1 at the end of the file. */
        int read(byte[] into) throws IOException;
    }

    /**
     * Channel over an input stream. Seeking backwards re-opens the stream, so this works for any source, including
     * entries in archives, which don't support random access.
     */
    protected static final class InputStreamChannel implements InputChannel {

        /** Opens a fresh stream positioned at the start of the file. */
        @FunctionalInterface
        public interface StreamSource {

            InputStream open() throws IOException;
        }

        private final StreamSource source;
        private InputStream stream;
        private long position;
        private boolean open = true;

        public InputStreamChannel(StreamSource source) throws IOException {
            this.source = source;
            this.stream = source.open();
        }

        @Override
        public boolean isOpen() {
            return open;
        }

        @Override
        public void close() {
            if (open) {
                open = false;
                try {
                    stream.close();
                } catch (IOException ignored) {}
            }
        }

        @Override
        public long position() {
            return position;
        }

        @Override
        public long position(long newPosition) throws IOException {
            checkOpen();
            newPosition = Math.max(newPosition, 0);
            if (newPosition < position) {
                stream.close();
                stream = source.open();
                position = 0;
            }
            while (position < newPosition) {
                long skipped = stream.skip(newPosition - position);
                if (skipped <= 0) {
                    // skip() may stop early; make sure we're really at the end before giving up.
                    if (stream.read() < 0) break;
                    skipped = 1;
                }
                position += skipped;
            }
            return position;
        }

        @Override
        public int read(byte[] into) throws IOException {
            checkOpen();
            int total = 0;
            // Fill the buffer as far as possible, like reading from a file channel would.
            while (total < into.length) {
                int read = stream.read(into, total, into.length - total);
                if (read < 0) break;
                total += read;
            }
            if (total == 0 && into.length > 0) {
                return -1;
            }
            position += total;
            return total;
        }

        private void checkOpen() throws IOException {
            if (!open) {
                throw new IOException("file is closed");
            }
        }
    }

    // ----------------------------------------------------------------------- //

    private final class InputHandle implements Handle {

        final int id;
        final String path;
        final InputChannel channel;

        InputHandle(int id, String path, InputChannel channel) {
            this.id = id;
            this.path = path;
            this.channel = channel;
        }

        @Override
        public long position() {
            return channel.position();
        }

        @Override
        public long length() {
            return size(path);
        }

        @Override
        public void close() {
            synchronized (InputStreamFileSystem.this) {
                if (channel.isOpen()) {
                    inputHandles.remove(id);
                    channel.close();
                }
            }
        }

        @Override
        public int read(byte[] into) throws IOException {
            return channel.read(into);
        }

        @Override
        public long seek(long to) throws IOException {
            return channel.position(to);
        }

        @Override
        public void write(byte[] value) throws IOException {
            throw new IOException(ErrorMessage.BAD_FILE_DESCRIPTOR);
        }
    }
}
