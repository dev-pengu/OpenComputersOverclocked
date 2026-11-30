package io.pengudev.opencomputers.server.fs;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.fs.FileSystem;
import io.pengudev.opencomputers.api.fs.Label;
import io.pengudev.opencomputers.api.module.FileSystemAPI;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.server.component.FileSystemComponent;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.forgespi.language.IModFileInfo;

import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.FileSystemAlreadyExistsException;
import java.nio.file.FileSystemNotFoundException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;

/** Implementation of the file system API module. */
public final class FileSystemAPIImpl implements FileSystemAPI {

    public static final FileSystemAPIImpl INSTANCE = new FileSystemAPIImpl();

    /** Folder in the world save that holds the contents of hard drives and floppies. */
    public static final String SAVE_FOLDER = "opencomputers";

    private FileSystemAPIImpl() {}

    // ----------------------------------------------------------------------- //

    @Override
    public @Nullable FileSystem fromClass(Class<?> clazz, String domain, String root) {
        String[] segments = ("assets/" + domain + "/" + root.trim()).split("/");
        segments = Arrays.stream(segments).filter(s -> !s.isEmpty()).toArray(String[]::new);
        Path path = findInModFile(clazz, segments);
        if (path == null) {
            path = findOnClassPath(clazz, "/" + String.join("/", segments) + "/");
        }
        return path != null && Files.isDirectory(path) ? new PathFileSystem(path) : null;
    }

    /**
     * Finds the folder in the mod file the class was loaded from. In a running game mods live in
     * (virtual) jar file systems, which is what this handles.
     */
    private static @Nullable Path findInModFile(Class<?> clazz, String[] segments) {
        ModList modList = ModList.get();
        if (modList == null) {
            return null;
        }
        String classFile = clazz.getName().replace('.', '/') + ".class";
        for (IModFileInfo info : modList.getModFiles()) {
            var file = info.getFile();
            if (Files.exists(file.findResource(classFile.split("/")))) {
                Path path = file.findResource(segments);
                return Files.isDirectory(path) ? path : null;
            }
        }
        return null;
    }

    /** Fallback outside of FML, e.g. in unit tests: look the folder up as a class path resource. */
    private static @Nullable Path findOnClassPath(Class<?> clazz, String resource) {
        URL url = clazz.getResource(resource);
        if (url == null) {
            return null;
        }
        try {
            URI uri = url.toURI();
            try {
                return Path.of(uri);
            } catch (FileSystemNotFoundException e) {
                // An archive that hasn't been opened as a file system yet.
                try {
                    java.nio.file.FileSystems.newFileSystem(uri, Map.of());
                } catch (FileSystemAlreadyExistsException ignored) {}
                return Path.of(uri);
            }
        } catch (URISyntaxException | IOException | IllegalArgumentException e) {
            OpenComputers.log().warn("Failed locating file system resource {}.", url, e);
            return null;
        }
    }

    @Override
    public @Nullable FileSystem fromSaveDirectory(String root, long capacity, boolean buffered) {
        MinecraftServer server = OpenComputers.getMinecraftServer();
        if (server == null) {
            return null;
        }
        return fromSaveDirectory(
                server.getWorldPath(LevelResource.ROOT).resolve(SAVE_FOLDER), root, capacity, buffered);
    }

    /**
     * Creates a file system in the specified folder, which normally is the {@link #SAVE_FOLDER} in
     * the world.
     */
    public static @Nullable FileSystem fromSaveDirectory(
                                                         Path saveFolder, String root, long capacity,
                                                         boolean buffered) {
        try {
            Path path = FileSystems.resolve(saveFolder, root);
            if (path.equals(saveFolder.normalize())) {
                throw new IOException("file system root must not be empty");
            }
            if (Files.exists(path) && !Files.isDirectory(path)) {
                Files.delete(path);
            }
            Files.createDirectories(path);
            return buffered ? new BufferedFileSystem(path, capacity) : new ReadWriteFileSystem(path, capacity);
        } catch (IOException e) {
            OpenComputers.log().error("Failed creating file system '{}' in {}.", root, saveFolder, e);
            return null;
        }
    }

    @Override
    public FileSystem fromMemory(long capacity) {
        return new RamFileSystem(capacity);
    }

    @Override
    public @Nullable FileSystem fromComputerCraft(Object mount) {
        if (!Constants.Integrations.isModLoaded(Constants.Integrations.COMPUTERCRAFT)) {
            return null;
        }
        return ComputerCraftFileSystems.from(mount);
    }

    @Override
    public FileSystem asReadOnly(FileSystem fileSystem) {
        return fileSystem.isReadOnly() ? fileSystem : new ReadOnlyWrapper(fileSystem);
    }

    @Override
    public @Nullable ManagedEnvironment asManagedEnvironment(
                                                             FileSystem fileSystem, Label label, EnvironmentHost host,
                                                             String accessSound, int speed) {
        if (fileSystem == null) {
            return null;
        }
        // The API speed is in [1, 6]; the component uses it as an index.
        return new FileSystemComponent(fileSystem, label, host, accessSound, speed - 1);
    }

    @Override
    public @Nullable ManagedEnvironment asManagedEnvironment(
                                                             FileSystem fileSystem, String label, EnvironmentHost host,
                                                             String accessSound, int speed) {
        return asManagedEnvironment(fileSystem, new ReadOnlyLabel(label), host, accessSound, speed);
    }
}
