package io.pengudev.opencomputers.server.fs;

import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.FileSystemConfig;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/** Shared helpers for the file system implementations. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class FileSystems {

    // Worst case we're on Windows or a FAT32 partition. '/' is the separator; '\' must have been converted to it
    // before a path reaches a file system.
    private static final String INVALID_CHARS = "\\:*?\"<>|";

    private static volatile Boolean caseInsensitive;

    public static int fileCost() {
        return ConfigModules.get(FileSystemConfig.class).fileCost;
    }

    public static boolean isValidFilename(String name) {
        for (int i = 0; i < name.length(); i++) {
            if (INVALID_CHARS.indexOf(name.charAt(i)) >= 0) {
                return false;
            }
        }
        return true;
    }

    /** Returns the path if it contains no characters some host file systems can't handle. */
    public static String validatePath(String path) throws IOException {
        if (!isValidFilename(path)) {
            throw new IOException("path contains invalid characters");
        }
        return path;
    }

    /** Splits a path into its non-empty segments, e.g. {@code "/a//b/"} into {@code ["a", "b"]}. */
    static String[] segments(String path) throws IOException {
        return java.util.Arrays.stream(validatePath(path).split("/")).filter(s -> !s.isEmpty()).toArray(String[]::new);
    }

    /**
     * Resolves a file system path below a root directory, refusing anything that would escape it (e.g. via
     * {@code ..}). Paths are normally cleaned by the file system component, but file systems can also be used
     * directly through the API.
     */
    static Path resolve(Path root, String path) throws IOException {
        Path resolved = root;
        for (String segment : segments(path)) {
            resolved = resolved.resolve(segment);
        }
        resolved = resolved.normalize();
        if (!resolved.startsWith(root.normalize())) {
            throw new IOException("path leaves the file system: " + path);
        }
        return resolved;
    }

    /**
     * Whether the host file system is case insensitive, determined once by creating a probe file in the specified
     * directory. Buffered file systems need this to avoid creating files that collide on disk.
     */
    static boolean isCaseInsensitive(Path probeDirectory) {
        if (ConfigModules.get(FileSystemConfig.class).forceCaseInsensitive) {
            return true;
        }
        Boolean result = caseInsensitive;
        if (result == null) {
            synchronized (FileSystems.class) {
                result = caseInsensitive;
                if (result == null) {
                    result = probeCaseInsensitive(probeDirectory);
                    caseInsensitive = result;
                }
            }
        }
        return result;
    }

    private static boolean probeCaseInsensitive(Path directory) {
        String uuid = UUID.randomUUID().toString();
        Path lowerCase = directory.resolve(uuid + "oc_rox");
        Path upperCase = directory.resolve(uuid + "OC_ROX");
        try {
            Files.createDirectories(directory);
            Files.deleteIfExists(lowerCase);
            Files.deleteIfExists(upperCase);
            Files.createFile(lowerCase);
            boolean insensitive = Files.exists(upperCase);
            Files.deleteIfExists(lowerCase);
            return insensitive;
        } catch (IOException | SecurityException e) {
            // Assuming case insensitive is always safe.
            OpenComputers.log().warn("Couldn't determine if file system is case sensitive, falling back to " +
                    "insensitive.", e);
            return true;
        }
    }
}
