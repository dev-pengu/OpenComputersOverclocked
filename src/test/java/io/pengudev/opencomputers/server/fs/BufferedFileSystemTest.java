package io.pengudev.opencomputers.server.fs;

import io.pengudev.opencomputers.api.fs.FileSystem;

import net.minecraft.nbt.CompoundTag;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static io.pengudev.opencomputers.server.fs.FsTestUtil.read;
import static io.pengudev.opencomputers.server.fs.FsTestUtil.write;
import static org.junit.jupiter.api.Assertions.*;

class BufferedFileSystemTest extends WritableFileSystemContract {

    @TempDir
    Path saveFolder;

    private int counter;

    @Override
    protected FileSystem create(long capacity) {
        return new BufferedFileSystem(saveFolder.resolve("fs" + counter++), capacity);
    }

    private static void save(FileSystem fs) {
        fs.save(new CompoundTag());
        BufferedFileSystem.awaitPendingSaves();
    }

    @Test
    void changesOnlyReachDiskWhenSaved() throws IOException {
        Path root = saveFolder.resolve("drive");
        FileSystem fs = new BufferedFileSystem(root, LARGE);
        fs.makeDirectory("dir");
        write(fs, "dir/file", "on disk");

        assertFalse(Files.exists(root.resolve("dir/file")), "nothing written before saving");

        save(fs);

        assertEquals("on disk", Files.readString(root.resolve("dir/file")));
    }

    @Test
    void contentsAreLoadedFromDisk() throws IOException {
        Path root = saveFolder.resolve("drive");
        Files.createDirectories(root.resolve("bin"));
        Files.writeString(root.resolve("bin/hello.lua"), "print('hi')");

        FileSystem fs = new BufferedFileSystem(root, LARGE);
        fs.load(new CompoundTag());

        assertEquals("print('hi')", read(fs, "bin/hello.lua"));
        assertEquals(Files.getLastModifiedTime(root.resolve("bin/hello.lua")).toMillis(),
                fs.lastModified("bin/hello.lua"));
    }

    @Test
    void savedContentsCanBeLoadedAgain() throws IOException {
        Path root = saveFolder.resolve("drive");
        FileSystem fs = new BufferedFileSystem(root, LARGE);
        write(fs, "a", "1");
        fs.makeDirectory("d");
        write(fs, "d/b", "2");
        save(fs);

        FileSystem reloaded = new BufferedFileSystem(root, LARGE);
        reloaded.load(new CompoundTag());

        assertEquals("1", read(reloaded, "a"));
        assertEquals("2", read(reloaded, "d/b"));
        assertEquals(fs.spaceUsed(), reloaded.spaceUsed());
    }

    @Test
    void deletionsAndRenamesAreAppliedOnSave() throws IOException {
        Path root = saveFolder.resolve("drive");
        FileSystem fs = new BufferedFileSystem(root, LARGE);
        write(fs, "deleted", "x");
        write(fs, "old", "y");
        // Saving only deletes files on disk older than the deletion; make that unambiguous.
        fs.setLastModified("deleted", 1000);
        fs.setLastModified("old", 1000);
        save(fs);
        assertTrue(Files.exists(root.resolve("deleted")));

        fs.delete("deleted");
        fs.rename("old", "new");
        save(fs);

        assertFalse(Files.exists(root.resolve("deleted")));
        assertFalse(Files.exists(root.resolve("old")));
        assertEquals("y", Files.readString(root.resolve("new"), StandardCharsets.UTF_8));
    }

    @Test
    void emptyFileSystemLeavesNoFolderBehind() throws IOException {
        Path root = saveFolder.resolve("drive");
        Files.createDirectories(root);

        FileSystem fs = new BufferedFileSystem(root, LARGE);
        fs.load(new CompoundTag());
        save(fs);

        assertFalse(Files.exists(root));
    }

    @Test
    @DisabledOnOs(value = OS.WINDOWS, disabledReason = "Windows cannot create a file named bad?name")
    void filesWithInvalidNamesOnDiskAreIgnored() throws IOException {
        Path root = saveFolder.resolve("drive");
        Files.createDirectories(root);
        Files.writeString(root.resolve("ok"), "fine");
        Files.writeString(root.resolve("bad?name"), "skipped"); // Valid on macOS and Linux, not on Windows.

        FileSystem fs = new BufferedFileSystem(root, LARGE);
        fs.load(new CompoundTag());

        assertEquals("fine", read(fs, "ok"));
        assertEquals(1, fs.list("").length);
    }
}
