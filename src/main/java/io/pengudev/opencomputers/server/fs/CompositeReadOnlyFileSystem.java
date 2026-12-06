package io.pengudev.opencomputers.server.fs;

import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.fs.FileSystem;
import io.pengudev.opencomputers.api.fs.Handle;
import io.pengudev.opencomputers.api.fs.Mode;

import net.minecraft.nbt.CompoundTag;

import org.jetbrains.annotations.Nullable;

import java.io.FileNotFoundException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;

/**
 * Read-only overlay of several file systems, e.g. the base OpenOS loot disk extended with files from resource
 * packs. Later parts shadow earlier ones; directory listings are merged.
 */
public final class CompositeReadOnlyFileSystem implements FileSystem {

    private final Map<String, FileSystem> parts = new LinkedHashMap<>();

    /** Creates the parts from the factories, in order. Factories returning null or failing are skipped. */
    public CompositeReadOnlyFileSystem(Map<String, Callable<FileSystem>> factories) {
        for (Map.Entry<String, Callable<FileSystem>> entry : factories.entrySet()) {
            try {
                FileSystem fs = entry.getValue().call();
                if (fs != null) {
                    parts.put(entry.getKey(), fs);
                }
            } catch (Exception e) {
                OpenComputers.log().warn("Failed creating file system part '{}'.", entry.getKey(), e);
            }
        }
    }

    @Override
    public boolean isReadOnly() {
        return true;
    }

    @Override
    public long spaceTotal() {
        long total = 0;
        for (FileSystem fs : parts.values()) {
            total += fs.spaceTotal();
        }
        return Math.max(spaceUsed(), total);
    }

    @Override
    public long spaceUsed() {
        long used = 0;
        for (FileSystem fs : parts.values()) {
            used += fs.spaceUsed();
        }
        return used;
    }

    // ----------------------------------------------------------------------- //

    @Override
    public boolean exists(String path) {
        return findFileSystem(path) != null;
    }

    @Override
    public long size(String path) {
        FileSystem fs = findFileSystem(path);
        return fs == null ? 0 : fs.size(path);
    }

    @Override
    public boolean isDirectory(String path) {
        FileSystem fs = findFileSystem(path);
        return fs != null && fs.isDirectory(path);
    }

    @Override
    public long lastModified(String path) {
        FileSystem fs = findFileSystem(path);
        return fs == null ? 0 : fs.lastModified(path);
    }

    @Override
    public @Nullable String[] list(String path) {
        if (!isDirectory(path)) {
            return null;
        }
        Set<String> entries = new LinkedHashSet<>();
        for (FileSystem fs : parts.values()) {
            if (!fs.exists(path)) {
                continue;
            }
            try {
                String[] list = fs.list(path);
                if (list == null) {
                    continue;
                }
                for (String entry : list) {
                    // Avoid duplicates, and let later parts decide whether an entry is a file or a directory.
                    String name = entry.endsWith("/") ? entry.substring(0, entry.length() - 1) : entry;
                    entries.remove(name);
                    entries.remove(name + "/");
                    entries.add(entry);
                }
            } catch (RuntimeException ignored) {}
        }
        return entries.toArray(String[]::new);
    }

    // ----------------------------------------------------------------------- //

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
        FileSystem fs = findFileSystem(path);
        if (fs == null) {
            throw new FileNotFoundException(path);
        }
        return fs.open(path, mode);
    }

    @Override
    public @Nullable Handle getHandle(int handle) {
        for (FileSystem fs : parts.values()) {
            Handle result = fs.getHandle(handle);
            if (result != null) {
                return result;
            }
        }
        return null;
    }

    @Override
    public void close() {
        parts.values().forEach(FileSystem::close);
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void load(CompoundTag nbt) {
        for (Map.Entry<String, FileSystem> entry : parts.entrySet()) {
            entry.getValue().load(nbt.getCompound(entry.getKey()));
        }
    }

    @Override
    public void save(CompoundTag nbt) {
        for (Map.Entry<String, FileSystem> entry : parts.entrySet()) {
            CompoundTag partNbt = new CompoundTag();
            entry.getValue().save(partNbt);
            nbt.put(entry.getKey(), partNbt);
        }
    }

    /** The last part containing the path. */
    private @Nullable FileSystem findFileSystem(String path) {
        List<FileSystem> list = new ArrayList<>(parts.values());
        for (int i = list.size() - 1; i >= 0; i--) {
            if (list.get(i).exists(path)) {
                return list.get(i);
            }
        }
        return null;
    }
}
