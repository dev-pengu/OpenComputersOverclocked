package io.pengudev.opencomputers.integration.computercraft;

import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.LimitReachedException;

import net.minecraft.server.MinecraftServer;
import net.minecraftforge.server.ServerLifecycleHooks;

import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaTask;
import dan200.computercraft.api.lua.MethodResult;
import dan200.computercraft.api.lua.ObjectArguments;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Calls ComputerCraft methods from OpenComputers: converts the arguments and results, and runs the tasks methods
 * want run on the server thread.
 * <p>
 * Peripheral methods are direct calls, made on the computer's thread. A method wanting the server thread throws a
 * {@link LimitReachedException} from {@link ILuaContext#issueMainThreadTask}, so OC makes the call again on the
 * server thread, where the task runs right away. Methods wanting other events (yielding) aren't supported.
 */
final class LuaCalls {

    private LuaCalls() {}

    @FunctionalInterface
    interface Call {

        MethodResult apply(ILuaContext context) throws LuaException;
    }

    static Object[] call(Call call) {
        Context context = new Context();
        try {
            MethodResult result = call.apply(context);
            while (result.getCallback() != null) {
                Object[] event = context.events.poll();
                if (event == null) {
                    throw new IllegalArgumentException("this ComputerCraft method waits for events, which " +
                            "OpenComputers doesn't support");
                }
                result = result.getCallback().resume(event);
            }
            Object[] values = result.getResult();
            return values == null ? new Object[0] : (Object[]) toOC(values, new IdentityHashMap<>());
        } catch (LuaException e) {
            throw new IllegalArgumentException(e.getMessage(), e);
        }
    }

    static ObjectArguments arguments(Arguments args) {
        return new ObjectArguments((Object[]) toCC(args.toArray(), new IdentityHashMap<>()));
    }

    static ObjectArguments arguments(Object[] args) {
        return new ObjectArguments((Object[]) toCC(args, new IdentityHashMap<>()));
    }

    static Object toCC(Object value, IdentityHashMap<Object, Object> seen) {
        if (value instanceof byte[] bytes) {
            return new String(bytes, StandardCharsets.ISO_8859_1);
        }
        if (value instanceof Object[] array) {
            Object[] converted = new Object[array.length];
            for (int i = 0; i < array.length; i++) {
                converted[i] = array[i] == null ? null : toCC(array[i], seen);
            }
            return converted;
        }
        if (value instanceof Map<?, ?> map) {
            Object known = seen.get(map);
            if (known != null) {
                return known;
            }
            Map<Object, Object> converted = new HashMap<>();
            seen.put(map, converted);
            map.forEach((k, v) -> {
                if (k != null && v != null) {
                    converted.put(toCC(k, seen), toCC(v, seen));
                }
            });
            return converted;
        }
        return value;
    }

    static Object toOC(Object value, IdentityHashMap<Object, Object> seen) {
        if (value instanceof String || value instanceof Number || value instanceof Boolean) {
            return value;
        }
        if (value instanceof ByteBuffer buffer) {
            ByteBuffer copy = buffer.duplicate();
            byte[] bytes = new byte[copy.remaining()];
            copy.get(bytes);
            return bytes;
        }
        if (value instanceof Object[] array) {
            Object[] converted = new Object[array.length];
            for (int i = 0; i < array.length; i++) {
                converted[i] = array[i] == null ? null : toOC(array[i], seen);
            }
            return converted;
        }
        if (value instanceof Map<?, ?> map) {
            Object known = seen.get(map);
            if (known != null) {
                return known;
            }
            Map<Object, Object> converted = new HashMap<>();
            seen.put(map, converted);
            map.forEach((k, v) -> {
                if (k != null && v != null) {
                    converted.put(toOC(k, seen), toOC(v, seen));
                }
            });
            return converted;
        }
        if (value instanceof Collection<?> collection) {
            List<Object> converted = new ArrayList<>();
            for (Object element : collection) {
                converted.add(element == null ? null : toOC(element, seen));
            }
            return converted;
        }
        if (!CCInternals.luaMethods(value).isEmpty()) {
            return new LuaObjectValue(value);
        }
        return value;
    }

    private static final class Context implements ILuaContext {

        private final Deque<Object[]> events = new ArrayDeque<>();
        private long lastTask;

        @Override
        public long issueMainThreadTask(LuaTask task) throws LuaException {
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server == null || !server.isSameThread()) {
                throw new LimitReachedException();
            }
            long id = ++lastTask;
            try {
                Object[] results = task.execute();
                Object[] event = new Object[3 + (results == null ? 0 : results.length)];
                event[0] = "task_complete";
                event[1] = id;
                event[2] = true;
                if (results != null) {
                    System.arraycopy(results, 0, event, 3, results.length);
                }
                events.add(event);
            } catch (LuaException e) {
                events.add(new Object[] { "task_complete", id, false, e.getMessage() });
            }
            return id;
        }
    }
}
