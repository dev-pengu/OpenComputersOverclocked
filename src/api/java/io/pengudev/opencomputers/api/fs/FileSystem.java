package io.pengudev.opencomputers.api.fs;

import io.pengudev.opencomputers.api.Persistable;

import java.io.FileNotFoundException;
import javax.annotation.Nullable;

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
     * Deletes a file or folder.
     * <br>
     * Only has to support deleting single files and empty folders. If a
     * directory is non-empty this may return <tt>false</tt>. If the target
     * object does not exist it should return <tt>false</tt>.
     * @param path the path to the object to delete
     * @return <tt>true</tt> if the object was successfully deleted; <tt>false</tt> otherwise.
     */
    boolean delete(String path);

  /**
   * Create the specified directory
   * <br>
   * This should always only create a single directory. If the parent directory
   * does not exist it should return <tt>false</tt>. If the object already exists,
   * it should also return <tt>false</tt>.
   * @param path the path to the directory to create
   * @return <tt>true</tt> if the directory was create; <tt>false</tt> otherwise
   */
  boolean makeDirectory(String path);

  /**
   * Moves / Renames a file or folder
   * @param from the source file or folder
   * @param to the target file or folder
   * @return <tt>true</tt> if the object was renamed; <tt>false</tt> otherwise.
   * @throws FileNotFoundException if the source is not a file or folder.
   */
  boolean rename(String from, String to) throws FileNotFoundException;

  /**
   * Sets the time a file or folder was supposedly last modified.
   * <br>
   * This is not available to the user side via the file system driver. It is
   * intended to be used when initializing a file system to a set of known modification times.
   * @param path the path of the object for which to set the modification time
   * @param time the time the object was supposedly last modified
   * @return <tt>true</tt> if the modification time was adjusted; <tt>false</tt> otherwise
   */
  boolean setLastModified(String path, long time);

  // ----------------------------------------------------------------------- //

  /**
   * Opens a file for reading or writing
   * <br>
   * Internally, should create a {@link Handle} to the file, based on the {@link Mode} specified.
   * A unique ID corresponding to that handle should be returned. This ID can then be used in
   * {@link #getHandle(int)} to gt an abstract wrapper for the handle, and to allow interaction
   * with the file.
   * <br>
   * The FileSystem owns the responsibility of restoring all handles to their previous state when
   * it is reloaded.
   * <em>Important</em>: you should return a random value as the handle, to reduce the chance for
   * conflicts
   * @param path the path to the file to open
   * @param mode the mode in which to open the file
   * @return the handle to the opened file
   * @throws FileNotFoundException if the object is not a file, or the file cannot be opened in the
   *                               specified mode
   */
  int open(String path, Mode mode) throws FileNotFoundException;

  /**
   * Gets a wrapper for a file previously opened using {@link #open(String, Mode)}
   * <br>
   * The wrapper allows interaction with the underlying file (stream) based on the mode it was
   * opened in. See {@link Handle} for more details.
   * @param handle the ID of the handle to get the wrapper for
   * @return the wrapper for that handle ID; <tt>null</tt> if there is no handle with the specified
   *  ID.
   */
  @Nullable Handle getHandle(int handle);

  /**
   * Called when the file system is destroyed.
   * <br>
   * This should close any open real file handles and save any needed internal state that may have
   * to be persisted
   */
  void close();
}
