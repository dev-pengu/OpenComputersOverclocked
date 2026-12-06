package io.pengudev.opencomputers.server.fs;

import io.pengudev.opencomputers.api.fs.FileSystem;
import io.pengudev.opencomputers.testutil.ServerSideExtension;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static io.pengudev.opencomputers.server.fs.FsTestUtil.read;
import static io.pengudev.opencomputers.server.fs.FsTestUtil.write;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerSideExtension.class)
class FileSystemAPIImplTest {

    private final FileSystemAPIImpl api = FileSystemAPIImpl.INSTANCE;

    @TempDir
    Path saveFolder;

    @Test
    void fromClassFindsAssetFolder() throws IOException {
        FileSystem fs = api.fromClass(FileSystemAPIImplTest.class, "oc_test", "lua");

        assertNotNull(fs);
        assertTrue(fs.isReadOnly());
        assertEquals("return \"from class path\"\n", read(fs, "test.lua"));
    }

    @Test
    void fromClassReturnsNullForMissingFolder() {
        assertNull(api.fromClass(FileSystemAPIImplTest.class, "oc_test", "missing"));
    }

    @Test
    void fromSaveDirectoryCreatesBufferedOrDirectFileSystems() throws IOException {
        FileSystem buffered = FileSystemAPIImpl.fromSaveDirectory(saveFolder, "drive-a", 4096, true);
        FileSystem direct = FileSystemAPIImpl.fromSaveDirectory(saveFolder, "drive-b", 4096, false);

        assertInstanceOf(BufferedFileSystem.class, buffered);
        assertInstanceOf(ReadWriteFileSystem.class, direct);
        assertEquals(4096, buffered.spaceTotal());
        write(direct, "f", "x");
        assertTrue(Files.exists(saveFolder.resolve("drive-b/f")));
    }

    @Test
    void fromSaveDirectoryReplacesFileWithFolder() throws IOException {
        Files.writeString(saveFolder.resolve("drive"), "not a folder");

        FileSystem fs = FileSystemAPIImpl.fromSaveDirectory(saveFolder, "drive", 4096, false);

        assertNotNull(fs);
        assertTrue(Files.isDirectory(saveFolder.resolve("drive")));
    }

    @Test
    void fromSaveDirectoryRefusesRootsOutsideSaveFolder() {
        assertNull(FileSystemAPIImpl.fromSaveDirectory(saveFolder, "../outside", 4096, false));
        assertNull(FileSystemAPIImpl.fromSaveDirectory(saveFolder, "", 4096, false));
        assertFalse(Files.exists(saveFolder.resolveSibling("outside")));
    }

    @Test
    void fromSaveDirectoryWithoutServerReturnsNull() {
        assertNull(api.fromSaveDirectory("drive", 4096, true));
    }

    @Test
    void fromMemoryIsWritable() throws IOException {
        FileSystem fs = api.fromMemory(4096);

        write(fs, "tmp", "x");
        assertEquals("x", read(fs, "tmp"));
    }

    @Test
    void asManagedEnvironmentRequiresFileSystem() {
        assertNull(api.asManagedEnvironment(null, "label", null, null, 1));
        assertNotNull(api.asManagedEnvironment(api.fromMemory(4096), "label", null, null, 1));
    }
}
