package io.pengudev.opencomputers.server.fs;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.fs.Handle;
import io.pengudev.opencomputers.api.fs.Mode;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import org.jetbrains.annotations.Nullable;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/**
 * Base for writable file systems with a limited capacity.
 *
 * <p>
 * Every writable file system used both, so they're merged here. Subclasses implement the raw
 * operations ({@link #deleteEntry}, {@link #renameEntry}, {@link #createDirectory}, {@link
 * #openOutputHandle}) and this class wraps them with the space accounting. Every file and directory
 * costs {@link FileSystems#fileCost()} on top of its size, so the space can't be exhausted with
 * empty files.
 *
 * <p>
 * Thread safety: all operations synchronize on the file system, which buffered file systems also
 * hold while saving in the background.
 */
public abstract class OutputStreamFileSystem extends InputStreamFileSystem {

    private final Map<Integer, OutputHandle> outputHandles = new HashMap<>();

    private final long capacity;

    // Computed lazily, since subclasses can only list their contents once they are constructed.
    private long used = -1;

    // Set while loading, so contents saved earlier can exceed the capacity (e.g. after the capacity
    // was lowered).
    private boolean ignoreCapacity;

    protected OutputStreamFileSystem(long capacity) {
        this.capacity = capacity;
    }

    @Override
    public boolean isReadOnly() {
        return false;
    }

    @Override
    public long spaceTotal() {
        return capacity;
    }

    @Override
    public synchronized long spaceUsed() {
        return used();
    }

    private long used() {
        if (used < 0) {
            used = computeSize("/");
        }
        return used;
    }

    private long computeSize(String path) {
        long size = FileSystems.fileCost() + size(path);
        if (isDirectory(path)) {
            String[] children = list(path);
            if (children != null) {
                for (String child : children) {
                    size += computeSize(path + child);
                }
            }
        }
        return size;
    }

    private boolean hasSpaceFor(long bytes) {
        return ignoreCapacity || capacity - used() >= bytes;
    }

    /**
     * The API's mutating methods don't declare {@link IOException}, so running out of space is
     * reported unchecked. Callers presenting errors to users (i.e. the machine) should unwrap it.
     */
    static UncheckedIOException notEnoughSpace() {
        return new UncheckedIOException(ErrorMessage.NOT_ENOUGH_SPACE, new IOException(ErrorMessage.NOT_ENOUGH_SPACE));
    }

    // ----------------------------------------------------------------------- //

    @Override
    public final synchronized boolean delete(String path) {
        long freed = FileSystems.fileCost() + size(path);
        long before = used();
        if (deleteEntry(path)) {
            used = Math.max(0, before - freed);
            return true;
        }
        return false;
    }

    @Override
    public final synchronized boolean rename(String from, String to) throws FileNotFoundException {
        if (exists(to)) {
            long freed = FileSystems.fileCost() + size(to);
            long before = used();
            if (renameEntry(from, to)) {
                used = Math.max(0, before - freed);
                return true;
            }
            return false;
        }
        return renameEntry(from, to);
    }

    @Override
    public final synchronized boolean makeDirectory(String path) {
        if (!hasSpaceFor(FileSystems.fileCost())) {
            throw notEnoughSpace();
        }
        long before = used();
        if (createDirectory(path)) {
            used = before + FileSystems.fileCost();
            return true;
        }
        return false;
    }

    // ----------------------------------------------------------------------- //

    @Override
    public int open(String path, Mode mode) throws FileNotFoundException {
        if (mode == Mode.Read) {
            return super.open(path, mode);
        }
        try {
            FileSystems.validatePath(path);
        } catch (IOException e) {
            throw fileNotFound(path, e);
        }
        synchronized (this) {
            if (isDirectory(path)) {
                throw new FileNotFoundException(path);
            }
            long delta;
            if (exists(path)) {
                delta = mode == Mode.Write ? -size(path) : 0; // Overwriting clears the file; appending changes nothing
                // yet.
            } else {
                delta = FileSystems.fileCost(); // File creation.
            }
            if (!hasSpaceFor(delta)) {
                throw notEnoughSpace();
            }
            long before = used();
            int id = newHandleId(this::isHandleInUse);
            OutputHandle handle;
            try {
                handle = openOutputHandle(id, path, mode);
            } catch (IOException e) {
                throw fileNotFound(path, e);
            }
            if (handle == null) {
                throw new FileNotFoundException(path);
            }
            used = Math.max(0, before + delta);
            if (mode == Mode.Append) {
                try {
                    handle.seek(handle.length());
                } catch (IOException e) {
                    handle.close();
                    throw fileNotFound(path, e);
                }
            }
            outputHandles.put(id, handle);
            return id;
        }
    }

    @Override
    public synchronized @Nullable Handle getHandle(int handle) {
        Handle input = super.getHandle(handle);
        return input != null ? input : outputHandles.get(handle);
    }

    @Override
    protected boolean isHandleInUse(int id) {
        return super.isHandleInUse(id) || outputHandles.containsKey(id);
    }

    @Override
    public final synchronized void close() {
        super.close();
        for (OutputHandle handle : new ArrayList<>(outputHandles.values())) {
            handle.close();
        }
        outputHandles.clear();
        onClose();
        used = computeSize("/");
    }

    /** Called when the file system is closed, after all handles were closed. */
    protected void onClose() {}

    // ----------------------------------------------------------------------- //

    @Override
    public final void load(CompoundTag nbt) {
        synchronized (this) {
            ignoreCapacity = true;
        }
        try {
            // Contents first, so the handles below can be re-opened.
            loadContents(nbt);
            synchronized (this) {
                super.load(nbt);
                ListTag handlesNbt = nbt.getList("output", Tag.TAG_COMPOUND);
                for (int i = 0; i < handlesNbt.size(); i++) {
                    CompoundTag handleNbt = handlesNbt.getCompound(i);
                    int id = handleNbt.getInt("handle");
                    String path = handleNbt.getString("path");
                    try {
                        OutputHandle handle = openOutputHandle(id, path, Mode.Append);
                        if (handle != null) {
                            handle.seek(handle.length());
                            outputHandles.put(id, handle);
                        }
                    } catch (IOException ignored) {
                        // The file seems to have changed since last time.
                    }
                }
            }
        } finally {
            synchronized (this) {
                ignoreCapacity = false;
                used = computeSize("/");
            }
        }
    }

    @Override
    public final synchronized void save(CompoundTag nbt) {
        super.save(nbt);
        ListTag handlesNbt = new ListTag();
        for (OutputHandle handle : outputHandles.values()) {
            CompoundTag handleNbt = new CompoundTag();
            handleNbt.putInt("handle", handle.id);
            handleNbt.putString("path", handle.path);
            handlesNbt.add(handleNbt);
        }
        nbt.put("output", handlesNbt);
        saveContents(nbt);
        // For the tooltip.
        nbt.putLong("capacity.used", used());
    }

    /**
     * Restores the file system's contents, if they are stored in NBT. Capacity limits don't apply.
     */
    protected void loadContents(CompoundTag nbt) {}

    /** Persists the file system's contents, if they are stored in NBT (or flushes them elsewhere). */
    protected void saveContents(CompoundTag nbt) {}

    // ----------------------------------------------------------------------- //

    /** Deletes a single file or empty directory. */
    protected abstract boolean deleteEntry(String path);

    /** Moves a file or directory, replacing the target if possible. */
    protected abstract boolean renameEntry(String from, String to) throws FileNotFoundException;

    /** Creates a single directory, whose parent must exist. */
    protected abstract boolean createDirectory(String path);

    /**
     * Opens a file for writing, creating it if necessary. Mode {@link Mode#Write} truncates the file.
     * Returns null if the file can't be opened, e.g. because it is a directory or already open for
     * writing.
     */
    protected abstract @Nullable OutputHandle openOutputHandle(int id, String path, Mode mode)
                                                                                               throws IOException;

    // ----------------------------------------------------------------------- //

    /** A handle for writing. Writes are counted against the capacity. */
    protected abstract class OutputHandle implements Handle {

        final int id;
        final String path;
        private boolean closed;

        protected OutputHandle(int id, String path) {
            this.id = id;
            this.path = path;
        }

        public boolean isClosed() {
            return closed;
        }

        @Override
        public final void close() {
            synchronized (OutputStreamFileSystem.this) {
                if (!closed) {
                    closed = true;
                    outputHandles.remove(id);
                    closeImpl();
                }
            }
        }

        @Override
        public final void write(byte[] value) throws IOException {
            synchronized (OutputStreamFileSystem.this) {
                if (closed) {
                    throw new IOException("file is closed");
                }
                if (!hasSpaceFor(value.length)) {
                    throw new IOException(ErrorMessage.NOT_ENOUGH_SPACE);
                }
                long before = used();
                writeBytes(value);
                used = before + value.length;
            }
        }

        @Override
        public int read(byte[] into) throws IOException {
            throw new IOException(ErrorMessage.BAD_FILE_DESCRIPTOR);
        }

        @Override
        public long seek(long to) throws IOException {
            throw new IOException(ErrorMessage.BAD_FILE_DESCRIPTOR);
        }

        protected abstract void writeBytes(byte[] value) throws IOException;

        protected abstract void closeImpl();
    }
}
