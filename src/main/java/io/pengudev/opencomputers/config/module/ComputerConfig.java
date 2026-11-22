package io.pengudev.opencomputers.config.module;

import io.pengudev.opencomputers.Constants;

import dev.toma.configuration.config.Config;
import dev.toma.configuration.config.Configurable;

@Config(id = Constants.MOD_ID + "_computer", group = Constants.MOD_ID)
public class ComputerConfig {

    @Configurable
    @Configurable.Comment({
            "The overall number of threads to use to drive computers. Whenever a computer should run, for example",
            "because a signal should be processed or some sleep timer expired, it is queued for execution by a worker",
            "thread. The more worker threads, the less likely computers block each other from running, but the higher",
            "the host system's load may become. Takes effect after a restart."
    })
    @Configurable.Range(min = 1, max = 64)
    public int threads = 4;

    @Configurable
    @Configurable.Comment({
            "The time in seconds to wait after a computer has been restored before it continues to run. This allows the",
            "world around the computer to settle, avoiding issues such as components in neighboring chunks being",
            "removed and then re-connected."
    })
    @Configurable.DecimalRange(min = 0.05, max = 60)
    public double startupDelay = 0.25;

    @Configurable
    @Configurable.Comment({
            "The time in milliseconds that scheduled computers are forced to wait before executing more code. This",
            "avoids computers 'busy idling', leading to artificially high CPU load. It should never exceed 50 (a",
            "single tick)."
    })
    @Configurable.Range(min = 0, max = 1000)
    public int executionDelay = 12;

    @Configurable
    @Configurable.Comment({
            "The maximum number of signals a computer queues before dropping new ones."
    })
    @Configurable.Range(min = 256, max = Integer.MAX_VALUE)
    public int maxSignalQueueSize = 256;

    @Configurable
    @Configurable.Comment({
            "Whether computers can be owned by players. Users registered on a computer (computer.addUser) are the only",
            "ones who can interact with it, e.g. open its interface or break it. If false, all computers are usable by",
            "all players. Operators are always treated as users of every computer."
    })
    public boolean canComputersBeOwned = true;

    @Configurable
    @Configurable.Comment({
            "The maximum number of users that can be registered with a single computer."
    })
    @Configurable.Range(min = 0, max = Integer.MAX_VALUE)
    public int maxUsers = 16;

    @Configurable
    @Configurable.Comment({
            "The maximum length of user names registered with computers."
    })
    @Configurable.Range(min = 0, max = Integer.MAX_VALUE)
    public int maxUsernameLength = 32;

    @Configurable
    @Configurable.Comment({
            "Whether to delete all contents in the /tmp file system when performing a 'soft' reboot (i.e. via",
            "computer.shutdown(true)). The tmpfs is always erased when the computer is powered off completely, even if",
            "it crashed."
    })
    public boolean eraseTmpOnReboot = false;
}
