package io.pengudev.opencomputers.server.fs;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

class ArchiveFileSystemTest {

    private static ArchiveFileSystem archive(String... namesAndContents) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            for (int i = 0; i < namesAndContents.length; i += 2) {
                zip.putNextEntry(new ZipEntry(namesAndContents[i]));
                zip.write(namesAndContents[i + 1].getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        }
        return new ArchiveFileSystem(ArchiveFileSystem.read(new ByteArrayInputStream(bytes.toByteArray())));
    }

    @Test
    void listsFilesAndDirectories() throws IOException {
        ArchiveFileSystem fs = archive("init.lua", "x", "lib/tools/programLocations.lua", "yy", ".prop", "z");
        assertArrayEquals(new String[] { ".prop", "init.lua", "lib/" }, sorted(fs.list("/")));
        assertArrayEquals(new String[] { "tools/" }, fs.list("lib"));
        assertArrayEquals(new String[] { "programLocations.lua" }, fs.list("/lib/tools/"));
        assertTrue(fs.isDirectory("lib/tools"));
        assertFalse(fs.isDirectory("init.lua"));
        assertTrue(fs.exists("lib/tools/programLocations.lua"));
        assertFalse(fs.exists("lib/tools/programlocations.lua"));
        assertEquals(2, fs.size("lib/tools/programLocations.lua"));
        assertEquals(4, fs.spaceUsed());
        assertNull(fs.list("missing"));
    }

    @Test
    void isReadOnly() throws IOException {
        ArchiveFileSystem fs = archive("a.txt", "hello");
        assertTrue(fs.isReadOnly());
        assertFalse(fs.delete("a.txt"));
        assertFalse(fs.makeDirectory("b"));
    }

    private static String[] sorted(String[] names) {
        String[] copy = names.clone();
        Arrays.sort(copy);
        return copy;
    }
}
