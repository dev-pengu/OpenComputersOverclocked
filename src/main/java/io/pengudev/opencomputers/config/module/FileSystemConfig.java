package io.pengudev.opencomputers.config.module;

import io.pengudev.opencomputers.Constants;

import dev.toma.configuration.config.Config;
import dev.toma.configuration.config.Configurable;

@Config(id = Constants.MOD_ID + "_filesystem", group = Constants.MOD_ID)
public class FileSystemConfig {

    @Configurable
    @Configurable.Comment({
            "Whether persistent file systems such as hard drives should be 'buffered', and only written to disk when",
            "the world is saved. The advantage is that data will never go 'out of sync' with the computer's state if",
            "the game crashes. The price is slightly higher memory consumption, since all loaded files have to be kept",
            "in memory (loaded as in when the hard drive is in a computer)."
    })
    public boolean bufferChanges = true;

    @Configurable
    @Configurable.Comment({
            "The base 'cost' of a single file or directory on a limited file system, such as hard drives. When",
            "computing the used space this is added to the real size of each file (and folders, which are zero sized",
            "otherwise), so that users cannot spam the file system with an infinite number of files and/or folders.",
            "The size returned via the API is always the real file size, however."
    })
    @Configurable.Range(min = 0, max = Integer.MAX_VALUE)
    public int fileCost = 512;

    @Configurable
    @Configurable.Comment({
            "The size of the /tmp file system that each computer gets for free, in kilobytes. If set to zero, no tmp",
            "file system is created."
    })
    @Configurable.Range(min = 0, max = Integer.MAX_VALUE)
    public int tmpSize = 64;

    @Configurable
    @Configurable.Comment({
            "The maximum number of file handles any single computer may have open at a time. This is per file system,",
            "and only enforced by the file system component."
    })
    @Configurable.Range(min = 0, max = Integer.MAX_VALUE)
    public int maxHandles = 16;

    @Configurable
    @Configurable.Comment({
            "The maximum block size that can be read in one 'read' call on a file system. This limits the amount of",
            "memory a call from a user program can cause to be allocated on the host side, regardless of the amount",
            "of RAM installed in the computer it runs on. As a side effect this pretty much determines the read",
            "performance of file systems."
    })
    @Configurable.Range(min = 0, max = Integer.MAX_VALUE)
    public int maxReadBuffer = 2048;

    @Configurable
    @Configurable.Comment({
            "Delay between disk activity sounds, in milliseconds. If set to -1, no disk activity is reported."
    })
    @Configurable.Range(min = -1, max = Integer.MAX_VALUE)
    public int diskActivitySoundDelay = 500;

    @Configurable
    @Configurable.Comment({
            "Force the buffered file system to be case insensitive. This makes it impossible to have multiple files",
            "whose names only differ in their capitalization, which is commonly the case on Windows. Use this to",
            "avoid problems when moving worlds between case sensitive and case insensitive file systems."
    })
    public boolean forceCaseInsensitive = false;
}
