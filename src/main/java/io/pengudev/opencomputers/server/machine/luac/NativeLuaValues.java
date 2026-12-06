package io.pengudev.opencomputers.server.machine.luac;

import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.machine.Value;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.LuaConfig;

import li.cil.repack.com.naef.jnlua.LuaState;
import li.cil.repack.com.naef.jnlua.LuaType;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Array;
import java.util.IdentityHashMap;
import java.util.Map;

/** Converts values between Java and native Lua states, as passed to and returned from callbacks. */
final class NativeLuaValues {

    private NativeLuaValues() {}

    /**
     * Pushes the value, converted to Lua: primitives and strings directly, byte arrays as strings, arrays and
     * collections as sequences, maps as tables, and {@link Value}s as userdata. Values already converted by the
     * driver registry only contain these.
     */
    static void push(LuaState lua, @Nullable Object value) {
        int top = lua.getTop();
        push(lua, value, new IdentityHashMap<>());
        // Drop the tables kept on the stack for references to already pushed tables.
        lua.setTop(top + 1);
    }

    private static void push(LuaState lua, @Nullable Object value, IdentityHashMap<Object, Integer> memo) {
        if (value != null && memo.containsKey(value)) {
            lua.pushValue(memo.get(value));
            return;
        }
        if (value == null) {
            lua.pushNil();
        } else if (value instanceof Boolean b) {
            lua.pushBoolean(b);
        } else if (value instanceof Byte || value instanceof Short || value instanceof Integer ||
                value instanceof Long) {
                    lua.pushInteger(((Number) value).longValue());
                } else
            if (value instanceof Number number) {
                lua.pushNumber(number.doubleValue());
            } else if (value instanceof Character c) {
                lua.pushString(String.valueOf(c));
            } else if (value instanceof String s) {
                lua.pushString(s);
            } else if (value instanceof byte[] bytes) {
                lua.pushByteArray(bytes);
            } else if (value instanceof Value userdata && !ConfigModules.get(LuaConfig.class).disableUserdata) {
                lua.pushJavaObjectRaw(userdata);
            } else if (value.getClass().isArray()) {
                lua.newTable();
                int table = lua.getTop();
                memo.put(value, table);
                int length = Array.getLength(value);
                for (int i = 0; i < length; i++) {
                    push(lua, Array.get(value, i), memo);
                    lua.rawSet(table, i + 1);
                }
                // Bring the table back to the top, in case referenced tables were pushed.
                lua.pushValue(table);
            } else if (value instanceof Iterable<?> iterable) {
                lua.newTable();
                int table = lua.getTop();
                memo.put(value, table);
                int index = 1;
                for (Object element : iterable) {
                    push(lua, element, memo);
                    lua.rawSet(table, index++);
                }
                lua.pushValue(table);
            } else if (value instanceof Map<?, ?> map) {
                lua.newTable(0, map.size());
                int table = lua.getTop();
                memo.put(value, table);
                for (Map.Entry<?, ?> entry : map.entrySet()) {
                    if (entry.getKey() == null) {
                        continue;
                    }
                    push(lua, entry.getKey(), memo);
                    int key = lua.getTop();
                    push(lua, entry.getValue(), memo);
                    // Bring the key in front of the value; can't move it, since that would shift memoized indices.
                    lua.pushValue(key);
                    lua.insert(-2);
                    lua.setTable(table);
                }
                lua.pushValue(table);
            } else {
                OpenComputers.log().warn("Tried to push an unsupported value of type {} to Lua.",
                        value.getClass().getName());
                lua.pushNil();
            }
    }

    /**
     * The value at the index as a simple Java value: booleans, integers as {@code Long}, other numbers as
     * {@code Double}, strings as byte arrays, tables as maps and userdata as the Java object.
     */
    static @Nullable Object toSimpleJavaObject(LuaState lua, int index) {
        LuaType type = lua.type(index);
        if (type == null) {
            return null;
        }
        return switch (type) {
            case BOOLEAN -> lua.toBoolean(index);
            case NUMBER -> lua.isInteger(index) ? (Object) lua.toInteger(index) : (Object) lua.toNumber(index);
            case STRING -> lua.toByteArray(index);
            case TABLE -> lua.toJavaObject(index, Map.class);
            case USERDATA -> lua.toJavaObjectRaw(index);
            default -> null;
        };
    }

    /** The values from the index to the top of the stack. */
    static Object[] toSimpleJavaObjects(LuaState lua, int start) {
        int top = lua.getTop();
        Object[] result = new Object[Math.max(0, top - start + 1)];
        for (int i = start; i <= top; i++) {
            result[i - start] = toSimpleJavaObject(lua, i);
        }
        return result;
    }
}
