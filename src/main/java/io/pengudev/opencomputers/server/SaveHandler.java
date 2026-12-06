package io.pengudev.opencomputers.server;

import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.server.fs.FileSystemAPIImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.event.level.ChunkDataEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryNotEmptyException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.*;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/**
 * Stores large state (e.g. a computer's {@code /tmp}, and Lua state) in files of its own instead of
 * the block entity's NBT, so chunk data stays small
 *
 * <p>
 * Files live in {@code <world>/opencomputers/state/<dimension namespace>/<dimension
 * path>/<chunkX>.<chunkZ>/<name>}. The dimension and chunk are recorded in the owner's NBT when
 * saving, because the owner's position isn't known yet when it loads (and it may have been moved
 * since).
 *
 * <p>
 * Writes happen in the background, one at a time, and are atomic: data is written to a temporary
 * file which then replaces the old one, so a crash mid-write leaves the previous version intact.
 * Loading waits for a pending write of the same file.
 *
 * <p>
 * Cleanup: after a chunk save, files in that chunk's folder that weren't written (or {@link #retain
 * retained}) since its last save, and that the saved chunk data doesn't refer to, belong to owners
 * that were destroyed or moved, and are deleted. Owners record the names of their files in their
 * NBT, so files of owners that saved their NBT without rewriting their files (e.g. servers in a rack
 * that hasn't ticked yet, so they don't exist) are kept. This assumes owners are saved with their
 * chunk, i.e. are (in) block entities. Owners saved elsewhere (e.g. entities, which have their own
 * storage) must not share these folders. Empty file system folders in the save folder are removed
 * when the world saves.
 */
public final class SaveHandler {

    public static final SaveHandler INSTANCE = new SaveHandler(SaveHandler::defaultRoot);

    private static final String TAG_DIMENSION = "dimension";
    private static final String TAG_CHUNK_X = "chunkX";
    private static final String TAG_CHUNK_Z = "chunkZ";
    private static final String TAG_FILES = "externalStates";

    // Names become file names, so keep them to characters that are safe everywhere.
    private static final Pattern SAFE_NAME = Pattern.compile("[A-Za-z0-9_.-]+");

    // File system folders are named after the address of their node.
    private static final Pattern UUID = Pattern.compile(
            "[a-fA-F0-9]{8}-[a-fA-F0-9]{4}-[a-fA-F0-9]{4}-[a-fA-F0-9]{4}-[a-fA-F0-9]{12}");

    // How long an empty file system folder is kept, in case it's in use. Unbuffered file systems
    // touch their
    // folder when saving to keep it alive.
    static final long EMPTY_FOLDER_GRACE_MILLIS = 60 * 1000;

    private static final ExecutorService WRITER = Executors.newSingleThreadExecutor(
            runnable -> {
                Thread thread = new Thread(runnable, "OpenComputers-SaveHandler");
                thread.setDaemon(true);
                return thread;
            });

    private final Supplier<@Nullable Path> root;
    private final Map<String, Future<?>> pending = new ConcurrentHashMap<>();

    // Names saved or retained per location since its chunk was last saved.
    private final Map<Location, Set<String>> live = new ConcurrentHashMap<>();

    /**
     * @param root the folder to store state in, or a supplier returning null while there is no world
     */
    public SaveHandler(Supplier<@Nullable Path> root) {
        this.root = root;
    }

    private static @Nullable Path defaultRoot() {
        MinecraftServer server = OpenComputers.getMinecraftServer();
        return server == null ? null : server
                .getWorldPath(LevelResource.ROOT)
                .resolve(FileSystemAPIImpl.SAVE_FOLDER)
                .resolve("state");
    }

    public record Location(ResourceLocation dimension, ChunkPos chunk) {

        public static @Nullable Location of(EnvironmentHost host) {
            Level level = host.level();
            if (level == null || level.isClientSide()) {
                return null;
            }
            BlockPos pos = BlockPos.containing(host.xPosition(), host.yPosition(), host.zPosition());
            return new Location(level.dimension().location(), new ChunkPos(pos));
        }
    }

    // ----------------------------------------------------------------------- //

    /**
     * Saves the data to the file with the specified name at the location, in the background. The
     * location is recorded in the owner's NBT, which must be passed to {@link #load} later.
     *
     * @param ownerNbt the NBT of the owner of the data, e.g. the machine
     * @param name     a unique name, e.g. the address of the owner's node plus a suffix
     */
    public void scheduleSave(Location location, CompoundTag ownerNbt, String name, CompoundTag data) {
        checkName(name);
        ownerNbt.putString(TAG_DIMENSION, location.dimension().toString());
        ownerNbt.putInt(TAG_CHUNK_X, location.chunk().x);
        ownerNbt.putInt(TAG_CHUNK_Z, location.chunk().z);
        ListTag files = ownerNbt.getList(TAG_FILES, Tag.TAG_STRING);
        if (!files.contains(StringTag.valueOf(name))) {
            files.add(StringTag.valueOf(name));
        }
        ownerNbt.put(TAG_FILES, files);

        byte[] bytes;
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            NbtIo.writeCompressed(data, out);
            bytes = out.toByteArray();
        } catch (IOException e) {
            OpenComputers.log().warn("Failed serializing state '{}'.", name, e);
            return;
        }
        Path folder = folder(location);
        if (folder == null) {
            OpenComputers.log().warn("Not saving state '{}': there is no world.", name);
            return;
        }
        markLive(location, name);
        // Writes are submitted in order to a single thread, so the latest save of a file always wins.
        pending.put(name, WRITER.submit(() -> write(folder.resolve(name), bytes)));
    }

    /**
     * Keeps a file without writing it, e.g. when an owner skips saving because it's busy. Otherwise
     * the file would be deleted as orphaned once the chunk finishes saving.
     */
    public void retain(Location location, String name) {
        checkName(name);
        markLive(location, name);
    }

    private void markLive(Location location, String name) {
        live.computeIfAbsent(location, key -> ConcurrentHashMap.newKeySet()).add(name);
    }

    /**
     * Called after the chunk at the location was saved: deletes the files in its folder that no owner
     * wrote or retained while it saved.
     */
    public void chunkSaved(Location location) {
        chunkSaved(location, Set.of());
    }

    /**
     * Called after the chunk at the location was saved: deletes the files in its folder that no owner
     * wrote or retained while it saved, and that the saved data doesn't refer to.
     */
    public void chunkSaved(Location location, Set<String> referenced) {
        Set<String> names = live.remove(location);
        Set<String> keep = new HashSet<>(referenced);
        if (names != null) {
            keep.addAll(names);
        }
        Path folder = folder(location);
        if (folder != null) {
            // Queued behind the writes, so files written for this save exist when the sweep runs.
            WRITER.submit(() -> sweep(folder, keep));
        }
    }

    @SubscribeEvent
    public void onChunkSave(ChunkDataEvent.Save e) {
        if (e.getLevel() instanceof Level level && !level.isClientSide()) {
            chunkSaved(new Location(level.dimension().location(), e.getChunk().getPos()),
                    referencedNames(e.getData().getList("block_entities", Tag.TAG_COMPOUND)));
        }
    }

    /** The names of the files the owners in the NBT refer to, at any depth (e.g. in items in items). */
    static Set<String> referencedNames(Tag nbt) {
        Set<String> names = new HashSet<>();
        collectReferencedNames(nbt, names);
        return names;
    }

    private static void collectReferencedNames(Tag nbt, Set<String> names) {
        if (nbt instanceof CompoundTag compound) {
            for (String key : compound.getAllKeys()) {
                Tag value = compound.get(key);
                if (key.equals(TAG_FILES) && value instanceof ListTag files) {
                    for (int i = 0; i < files.size(); i++) {
                        names.add(files.getString(i));
                    }
                } else if (value instanceof CompoundTag || value instanceof ListTag) {
                    collectReferencedNames(value, names);
                }
            }
        } else if (nbt instanceof ListTag list &&
                (list.getElementType() == Tag.TAG_COMPOUND || list.getElementType() == Tag.TAG_LIST)) {
                    for (Tag element : list) {
                        collectReferencedNames(element, names);
                    }
                }
    }

    /** Removes empty file system folders once the world saves. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onLevelSave(LevelEvent.Save e) {
        Path stateRoot = root.get();
        if (stateRoot != null && stateRoot.getParent() != null) {
            Path saveFolder = stateRoot.getParent();
            WRITER.submit(() -> cleanEmptyFileSystemFolders(saveFolder, System.currentTimeMillis()));
        }
    }

    /**
     * Loads the data saved under the name for the owner whose NBT is passed. Returns an empty tag if
     * there is no saved data, or it can't be read.
     */
    public CompoundTag load(CompoundTag ownerNbt, String name) {
        checkName(name);
        if (!ownerNbt.contains(TAG_DIMENSION, Tag.TAG_STRING)) {
            return new CompoundTag();
        }
        ResourceLocation dimension = ResourceLocation.tryParse(ownerNbt.getString(TAG_DIMENSION));
        if (dimension == null) {
            return new CompoundTag();
        }
        Location location = new Location(
                dimension, new ChunkPos(ownerNbt.getInt(TAG_CHUNK_X), ownerNbt.getInt(TAG_CHUNK_Z)));

        // Wait for the latest write of the file, so we never load an outdated version.
        Future<?> write = pending.remove(name);
        if (write != null) {
            await(write);
        }

        Path folder = folder(location);
        if (folder == null) {
            return new CompoundTag();
        }
        Path file = folder.resolve(name);
        if (!Files.exists(file)) {
            return new CompoundTag();
        }
        try {
            return NbtIo.readCompressed(new ByteArrayInputStream(Files.readAllBytes(file)));
        } catch (IOException | RuntimeException e) {
            OpenComputers.log()
                    .warn(
                            "There was an error trying to restore state from external data at {}. This " +
                                    "indicates that data was somehow corrupted.",
                            file,
                            e);
            return new CompoundTag();
        }
    }

    /**
     * Writes a file that isn't tied to a chunk (e.g. the contents of unmanaged drives) on the writer
     * thread, atomically like states. The latest write of a file wins.
     */
    public void scheduleWrite(Path file, byte[] bytes) {
        pending.put(file.toAbsolutePath().toString(), WRITER.submit(() -> write(file, bytes)));
    }

    /**
     * Reads a file written with {@link #scheduleWrite}, waiting for a pending write of it first.
     * Returns null if the file doesn't exist.
     */
    public byte @Nullable [] read(Path file) throws IOException {
        Future<?> write = pending.remove(file.toAbsolutePath().toString());
        if (write != null) {
            await(write);
        }
        return Files.exists(file) ? Files.readAllBytes(file) : null;
    }

    /** Waits for all pending writes and cleanups. Called when the server stops. */
    public void awaitPendingSaves() {
        // Tasks run in order on a single thread, so once this one ran, everything submitted before it
        // has too.
        await(WRITER.submit(() -> {}));
        pending.clear();
    }

    // ----------------------------------------------------------------------- //

    private @Nullable Path folder(Location location) {
        Path base = root.get();
        if (base == null) {
            return null;
        }
        ResourceLocation dimension = location.dimension();
        return base.resolve(dimension.getNamespace())
                .resolve(dimension.getPath().replace('/', '_'))
                .resolve(location.chunk().x + "." + location.chunk().z);
    }

    private static void checkName(String name) {
        if (!SAFE_NAME.matcher(name).matches()) {
            throw new IllegalArgumentException("invalid state name: " + name);
        }
    }

    private static void write(Path file, byte[] bytes) {
        try {
            Files.createDirectories(file.getParent());
            Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
            Files.write(temporary, bytes);
            try {
                Files.move(
                        temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            OpenComputers.log().warn("Error saving auxiliary state data to '{}'.", file, e);
        }
    }

    /**
     * Deletes the files in the folder not in {@code keep}, and the folder itself if it ends up empty.
     */
    static void sweep(Path folder, Set<String> keep) {
        if (!Files.isDirectory(folder)) {
            return;
        }
        try (DirectoryStream<Path> files = Files.newDirectoryStream(folder)) {
            for (Path file : files) {
                if (Files.isRegularFile(file) && !keep.contains(file.getFileName().toString())) {
                    OpenComputers.log().debug("Deleting orphaned state {}.", file);
                    Files.deleteIfExists(file);
                }
            }
        } catch (IOException e) {
            OpenComputers.log().warn("Failed cleaning up state data in {}.", folder, e);
            return;
        }
        deleteIfEmpty(folder);
    }

    /**
     * Deletes empty file system folders (named like node addresses) in the save folder that weren't
     * modified for a while, so folders of file systems in use aren't removed.
     */
    static void cleanEmptyFileSystemFolders(Path saveFolder, long now) {
        if (!Files.isDirectory(saveFolder)) {
            return;
        }
        try (DirectoryStream<Path> folders = Files.newDirectoryStream(saveFolder)) {
            for (Path folder : folders) {
                if (Files.isDirectory(folder) && UUID.matcher(folder.getFileName().toString()).matches() &&
                        now - Files.getLastModifiedTime(folder).toMillis() > EMPTY_FOLDER_GRACE_MILLIS) {
                    deleteIfEmpty(folder);
                }
            }
        } catch (IOException e) {
            OpenComputers.log().warn("Failed cleaning up file system folders in {}.", saveFolder, e);
        }
    }

    private static void deleteIfEmpty(Path folder) {
        try {
            Files.deleteIfExists(folder);
        } catch (DirectoryNotEmptyException ignored) {
            // Still in use.
        } catch (IOException e) {
            OpenComputers.log().warn("Failed deleting folder {}.", folder, e);
        }
    }

    private static void await(Future<?> future) {
        try {
            future.get(120, TimeUnit.SECONDS);
        } catch (TimeoutException e) {
            OpenComputers.log().warn("Waiting for state data to save took two minutes! Aborting.");
        } catch (CancellationException | ExecutionException ignored) {
            // Failures were logged by the writer.
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
