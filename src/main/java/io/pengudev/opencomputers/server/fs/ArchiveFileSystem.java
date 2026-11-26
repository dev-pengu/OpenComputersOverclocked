package io.pengudev.opencomputers.server.fs;

import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Read-only file system over the files of a zip archive, kept in memory. The contents are read once and can be
 * shared by any number of file systems, see {@link #read}. Used for loot disks, which datapacks ship as zips, since
 * datapack paths can't hold every file name.
 */
public final class ArchiveFileSystem extends InputStreamFileSystem {

    public static final class Contents {

        private final Map<String, byte[]> files;
        private final Map<String, Long> lastModified;
        private final Map<String, List<String>> children;
        private final long size;

        private Contents(Map<String, byte[]> files, Map<String, Long> lastModified) {
            this.files = Map.copyOf(files);
            this.lastModified = Map.copyOf(lastModified);
            Map<String, TreeSet<String>> children = new TreeMap<>();
            children.put("", new TreeSet<>());
            for (String file : files.keySet()) {
                String path = file;
                String name = path.substring(path.lastIndexOf('/') + 1);
                while (!path.isEmpty()) {
                    String parent = path.contains("/") ? path.substring(0, path.lastIndexOf('/')) : "";
                    children.computeIfAbsent(parent, key -> new TreeSet<>()).add(name);
                    path = parent;
                    name = path.substring(path.lastIndexOf('/') + 1) + "/";
                }
            }
            Map<String, List<String>> lists = new HashMap<>();
            children.forEach((directory, names) -> lists.put(directory, List.copyOf(names)));
            this.children = Map.copyOf(lists);
            this.size = files.values().stream().mapToLong(bytes -> bytes.length).sum();
        }
    }

    private final Contents contents;

    public ArchiveFileSystem(Contents contents) {
        this.contents = contents;
    }

    public static Contents read(InputStream stream) throws IOException {
        Map<String, byte[]> files = new HashMap<>();
        Map<String, Long> lastModified = new HashMap<>();
        try (ZipInputStream zip = new ZipInputStream(stream)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (entry.isDirectory()) {
                    continue;
                }
                String path = String.join("/", FileSystems.segments(entry.getName()));
                if (!path.isEmpty()) {
                    files.put(path, zip.readAllBytes());
                    lastModified.put(path, Math.max(0, entry.getTime()));
                }
            }
        }
        return new Contents(files, lastModified);
    }

    private static @Nullable String key(String path) {
        try {
            return String.join("/", FileSystems.segments(path));
        } catch (IOException e) {
            return null;
        }
    }

    @Override
    public long spaceTotal() {
        return contents.size;
    }

    @Override
    public long spaceUsed() {
        return contents.size;
    }

    @Override
    public boolean exists(String path) {
        String key = key(path);
        return key != null && (contents.files.containsKey(key) || contents.children.containsKey(key));
    }

    @Override
    public long size(String path) {
        String key = key(path);
        byte[] file = key == null ? null : contents.files.get(key);
        return file == null ? 0 : file.length;
    }

    @Override
    public boolean isDirectory(String path) {
        String key = key(path);
        return key != null && contents.children.containsKey(key);
    }

    @Override
    public long lastModified(String path) {
        String key = key(path);
        return key == null ? 0 : contents.lastModified.getOrDefault(key, 0L);
    }

    @Override
    public @Nullable String[] list(String path) {
        String key = key(path);
        if (key == null) {
            return null;
        }
        List<String> names = contents.children.get(key);
        if (names != null) {
            return names.toArray(String[]::new);
        }
        if (contents.files.containsKey(key)) {
            return new String[] { key.substring(key.lastIndexOf('/') + 1) };
        }
        return null;
    }

    @Override
    protected @Nullable InputChannel openInputChannel(String path) throws IOException {
        String key = key(path);
        byte[] file = key == null ? null : contents.files.get(key);
        return file == null ? null : new InputStreamChannel(() -> new ByteArrayInputStream(file));
    }
}
