package io.pengudev.opencomputers.server.fs;

import io.pengudev.opencomputers.api.fs.FileSystem;
import io.pengudev.opencomputers.api.fs.Handle;
import io.pengudev.opencomputers.api.fs.Mode;

import net.minecraft.nbt.CompoundTag;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static io.pengudev.opencomputers.server.fs.FsTestUtil.read;
import static io.pengudev.opencomputers.server.fs.FsTestUtil.readAll;
import static io.pengudev.opencomputers.server.fs.FsTestUtil.write;
import static org.junit.jupiter.api.Assertions.*;

class RamFileSystemTest extends WritableFileSystemContract {

    @Override
    protected FileSystem create(long capacity) {
        return new RamFileSystem(capacity);
    }

    @Test
    void contentsSurviveSavingAndLoading() throws IOException {
        FileSystem fs = create(LARGE);
        fs.makeDirectory("dir");
        write(fs, "dir/file", "persisted");
        CompoundTag nbt = new CompoundTag();
        fs.save(nbt);

        FileSystem loaded = create(LARGE);
        loaded.load(nbt);

        assertEquals("persisted", read(loaded, "dir/file"));
        assertEquals(fs.spaceUsed(), loaded.spaceUsed());
        assertEquals(fs.lastModified("dir/file"), loaded.lastModified("dir/file"));
    }

    @Test
    void openHandlesSurviveSavingAndLoading() throws IOException {
        FileSystem fs = create(LARGE);
        write(fs, "in", "0123456789");
        int reader = fs.open("in", Mode.Read);
        fs.getHandle(reader).seek(4);
        int writer = fs.open("out", Mode.Write);
        fs.getHandle(writer).write("abc".getBytes(StandardCharsets.UTF_8));
        CompoundTag nbt = new CompoundTag();
        fs.save(nbt);

        FileSystem loaded = create(LARGE);
        loaded.load(nbt);

        assertEquals("456789", readAll(loaded.getHandle(reader)), "reader continues where it was");
        Handle restoredWriter = loaded.getHandle(writer);
        restoredWriter.write("def".getBytes(StandardCharsets.UTF_8));
        restoredWriter.close();
        assertEquals("abcdef", read(loaded, "out"), "writer appends");
    }

    @Test
    void loadedContentsMayExceedCapacity() throws IOException {
        FileSystem fs = create(LARGE);
        write(fs, "big", "x".repeat(5000));
        CompoundTag nbt = new CompoundTag();
        fs.save(nbt);

        FileSystem small = create(100);
        small.load(nbt);

        assertEquals(5000, small.size("big"));
        assertTrue(small.spaceUsed() > small.spaceTotal());
    }

    @Test
    void closingClearsContents() throws IOException {
        FileSystem fs = create(LARGE);
        write(fs, "tmp", "gone soon");

        fs.close();

        assertFalse(fs.exists("tmp"));
        assertEquals(fileCost(), fs.spaceUsed());
    }

    @Test
    void fileOpenForWritingCannotBeOpenedTwiceOrDeleted() throws IOException {
        FileSystem fs = create(LARGE);
        Handle writer = fs.getHandle(fs.open("f", Mode.Write));

        assertThrows(java.io.FileNotFoundException.class, () -> fs.open("f", Mode.Append));
        assertFalse(fs.delete("f"));

        writer.close();
        assertTrue(fs.delete("f"));
    }

    @Test
    void readersSeeDataWrittenWhileOpen() throws IOException {
        FileSystem fs = create(LARGE);
        Handle writer = fs.getHandle(fs.open("f", Mode.Write));
        writer.write("ab".getBytes(StandardCharsets.UTF_8));
        Handle reader = fs.getHandle(fs.open("f", Mode.Read));

        writer.write("cd".getBytes(StandardCharsets.UTF_8));

        assertEquals("abcd", readAll(reader));
    }

    @Test
    void seekingPastEndOfWriteHandleFillsWithZeros() throws IOException {
        FileSystem fs = create(LARGE);
        Handle writer = fs.getHandle(fs.open("f", Mode.Write));
        writer.write(new byte[] { 1 });
        writer.seek(3);
        writer.write(new byte[] { 2 });
        writer.close();

        Handle reader = fs.getHandle(fs.open("f", Mode.Read));
        byte[] data = new byte[8];
        assertEquals(4, reader.read(data));
        assertArrayEquals(new byte[] { 1, 0, 0, 2 }, java.util.Arrays.copyOf(data, 4));
    }

    @Test
    void cannotMoveDirectoryIntoItselfOrReplaceNonEmptyDirectory() throws IOException {
        FileSystem fs = create(LARGE);
        fs.makeDirectory("a");
        fs.makeDirectory("a/b");
        fs.makeDirectory("c");
        write(fs, "c/keep", "x");
        fs.makeDirectory("d");

        assertFalse(fs.rename("a", "a/b/a"));
        assertFalse(fs.rename("d", "c"), "the target directory is not empty");
        assertEquals("x", read(fs, "c/keep"));
    }

    @Test
    void renamingMissingSourceFails() {
        FileSystem fs = create(LARGE);

        assertThrows(java.io.FileNotFoundException.class, () -> fs.rename("missing", "x"));
    }
}
