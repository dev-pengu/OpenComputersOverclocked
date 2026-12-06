package io.pengudev.opencomputers.server.fs;

import io.pengudev.opencomputers.api.fs.FileSystem;
import io.pengudev.opencomputers.api.fs.Handle;
import io.pengudev.opencomputers.api.fs.Mode;
import io.pengudev.opencomputers.testutil.ServerSideExtension;

import net.minecraft.nbt.CompoundTag;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static io.pengudev.opencomputers.server.fs.FsTestUtil.read;
import static io.pengudev.opencomputers.server.fs.FsTestUtil.readAll;
import static io.pengudev.opencomputers.server.fs.FsTestUtil.write;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerSideExtension.class)
class ReadOnlyFileSystemsTest {

    @TempDir
    Path temp;

    @Test
    void pathFileSystemReadsDirectory() throws IOException {
        Files.createDirectories(temp.resolve("lib"));
        Files.writeString(temp.resolve("lib/a.lua"), "return 1");
        FileSystem fs = new PathFileSystem(temp);

        assertTrue(fs.isReadOnly());
        assertEquals("return 1", read(fs, "lib/a.lua"));
        assertEquals(Set.of("lib/"), Set.of(fs.list("")));
        assertEquals(8, fs.spaceUsed());
        assertEquals(fs.spaceUsed(), fs.spaceTotal());
        assertFalse(fs.makeDirectory("new"));
        assertThrows(FileNotFoundException.class, () -> fs.open("lib/a.lua", Mode.Write));
    }

    @Test
    void pathFileSystemReadsInsideArchives() throws Exception {
        Path jar = temp.resolve("mod.jar");
        try (OutputStream out = Files.newOutputStream(jar); ZipOutputStream zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry("assets/test/lua/"));
            zip.putNextEntry(new ZipEntry("assets/test/lua/bios.lua"));
            zip.write("0123456789".getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        try (var zipFs = java.nio.file.FileSystems.newFileSystem(URI.create("jar:" + jar.toUri()), Map.of())) {
            FileSystem fs = new PathFileSystem(zipFs.getPath("/assets/test/lua"));

            assertEquals(Set.of("bios.lua"), Set.of(fs.list("")));
            assertEquals(10, fs.size("bios.lua"));
            Handle handle = fs.getHandle(fs.open("bios.lua", Mode.Read));
            handle.seek(6);
            assertEquals("6789", readAll(handle));
            handle.seek(1);
            assertEquals("123456789", readAll(handle), "seeking backwards in an archive");
        }
    }

    @Test
    void pathFileSystemRestoresReadPositions() throws IOException {
        Files.writeString(temp.resolve("f"), "abcdef");
        FileSystem fs = new PathFileSystem(temp);
        int id = fs.open("f", Mode.Read);
        fs.getHandle(id).seek(3);
        CompoundTag nbt = new CompoundTag();
        fs.save(nbt);

        FileSystem loaded = new PathFileSystem(temp);
        loaded.load(nbt);

        assertEquals("def", readAll(loaded.getHandle(id)));
    }

    @Test
    void readOnlyWrapperBlocksWrites() throws IOException {
        FileSystem inner = new RamFileSystem(1 << 20);
        write(inner, "f", "data");
        FileSystem fs = FileSystemAPIImpl.INSTANCE.asReadOnly(inner);

        assertTrue(fs.isReadOnly());
        assertEquals("data", read(fs, "f"));
        assertFalse(fs.delete("f"));
        assertFalse(fs.rename("f", "g"));
        assertThrows(FileNotFoundException.class, () -> fs.open("f", Mode.Write));
        assertThrows(FileNotFoundException.class, () -> fs.open("f", Mode.Append));
        assertTrue(inner.exists("f"));
        assertSame(fs, FileSystemAPIImpl.INSTANCE.asReadOnly(fs), "already read-only file systems aren't wrapped");
    }

    @Test
    void compositeOverlaysParts() throws IOException {
        FileSystem base = new RamFileSystem(1 << 20);
        base.makeDirectory("bin");
        write(base, "bin/ls", "base ls");
        write(base, "bin/cat", "base cat");
        FileSystem overlay = new RamFileSystem(1 << 20);
        overlay.makeDirectory("bin");
        write(overlay, "bin/ls", "patched ls");
        Map<String, Callable<FileSystem>> parts = new LinkedHashMap<>();
        parts.put("base", () -> base);
        parts.put("overlay", () -> overlay);
        parts.put("broken", () -> {
            throw new IllegalStateException("expected by test");
        });

        FileSystem fs = new CompositeReadOnlyFileSystem(parts);

        assertEquals("patched ls", read(fs, "bin/ls"), "later parts win");
        assertEquals("base cat", read(fs, "bin/cat"));
        assertEquals(Set.of("ls", "cat"), Set.of(fs.list("bin")));
        assertFalse(fs.delete("bin/ls"));
        assertThrows(FileNotFoundException.class, () -> fs.open("missing", Mode.Read));
    }
}
