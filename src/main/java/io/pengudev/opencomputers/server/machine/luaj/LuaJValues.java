package io.pengudev.opencomputers.server.machine.luaj;

import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.machine.Value;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.LuaConfig;

import li.cil.repack.org.luaj.vm2.LuaString;
import li.cil.repack.org.luaj.vm2.LuaTable;
import li.cil.repack.org.luaj.vm2.LuaValue;
import li.cil.repack.org.luaj.vm2.Varargs;
import li.cil.repack.org.luaj.vm2.lib.VarArgFunction;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Array;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/** Converts values between Java and LuaJ, as passed to and returned from callbacks. */
final class LuaJValues {

    private LuaJValues() {}

    /** A Lua function calling the Java function. */
    static VarArgFunction function(Function<Varargs, Varargs> function) {
        return new VarArgFunction() {

            @Override
            public Varargs invoke(Varargs args) {
                return function.apply(args);
            }
        };
    }

    /** Converts a value like {@code NativeLuaValues.push} does for native states. */
    static LuaValue toLuaValue(@Nullable Object value) {
        if (value == null) return LuaValue.NIL;
        if (value instanceof Boolean b) return LuaValue.valueOf(b);
        if (value instanceof Byte || value instanceof Short || value instanceof Integer) {
            return LuaValue.valueOf(((Number) value).intValue());
        }
        if (value instanceof Number number) return LuaValue.valueOf(number.doubleValue());
        if (value instanceof Character c) return LuaValue.valueOf(String.valueOf(c));
        if (value instanceof String s) return LuaValue.valueOf(s);
        if (value instanceof byte[] bytes) return LuaValue.valueOf(bytes);
        if (value instanceof Value userdata && !ConfigModules.get(LuaConfig.class).disableUserdata) {
            return LuaValue.userdataOf(userdata);
        }
        if (value.getClass().isArray()) {
            LuaValue[] values = new LuaValue[Array.getLength(value)];
            for (int i = 0; i < values.length; i++) {
                values[i] = toLuaValue(Array.get(value, i));
            }
            return LuaValue.listOf(values);
        }
        if (value instanceof Iterable<?> iterable) {
            LuaTable table = LuaValue.tableOf();
            int index = 1;
            for (Object element : iterable) {
                table.set(index++, toLuaValue(element));
            }
            return table;
        }
        if (value instanceof Map<?, ?> map) {
            LuaTable table = LuaValue.tableOf(0, map.size());
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (entry.getKey() != null) {
                    table.set(toLuaValue(entry.getKey()), toLuaValue(entry.getValue()));
                }
            }
            return table;
        }
        OpenComputers.log().warn("Tried to push an unsupported value of type {} to Lua.", value.getClass().getName());
        return LuaValue.NIL;
    }

    static Varargs varargs(Object @Nullable... values) {
        if (values == null) {
            return LuaValue.NONE;
        }
        return LuaValue.varargsOf(Arrays.stream(values).map(LuaJValues::toLuaValue).toArray(LuaValue[]::new));
    }

    /**
     * The value as a simple Java value: booleans, numbers as {@code Double}, strings as byte arrays, tables as maps
     * and userdata as the Java object.
     */
    static @Nullable Object toSimpleJavaObject(LuaValue value) {
        return switch (value.type()) {
            case LuaValue.TBOOLEAN -> value.toboolean();
            case LuaValue.TNUMBER -> value.todouble();
            case LuaValue.TSTRING -> value instanceof LuaString s ?
                    Arrays.copyOfRange(s.m_bytes, s.m_offset, s.m_offset + s.m_length) : value.tojstring();
            case LuaValue.TTABLE -> {
                LuaTable table = value.checktable();
                Map<Object, Object> map = new HashMap<>();
                for (LuaValue key : table.keys()) {
                    Object javaKey = toSimpleJavaObject(key);
                    if (javaKey != null) {
                        map.put(javaKey instanceof byte[] bytes ?
                                new String(bytes, java.nio.charset.StandardCharsets.UTF_8) :
                                javaKey, toSimpleJavaObject(table.get(key)));
                    }
                }
                yield map;
            }
            case LuaValue.TUSERDATA -> value.touserdata();
            default -> null;
        };
    }

    static Object[] toSimpleJavaObjects(Varargs args, int start) {
        int count = Math.max(0, args.narg() - start + 1);
        Object[] result = new Object[count];
        for (int i = 0; i < count; i++) {
            result[i] = toSimpleJavaObject(args.arg(start + i));
        }
        return result;
    }
}
