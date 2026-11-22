package io.pengudev.opencomputers.api.machine;

/**
 * Used to signal that the direct call limit has been reached.
 * <br>
 * Thrown by {@link Context#consumeCallBudget(double)} when a computer made too many direct calls in one tick. The
 * architecture then retries the call as a synchronized call. Unchecked, so callbacks don't have to declare it.
 */
public class LimitReachedException extends RuntimeException {

    public LimitReachedException() {
        super("call limit reached");
    }
}
