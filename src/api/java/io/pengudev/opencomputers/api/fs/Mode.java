package io.pengudev.opencomputers.api.fs;

/**
 * Possible file modes
 */
public enum Mode {
    /**
     * Open file in reading mode
     */
    Read,
    /**
     * Open file in writing mode, overwriting existing contents
     */
    Write,
    /**
     * Open file in append mode, writing new data after existing contents
     */
    Append
}
