package io.pengudev.opencomputers.server.fs;

import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.fs.Mode;

import net.minecraft.nbt.CompoundTag;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.DirectoryNotEmptyException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Writable file system backed by a folder in the save directory, but kept in memory while in use: the folder is
 * read when the file system is loaded, and changes are written back (in the background) whenever the world is
 * saved. This keeps the files in sync with the computer's state if the game crashes.
 */
public final class BufferedFileSystem extends VirtualFileSystem {

    private static final ExecutorService SAVER = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "OpenComputers-FileSystem");
        thread.setDaemon(true);
        return thread;
    });

    private static final List<Future<?>> PENDING = new ArrayList<>();

    private final Path fileRoot;
    private final boolean caseInsensitive;

    // Files deleted since the last save, with the time of deletion, so they can be removed from disk.
    private final Map<String, Long> deletions = new HashMap<>();

    private Future<?> saving;

    public BufferedFileSystem(Path fileRoot, long capacity) {
        super(capacity);
        this.fileRoot = fileRoot;
        Path parent = fileRoot.getParent();
        this.caseInsensitive = FileSystems.isCaseInsensitive(parent != null ? parent : fileRoot);
    }

    /** Waits for all background saves to finish. Called when the server stops. */
    public static void awaitPendingSaves() {
        List<Future<?>> pending;
        synchronized (PENDING) {
            pending = new ArrayList<>(PENDING);
            PENDING.clear();
        }
        for (Future<?> future : pending) {
            awaitSave(future);
        }
    }

    private static void awaitSave(Future<?> future) {
        try {
            future.get(120, TimeUnit.SECONDS);
        } catch (TimeoutException e) {
            OpenComputers.log().warn("Waiting for a file system to save took two minutes! Aborting.");
        } catch (CancellationException ignored) {} catch (ExecutionException e) {
            OpenComputers.log().error("Failed saving a file system.", e.getCause());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // ----------------------------------------------------------------------- //

    /**
     * On case insensitive host file systems, map segments to existing names that only differ in case, so that we
     * never create two files that would collide on disk.
     */
    @Override
    protected String[] segments(String path) throws IOException {
        String[] parts = super.segments(path);
        if (!caseInsensitive) {
            return parts;
        }
        VirtualObject node = root;
        for (int i = 0; i < parts.length; i++) {
            if (!(node instanceof VirtualDirectory directory)) {
                break;
            }
            VirtualObject next = null;
            for (Map.Entry<String, VirtualObject> entry : directory.children.entrySet()) {
                if (entry.getKey().equalsIgnoreCase(parts[i])) {
                    parts[i] = entry.getKey();
                    next = entry.getValue();
                    break;
                }
            }
            node = next;
        }
        return parts;
    }

    @Override
    protected boolean deleteEntry(String path) {
        if (super.deleteEntry(path)) {
            deletions.put(path, System.currentTimeMillis());
            return true;
        }
        return false;
    }

    @Override
    protected boolean renameEntry(String from, String to) throws FileNotFoundException {
        if (super.renameEntry(from, to)) {
            deletions.put(from, System.currentTimeMillis());
            return true;
        }
        return false;
    }

    // ----------------------------------------------------------------------- //

    @Override
    protected boolean storesContentsInNbt() {
        return false;
    }

    @Override
    protected void loadContents(CompoundTag nbt) {
        Future<?> pending;
        synchronized (this) {
            pending = saving;
        }
        if (pending != null) {
            awaitSave(pending);
        }
        synchronized (this) {
            loadFiles();
        }
    }

    @Override
    protected void saveContents(CompoundTag nbt) {
        Future<?> future = SAVER.submit(this::saveFiles);
        saving = future;
        synchronized (PENDING) {
            PENDING.removeIf(Future::isDone);
            PENDING.add(future);
        }
    }

    private void loadFiles() {
        try {
            if (!Files.isDirectory(fileRoot) || isEmptyDirectory(fileRoot)) {
                Files.deleteIfExists(fileRoot);
                return;
            }
            loadDirectory("", fileRoot);
        } catch (IOException e) {
            OpenComputers.log().error("Failed loading file system from {}.", fileRoot, e);
        }
    }

    private void loadDirectory(String path, Path directory) throws IOException {
        makeDirectory(path);
        try (DirectoryStream<Path> children = Files.newDirectoryStream(directory)) {
            for (Path child : children) {
                String name = child.getFileName().toString();
                if (!FileSystems.isValidFilename(name)) {
                    continue;
                }
                String childPath = path + name;
                if (Files.isDirectory(child)) {
                    loadDirectory(childPath + "/", child);
                } else if (!exists(childPath) || !isDirectory(childPath)) {
                    loadFile(childPath, child);
                }
            }
        }
        setLastModified(path, Files.getLastModifiedTime(directory).toMillis());
    }

    private void loadFile(String path, Path file) throws IOException {
        OutputHandle handle = openOutputHandle(0, path, Mode.Write);
        if (handle == null) {
            return; // The file is open for writing.
        }
        try (InputStream in = Files.newInputStream(file)) {
            byte[] buffer = new byte[8 * 1024];
            int read;
            while ((read = in.read(buffer)) >= 0) {
                if (read > 0) {
                    handle.write(read == buffer.length ? buffer : java.util.Arrays.copyOf(buffer, read));
                }
            }
        } catch (NoSuchFileException ignored) {
            // The file got deleted in the meantime.
        } finally {
            handle.close();
        }
        setLastModified(path, Files.getLastModifiedTime(file).toMillis());
    }

    private synchronized void saveFiles() {
        try {
            for (Map.Entry<String, Long> deletion : deletions.entrySet()) {
                Path file = FileSystems.resolve(fileRoot, deletion.getKey());
                if (!file.equals(fileRoot) && Files.exists(file) && isOlderThan(file, deletion.getValue())) {
                    deleteRecursively(file);
                }
            }
            deletions.clear();

            String[] rootEntries = list("");
            if (rootEntries == null || rootEntries.length == 0) {
                try {
                    Files.deleteIfExists(fileRoot);
                } catch (DirectoryNotEmptyException ignored) {
                    // Only files we don't know about are left; leave them alone.
                }
            } else {
                saveDirectory("");
            }
        } catch (IOException e) {
            OpenComputers.log().error("Failed saving file system to {}.", fileRoot, e);
        }
    }

    /** Writes the directory's changed files to disk. Returns whether anything changed. */
    private boolean saveDirectory(String path) throws IOException {
        Path directory = FileSystems.resolve(fileRoot, path);
        Files.createDirectories(directory);
        boolean changed = false;
        String[] children = list(path);
        if (children != null) {
            for (String child : children) {
                String childPath = path + child;
                if (isDirectory(childPath)) {
                    changed |= saveDirectory(childPath);
                    continue;
                }
                Path file = directory.resolve(child);
                long time = lastModified(childPath);
                if (time == 0 || !Files.exists(file) || isOlderThan(file, time)) {
                    byte[] contents = contentsOf(childPath);
                    if (contents != null) {
                        Files.write(file, contents);
                        Files.setLastModifiedTime(file, FileTime.fromMillis(time));
                        changed = true;
                    }
                }
            }
        }
        if (changed) {
            Files.setLastModifiedTime(directory, FileTime.fromMillis(lastModified(path)));
        }
        return changed;
    }

    private byte[] contentsOf(String path) throws IOException {
        VirtualObject object = root.get(segments(path), 0);
        return object instanceof VirtualFile file ? file.contents() : null;
    }

    private static boolean isOlderThan(Path file, long time) throws IOException {
        return Files.getLastModifiedTime(file).toMillis() < time;
    }

    private static boolean isEmptyDirectory(Path directory) throws IOException {
        try (DirectoryStream<Path> children = Files.newDirectoryStream(directory)) {
            return !children.iterator().hasNext();
        }
    }

    private static void deleteRecursively(Path path) throws IOException {
        try (var files = Files.walk(path)) {
            for (Path file : files.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(file);
            }
        }
    }
}
