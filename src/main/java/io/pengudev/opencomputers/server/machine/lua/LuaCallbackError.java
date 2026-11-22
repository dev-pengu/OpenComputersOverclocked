package io.pengudev.opencomputers.server.machine.lua;

import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.machine.LimitReachedException;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.LuaConfig;

import org.jetbrains.annotations.Nullable;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * How an exception thrown by a callback is reported to the kernel, which expects {@code true, results...} on
 * success. Shared by the Lua architectures.
 *
 * @param kind    how to report the error
 * @param message the error message
 * @param trace   the Java stack trace, if callback errors are logged
 */
public record LuaCallbackError(Kind kind, @Nullable String message, @Nullable String trace) {

    public enum Kind {
        /** The call budget was exhausted: return nothing, and the kernel retries the call synchronized. */
        RETRY,
        /** {@code false, message}: an error in the call itself (e.g. bad arguments), raised as a Lua error. */
        ERROR,
        /** {@code true, nil, message}: the call failed (e.g. file not found), returned as a result. */
        FAILURE
    }

    public static LuaCallbackError of(Throwable e) {
        boolean log = ConfigModules.get(LuaConfig.class).logCallbackErrors;
        if (log && !(e instanceof LimitReachedException)) {
            OpenComputers.log().warn("Exception in Lua callback.", e);
        }
        if (e instanceof LimitReachedException) {
            return new LuaCallbackError(Kind.RETRY, null, null);
        }
        if (e instanceof IllegalArgumentException && e.getMessage() != null) {
            return new LuaCallbackError(Kind.ERROR, e.getMessage(), null);
        }
        if (e.getMessage() != null) {
            String trace = log ? Arrays.stream(e.getStackTrace()).map(Object::toString)
                    .collect(Collectors.joining("\n", "", "\n")) : null;
            return new LuaCallbackError(Kind.FAILURE, e.getMessage(), trace);
        }
        if (e instanceof IndexOutOfBoundsException)
            return new LuaCallbackError(Kind.ERROR, "index out of bounds", null);
        if (e instanceof IllegalArgumentException) return new LuaCallbackError(Kind.ERROR, "bad argument", null);
        if (e instanceof NoSuchMethodException) return new LuaCallbackError(Kind.ERROR, "no such method", null);
        if (e instanceof UnsupportedOperationException) {
            return new LuaCallbackError(Kind.ERROR, "unsupported operation", null);
        }
        if (e instanceof FileNotFoundException) return new LuaCallbackError(Kind.FAILURE, "file not found", null);
        if (e instanceof SecurityException) return new LuaCallbackError(Kind.FAILURE, "access denied", null);
        if (e instanceof IOException) return new LuaCallbackError(Kind.FAILURE, "i/o error", null);
        OpenComputers.log().warn("Unexpected error in Lua callback.", e);
        return new LuaCallbackError(Kind.FAILURE, "unknown error", null);
    }
}
