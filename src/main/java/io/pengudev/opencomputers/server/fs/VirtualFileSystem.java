package io.pengudev.opencomputers.server.fs;

import io.pengudev.opencomputers.api.fs.Mode;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import org.jetbrains.annotations.Nullable;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/** A writable file system that keeps all its contents in memory. */
public abstract class VirtualFileSystem extends OutputStreamFileSystem {

    protected final VirtualDirectory root = new VirtualDirectory();

    protected VirtualFileSystem(long capacity) {
        super(capacity);
    }

    /** Splits a path into its segments. Subclasses may map them, e.g. to match existing names case-insensitively. */
    protected String[] segments(String path) throws IOException {
        return FileSystems.segments(path);
    }

    private @Nullable VirtualObject get(String path) {
        try {
            return root.get(segments(path), 0);
        } catch (IOException e) {
            return null; // Invalid path.
        }
    }

    private @Nullable VirtualDirectory parentOf(String[] segments) {
        VirtualObject parent = root.get(Arrays.copyOf(segments, segments.length - 1), 0);
        return parent instanceof VirtualDirectory directory ? directory : null;
    }

    // ----------------------------------------------------------------------- //

    @Override
    public synchronized boolean exists(String path) {
        return get(path) != null;
    }

    @Override
    public synchronized boolean isDirectory(String path) {
        return get(path) instanceof VirtualDirectory;
    }

    @Override
    public synchronized long size(String path) {
        VirtualObject object = get(path);
        return object == null ? 0 : object.size();
    }

    @Override
    public synchronized long lastModified(String path) {
        VirtualObject object = get(path);
        return object == null ? 0 : object.lastModified;
    }

    @Override
    public synchronized @Nullable String[] list(String path) {
        return get(path) instanceof VirtualDirectory directory ? directory.list() : null;
    }

    @Override
    public synchronized boolean setLastModified(String path, long time) {
        VirtualObject object = get(path);
        if (object == null || time < 0) {
            return false;
        }
        object.lastModified = time;
        return true;
    }

    // ----------------------------------------------------------------------- //

    @Override
    protected boolean deleteEntry(String path) {
        String[] parts;
        try {
            parts = segments(path);
        } catch (IOException e) {
            return false;
        }
        if (parts.length == 0) {
            return true; // "Deleting" the root succeeds without removing anything.
        }
        VirtualDirectory parent = parentOf(parts);
        return parent != null && parent.delete(parts[parts.length - 1]);
    }

    @Override
    protected boolean createDirectory(String path) {
        String[] parts;
        try {
            parts = segments(path);
        } catch (IOException e) {
            return false;
        }
        if (parts.length == 0) {
            return false;
        }
        VirtualDirectory parent = parentOf(parts);
        return parent != null && parent.makeDirectory(parts[parts.length - 1]);
    }

    @Override
    protected boolean renameEntry(String from, String to) throws FileNotFoundException {
        String[] partsFrom;
        String[] partsTo;
        try {
            partsFrom = segments(from);
            partsTo = segments(to);
        } catch (IOException e) {
            throw fileNotFound(from, e);
        }
        if (partsFrom.length == 0 || root.get(partsFrom, 0) == null) {
            throw new FileNotFoundException(from);
        }
        if (partsTo.length == 0) {
            return false;
        }
        VirtualDirectory toParent = parentOf(partsTo);
        if (toParent == null) {
            return false;
        }
        VirtualDirectory fromParent = parentOf(partsFrom);
        String fromName = partsFrom[partsFrom.length - 1];
        String toName = partsTo[partsTo.length - 1];
        VirtualObject object = fromParent.children.get(fromName);
        if (toParent == fromParent && toName.equals(fromName)) {
            return true;
        }
        if (isAncestorOrSelf(object, toParent)) {
            return false; // Moving a directory into itself.
        }
        // Replace an existing target, but only if it could be deleted (no open handle, no contents). The
        // original replaced it regardless, silently dropping non-empty directories.
        if (toParent.children.containsKey(toName) && !toParent.delete(toName)) {
            return false;
        }

        long now = System.currentTimeMillis();
        fromParent.children.remove(fromName);
        fromParent.lastModified = now;
        toParent.children.put(toName, object);
        toParent.lastModified = now;
        object.lastModified = now;
        return true;
    }

    private static boolean isAncestorOrSelf(VirtualObject object, VirtualDirectory directory) {
        if (object == directory) {
            return true;
        }
        if (object instanceof VirtualDirectory parent) {
            for (VirtualObject child : parent.children.values()) {
                if (isAncestorOrSelf(child, directory)) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    protected @Nullable InputChannel openInputChannel(String path) throws IOException {
        if (get(path) instanceof VirtualFile file) {
            return new InputStreamChannel(() -> new VirtualFileInputStream(file));
        }
        return null;
    }

    @Override
    protected @Nullable OutputHandle openOutputHandle(int id, String path, Mode mode) throws IOException {
        String[] parts = segments(path);
        if (parts.length == 0) {
            return null;
        }
        VirtualDirectory directory = parentOf(parts);
        if (directory == null) {
            return null;
        }
        VirtualFile file = directory.touch(parts[parts.length - 1]);
        if (file == null || file.handle != null) {
            return null; // A directory, or already open for writing.
        }
        if (mode == Mode.Write) {
            file.length = 0;
            file.lastModified = System.currentTimeMillis();
        }
        VirtualOutputHandle handle = new VirtualOutputHandle(id, path, file);
        file.handle = handle;
        return handle;
    }

    // ----------------------------------------------------------------------- //

    /** Whether the tree is stored in the file system's NBT. False for file systems persisting it elsewhere. */
    protected boolean storesContentsInNbt() {
        return true;
    }

    @Override
    protected void loadContents(CompoundTag nbt) {
        if (storesContentsInNbt()) {
            synchronized (this) {
                root.children.clear();
                root.load(nbt);
            }
        }
    }

    @Override
    protected void saveContents(CompoundTag nbt) {
        if (storesContentsInNbt()) {
            root.save(nbt);
        }
    }

    // ----------------------------------------------------------------------- //

    protected abstract static class VirtualObject {

        long lastModified = System.currentTimeMillis();

        abstract long size();

        abstract boolean canDelete();

        @Nullable
        VirtualObject get(String[] path, int index) {
            return index == path.length ? this : null;
        }

        void load(CompoundTag nbt) {
            if (nbt.contains("lastModified")) {
                lastModified = nbt.getLong("lastModified");
            }
        }

        void save(CompoundTag nbt) {
            nbt.putLong("lastModified", lastModified);
        }
    }

    protected static final class VirtualFile extends VirtualObject {

        byte[] data = new byte[0];
        int length;
        @Nullable
        VirtualOutputHandle handle;

        @Override
        long size() {
            return length;
        }

        @Override
        boolean canDelete() {
            return handle == null;
        }

        /** The file's contents. */
        byte[] contents() {
            return Arrays.copyOf(data, length);
        }

        void write(int position, byte[] value) {
            int end = position + value.length;
            if (end > data.length) {
                data = Arrays.copyOf(data, Math.max(end, data.length * 2));
            }
            if (position > length) {
                Arrays.fill(data, length, position, (byte) 0); // Seeking past the end leaves a gap of zeros.
            }
            System.arraycopy(value, 0, data, position, value.length);
            length = Math.max(length, end);
        }

        @Override
        void load(CompoundTag nbt) {
            super.load(nbt);
            data = nbt.getByteArray("data");
            length = data.length;
        }

        @Override
        void save(CompoundTag nbt) {
            super.save(nbt);
            nbt.putByteArray("data", contents());
        }
    }

    protected static final class VirtualDirectory extends VirtualObject {

        final Map<String, VirtualObject> children = new LinkedHashMap<>();

        @Override
        long size() {
            return 0;
        }

        @Override
        boolean canDelete() {
            return children.isEmpty();
        }

        String[] list() {
            return children.entrySet().stream()
                    .map(entry -> entry.getValue() instanceof VirtualDirectory ? entry.getKey() + "/" : entry.getKey())
                    .toArray(String[]::new);
        }

        boolean makeDirectory(String name) {
            if (children.containsKey(name)) {
                return false;
            }
            children.put(name, new VirtualDirectory());
            lastModified = System.currentTimeMillis();
            return true;
        }

        boolean delete(String name) {
            VirtualObject child = children.get(name);
            if (child == null || !child.canDelete()) {
                return false;
            }
            children.remove(name);
            lastModified = System.currentTimeMillis();
            return true;
        }

        /** The file with the specified name, created if missing; null if it's a directory. */
        @Nullable
        VirtualFile touch(String name) {
            VirtualObject child = children.get(name);
            if (child instanceof VirtualFile file) {
                return file;
            }
            if (child != null) {
                return null;
            }
            VirtualFile file = new VirtualFile();
            children.put(name, file);
            lastModified = System.currentTimeMillis();
            return file;
        }

        @Override
        @Nullable
        VirtualObject get(String[] path, int index) {
            if (index == path.length) {
                return this;
            }
            VirtualObject child = children.get(path[index]);
            return child == null ? null : child.get(path, index + 1);
        }

        @Override
        void load(CompoundTag nbt) {
            super.load(nbt);
            ListTag childrenNbt = nbt.getList("children", Tag.TAG_COMPOUND);
            for (int i = 0; i < childrenNbt.size(); i++) {
                CompoundTag childNbt = childrenNbt.getCompound(i);
                VirtualObject child = childNbt.getBoolean("isDirectory") ? new VirtualDirectory() : new VirtualFile();
                child.load(childNbt);
                children.put(childNbt.getString("name"), child);
            }
        }

        @Override
        void save(CompoundTag nbt) {
            super.save(nbt);
            ListTag childrenNbt = new ListTag();
            for (Map.Entry<String, VirtualObject> entry : children.entrySet()) {
                CompoundTag childNbt = new CompoundTag();
                childNbt.putBoolean("isDirectory", entry.getValue() instanceof VirtualDirectory);
                childNbt.putString("name", entry.getKey());
                entry.getValue().save(childNbt);
                childrenNbt.add(childNbt);
            }
            nbt.put("children", childrenNbt);
        }
    }

    // ----------------------------------------------------------------------- //

    /** Reads a file's live contents, so data written while the stream is open is visible. */
    private final class VirtualFileInputStream extends InputStream {

        private final VirtualFile file;
        private int position;

        VirtualFileInputStream(VirtualFile file) {
            this.file = file;
        }

        @Override
        public int available() {
            synchronized (VirtualFileSystem.this) {
                return Math.max(file.length - position, 0);
            }
        }

        @Override
        public int read() {
            synchronized (VirtualFileSystem.this) {
                if (position >= file.length) {
                    return -1;
                }
                return file.data[position++] & 0xFF;
            }
        }

        @Override
        public int read(byte[] b, int off, int len) {
            synchronized (VirtualFileSystem.this) {
                int count = Math.min(len, file.length - position);
                if (count <= 0) {
                    return len == 0 ? 0 : -1;
                }
                System.arraycopy(file.data, position, b, off, count);
                position += count;
                return count;
            }
        }

        @Override
        public long skip(long n) {
            synchronized (VirtualFileSystem.this) {
                long skipped = Math.max(0, Math.min(n, file.length - position));
                position += (int) skipped;
                return skipped;
            }
        }
    }

    private final class VirtualOutputHandle extends OutputHandle {

        private final VirtualFile file;
        private long position;

        VirtualOutputHandle(int id, String path, VirtualFile file) {
            super(id, path);
            this.file = file;
            this.position = file.length;
        }

        @Override
        public long position() {
            return position;
        }

        @Override
        public long length() {
            return file.length;
        }

        @Override
        public long seek(long to) throws IOException {
            if (to < 0) {
                throw new IOException("invalid offset");
            }
            position = to;
            return position;
        }

        @Override
        protected void writeBytes(byte[] value) throws IOException {
            if (position + value.length > Integer.MAX_VALUE - 8) {
                throw new IOException("file too large");
            }
            file.write((int) position, value);
            position += value.length;
            file.lastModified = System.currentTimeMillis();
        }

        @Override
        protected void closeImpl() {
            if (file.handle == this) {
                file.handle = null;
            }
        }
    }
}
