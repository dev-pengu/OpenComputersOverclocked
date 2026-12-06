package io.pengudev.opencomputers.api.fs;

import java.io.IOException;

/**
 * Represents a handle to a file opened from a {@link FileSystem}
 */
public interface Handle {
    /**
     * @return the current position in the file
     */
    long position();

    /**
     * @return the total length of the file
     */
    long length();

    /**
     * Closes the handle.
     * <br>
     * For example, if there is an underlying stream, close() will close that stream.
     */
    void close();

    /**
     * Tries to read as much data from the file as fits into the specified array.
     * @param into the buffer to read data into
     * @return the number of bytes read; -1 if no more bytes (EOF)
     * @throws IOException if file was opened in {@code Mode.Write} or {@code Mode.Append} or
     *                     an I/O error occurred or file was closed prior to read.
     */
    int read(byte[] into) throws IOException;

    /**
     * Jump to the specified position in the file, if possible
     * @param to the position in the file to jump to
     * @return the resulting position in the file
     * @throws IOException if file was opened in {@code Mode.Write} or {@code Mode.Append}
     */
    long seek(long to) throws IOException;

    /**
     * Tries to write all the data from the specified array into the file
     * @param value the data to write into the file
     * @throws IOException if the file was opened in {@code Mode.Read}, or
     *                     an I/O error occurred, or the file was closed prior to write.
     */
    void write(byte[] value) throws IOException;
}
