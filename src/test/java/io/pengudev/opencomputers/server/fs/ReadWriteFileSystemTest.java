package io.pengudev.opencomputers.server.fs;

import io.pengudev.opencomputers.api.fs.FileSystem;
import io.pengudev.opencomputers.api.fs.Mode;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static io.pengudev.opencomputers.server.fs.FsTestUtil.write;
import static org.junit.jupiter.api.Assertions.*;

class ReadWriteFileSystemTest extends WritableFileSystemContract {

    @TempDir
    Path saveFolder;

    private int counter;

    @Override
    protected FileSystem create(long capacity) throws IOException {
        Path root = saveFolder.resolve("fs" + counter++);
        Files.createDirectories(root);
        return new ReadWriteFileSystem(root, capacity);
    }

    @Test
    void writesGoStraightToDisk() throws IOException {
        Path root = saveFolder.resolve("drive");
        Files.createDirectories(root);
        FileSystem fs = new ReadWriteFileSystem(root, LARGE);

        write(fs, "file", "direct");

        assertEquals("direct", Files.readString(root.resolve("file")));
    }

    @Test
    void pathsCannotEscapeTheRoot() throws IOException {
        Path root = saveFolder.resolve("drive");
        Files.createDirectories(root);
        Files.writeString(saveFolder.resolve("secret"), "outside");
        FileSystem fs = new ReadWriteFileSystem(root, LARGE);

        assertFalse(fs.exists("../secret"));
        assertThrows(IOException.class, () -> fs.open("../secret", Mode.Read));
        assertThrows(IOException.class, () -> fs.open("../escaped", Mode.Write));
        assertFalse(fs.delete("../secret"));
        assertTrue(Files.exists(saveFolder.resolve("secret")));
        assertFalse(Files.exists(saveFolder.resolve("escaped")));
    }
}
