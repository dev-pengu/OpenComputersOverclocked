package io.pengudev.opencomputers.server.fs;

import io.pengudev.opencomputers.api.fs.FileSystem;
import io.pengudev.opencomputers.api.fs.Handle;
import io.pengudev.opencomputers.api.fs.Mode;
import io.pengudev.opencomputers.testutil.ServerSideExtension;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;

import static io.pengudev.opencomputers.server.fs.FsTestUtil.read;
import static io.pengudev.opencomputers.server.fs.FsTestUtil.readAll;
import static io.pengudev.opencomputers.server.fs.FsTestUtil.write;
import static org.junit.jupiter.api.Assertions.*;

/** Behavior every writable file system shares. Subclasses provide the implementation under test. */
@ExtendWith(ServerSideExtension.class)
abstract class WritableFileSystemContract {

    protected static final long LARGE = 1024 * 1024;

    /** A new, empty file system with the specified capacity. */
    protected abstract FileSystem create(long capacity) throws IOException;

    protected int fileCost() {
        return FileSystems.fileCost();
    }

    @Test
    void writtenFilesCanBeRead() throws IOException {
        FileSystem fs = create(LARGE);

        write(fs, "hello.txt", "Hello, World!");

        assertTrue(fs.exists("hello.txt"));
        assertFalse(fs.isDirectory("hello.txt"));
        assertEquals(13, fs.size("hello.txt"));
        assertEquals("Hello, World!", read(fs, "hello.txt"));
        assertFalse(fs.isReadOnly());
    }

    @Test
    void writeModeTruncatesAndAppendModeAppends() throws IOException {
        FileSystem fs = create(LARGE);
        write(fs, "f", "first");

        write(fs, "f", "second");
        assertEquals("second", read(fs, "f"));

        write(fs, "f", "+more", Mode.Append);
        assertEquals("second+more", read(fs, "f"));
    }

    @Test
    void directoriesListTheirContents() throws IOException {
        FileSystem fs = create(LARGE);
        assertTrue(fs.makeDirectory("dir"));
        assertTrue(fs.makeDirectory("dir/sub"));
        write(fs, "dir/file", "x");

        assertTrue(fs.isDirectory("dir"));
        assertEquals(Set.of("sub/", "file"), Set.of(fs.list("dir")));
        assertEquals(Set.of("dir/"), Set.of(fs.list("")));
        assertNull(fs.list("missing"));
    }

    @Test
    void makeDirectoryNeedsParentAndFailsIfExisting() throws IOException {
        FileSystem fs = create(LARGE);
        fs.makeDirectory("a");

        assertFalse(fs.makeDirectory("a"), "already exists");
        assertFalse(fs.makeDirectory("missing/child"), "parent missing");
    }

    @Test
    void deleteOnlyRemovesFilesAndEmptyDirectories() throws IOException {
        FileSystem fs = create(LARGE);
        fs.makeDirectory("dir");
        write(fs, "dir/file", "x");

        assertFalse(fs.delete("dir"), "not empty");
        assertTrue(fs.delete("dir/file"));
        assertTrue(fs.delete("dir"));
        assertFalse(fs.exists("dir"));
        assertFalse(fs.delete("dir"), "already gone");
    }

    @Test
    void renameMovesFilesAndDirectories() throws IOException {
        FileSystem fs = create(LARGE);
        fs.makeDirectory("a");
        fs.makeDirectory("b");
        write(fs, "a/file", "data");

        assertTrue(fs.rename("a/file", "b/moved"));
        assertFalse(fs.exists("a/file"));
        assertEquals("data", read(fs, "b/moved"));

        assertTrue(fs.rename("b", "c"));
        assertEquals("data", read(fs, "c/moved"));
    }

    @Test
    void renameReplacesExistingFile() throws IOException {
        FileSystem fs = create(LARGE);
        write(fs, "src", "new");
        write(fs, "dst", "old contents");

        assertTrue(fs.rename("src", "dst"));
        assertEquals("new", read(fs, "dst"));
        assertFalse(fs.exists("src"));
    }

    @Test
    void readHandlesSeek() throws IOException {
        FileSystem fs = create(LARGE);
        write(fs, "f", "0123456789");
        int id = fs.open("f", Mode.Read);
        Handle handle = fs.getHandle(id);

        assertEquals(10, handle.length());
        assertEquals(7, handle.seek(7));
        assertEquals("789", readAll(handle));
        assertEquals(2, handle.seek(2), "seeking backwards");
        byte[] two = new byte[2];
        assertEquals(2, handle.read(two));
        assertEquals("23", new String(two, StandardCharsets.UTF_8));
        assertEquals(4, handle.position());
        handle.close();
        assertNull(fs.getHandle(id), "closed handles are released");
    }

    @Test
    void readHandlesCannotWriteAndWriteHandlesCannotRead() throws IOException {
        FileSystem fs = create(LARGE);
        write(fs, "f", "x");
        Handle reader = fs.getHandle(fs.open("f", Mode.Read));
        Handle writer = fs.getHandle(fs.open("g", Mode.Write));

        assertThrows(IOException.class, () -> reader.write(new byte[] { 1 }));
        assertThrows(IOException.class, () -> writer.read(new byte[1]));

        fs.close();
    }

    @Test
    void handlesAreUniqueAndClosedWithFileSystem() throws IOException {
        FileSystem fs = create(LARGE);
        write(fs, "f", "x");
        int a = fs.open("f", Mode.Read);
        int b = fs.open("f", Mode.Read);
        int c = fs.open("g", Mode.Write);

        assertEquals(3, Set.of(a, b, c).size());
        assertTrue(a > 0 && b > 0 && c > 0);

        fs.close();

        assertNull(fs.getHandle(a));
        assertNull(fs.getHandle(c));
    }

    @Test
    void openingMissingFileOrDirectoryForReadingFails() throws IOException {
        FileSystem fs = create(LARGE);
        fs.makeDirectory("dir");

        assertThrows(FileNotFoundException.class, () -> fs.open("missing", Mode.Read));
        assertThrows(FileNotFoundException.class, () -> fs.open("dir", Mode.Read));
        assertThrows(FileNotFoundException.class, () -> fs.open("dir", Mode.Write));
        assertThrows(FileNotFoundException.class, () -> fs.open("bad:name", Mode.Write));
    }

    @Test
    void spaceUsedCountsFileCostAndContents() throws IOException {
        FileSystem fs = create(LARGE);
        long empty = fs.spaceUsed();
        assertEquals(fileCost(), empty, "the root directory costs one file");

        write(fs, "f", "12345");
        assertEquals(empty + fileCost() + 5, fs.spaceUsed());

        fs.makeDirectory("d");
        assertEquals(empty + 2L * fileCost() + 5, fs.spaceUsed());

        fs.delete("f");
        assertEquals(empty + fileCost(), fs.spaceUsed());
        assertEquals(LARGE, fs.spaceTotal());
    }

    @Test
    void writesBeyondCapacityFail() throws IOException {
        FileSystem fs = create(2L * fileCost() + 10);
        Handle handle = fs.getHandle(fs.open("f", Mode.Write));

        handle.write(new byte[10]);
        IOException e = assertThrows(IOException.class, () -> handle.write(new byte[1]));
        assertEquals("not enough space", e.getMessage());

        fs.close();
    }

    @Test
    void creatingFilesAndDirectoriesBeyondCapacityFails() throws IOException {
        FileSystem fs = create(fileCost()); // Room for the root only.

        assertThrows(UncheckedIOException.class, () -> fs.open("f", Mode.Write));
        assertThrows(UncheckedIOException.class, () -> fs.makeDirectory("d"));
    }

    @Test
    void lastModifiedCanBeSet() throws IOException {
        FileSystem fs = create(LARGE);
        write(fs, "f", "x");

        assertTrue(fs.setLastModified("f", 1_600_000_000_000L));

        assertEquals(1_600_000_000_000L, fs.lastModified("f"));
        assertFalse(fs.setLastModified("missing", 1));
    }
}
