package io.pengudev.opencomputers.server.fs;

import io.pengudev.opencomputers.api.fs.FileSystem;
import io.pengudev.opencomputers.api.fs.Handle;
import io.pengudev.opencomputers.api.fs.Mode;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

final class FsTestUtil {

    private FsTestUtil() {}

    static void write(FileSystem fs, String path, String contents) throws IOException {
        write(fs, path, contents, Mode.Write);
    }

    static void write(FileSystem fs, String path, String contents, Mode mode) throws IOException {
        Handle handle = fs.getHandle(fs.open(path, mode));
        try {
            handle.write(contents.getBytes(StandardCharsets.UTF_8));
        } finally {
            handle.close();
        }
    }

    static String read(FileSystem fs, String path) throws IOException {
        Handle handle = fs.getHandle(fs.open(path, Mode.Read));
        try {
            return readAll(handle);
        } finally {
            handle.close();
        }
    }

    static String readAll(Handle handle) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[3]; // Small, to exercise repeated reads.
        int read;
        while ((read = handle.read(buffer)) >= 0) {
            out.write(buffer, 0, read);
        }
        return out.toString(StandardCharsets.UTF_8);
    }
}
