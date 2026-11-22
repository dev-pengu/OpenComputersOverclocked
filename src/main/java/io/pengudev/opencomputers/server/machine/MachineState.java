package io.pengudev.opencomputers.server.machine;

/** States of a machine, and in particular of its executor. Machines keep a stack of these. */
public enum MachineState {

    /** Not running, and there is no architecture state. */
    Stopped,
    /** Booting up, doing the first run to initialize the kernel. */
    Starting,
    /** Rebooting. */
    Restarting,
    /** Shutting down. */
    Stopping,
    /** Paused, e.g. waiting for the game to resume or after loading. */
    Paused,
    /** The executor is waiting for a synchronized call to be made on the server thread. */
    SynchronizedCall,
    /** Should resume with the result of a synchronized call. */
    SynchronizedReturn,
    /** Will resume as soon as possible. */
    Yielded,
    /** Waiting for a signal or for a timeout. */
    Sleeping,
    /** Executing code on a worker thread. */
    Running;

    private static final MachineState[] VALUES = values();

    /** The state with the specified ordinal, as saved; {@link #Stopped} for unknown values. */
    static MachineState byOrdinal(int ordinal) {
        return ordinal >= 0 && ordinal < VALUES.length ? VALUES[ordinal] : Stopped;
    }
}
