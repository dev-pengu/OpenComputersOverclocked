package io.pengudev.opencomputers.api.fs;

import io.pengudev.opencomputers.api.Persistable;

import java.io.FileNotFoundException;

/**
 * Interface for file system driver compatible file systems.
 * <br>
 * All paths passed are assumed to be absolute in the underlying file
 * system implementation.
 */
public interface FileSystem extends Persistable {

    /**
     * Whether this file system is read-only
     * <br>
     * Convenience for checking whether a file system can be written to without trying
     * to open a file for writing. This is merely an indicator and mutating accessors
     * should be implemented accordingly to enforce read-only logic
     */
    boolean isReadOnly();

    /**
     * The total storage capacity of the file system, in bytes.
     * <br>
     * For read-only, this should return zero, for unlimited storage file systems,
     * this should return a negative value.
     *
     * @return the total storage space of this file system
     */
    long spaceTotal();

    /**
     * The used storage capacity of the file system, in bytes.
     *
     * @return the used storage of this file system
     */
    long spaceUsed();

    // ----------------------------------------------------------------------- //

    /**
     * Tests if a file or directory exists at the specified path
     * @param path the path to check
     * @return true if the path points to a file or directory; false otherwise
     */
    boolean exists(String path);

    /**
     * Gets the size of a file.
     * @param path the path to get the size for
     * @return the size of the object at the specified path. Actual length in bytes for files, zero for folders.
     */
    long size(String path);

    /**
     * Tests whether the object at the specified path is a directory
     * @param path the path to the object to check
     * @return true if the object is a directory; false otherwise.
     */
    boolean isDirectory(String path);

    /**
     * Gets the timestamp of the last time the file at the specified path was written to.
     * <br>
     * For folders this should be the time they were created.
     *
     * @param path the path to the object to get the last modified time of.
     * @return the time the object was last modified
     */
    long lastModified(String path);

    /**
     * Gets a list of all items in the specified folder
     * <br>
     * This must return the actual object names in the specified parent folder,
     * not their full path. Eg: <tt>/home/test</tt>, when doing <tt>list("/home/")</tt>
     * this should return <tt>["test"]</tt>.
     * <br>
     * Sub-folders should be returned with a trailing slash, to indicate they are folders
     * <br>
     * If the folder is empty this should return an empty array.
     *
     * @param path the path to the folder to get the contents of.
     * @return an array with the names of all objects in that folder; <tt>null</tt> if the
     * specified object does not exist or is not a folder.
     */
    String[] list(String path);

    // ----------------------------------------------------------------------- //

    /**
     * Deletes a file or folder
     * @param path
     * @return
     */
    boolean delete(String path);

    boolean makeDirectory(String path);

    boolean rename(String from, String to) throws FileNotFoundException;

    boolean setLastModified(String path, long time);

    // ----------------------------------------------------------------------- //

    int open(String path, Mode mode) throws FileNotFoundException;

    Handle getHandle(int handle);

    void close();
}
