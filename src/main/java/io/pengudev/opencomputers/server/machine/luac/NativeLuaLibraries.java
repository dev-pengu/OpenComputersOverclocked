package io.pengudev.opencomputers.server.machine.luac;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.Persistable;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Machine;
import io.pengudev.opencomputers.api.machine.Value;
import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.LuaConfig;
import io.pengudev.opencomputers.server.driver.DriverRegistry;
import io.pengudev.opencomputers.server.machine.ArgumentsImpl;
import io.pengudev.opencomputers.server.machine.lua.LuaSupport;
import io.pengudev.opencomputers.server.machine.lua.LuaUnicode;
import io.pengudev.opencomputers.util.GameTimeFormatter;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;

import li.cil.repack.com.naef.jnlua.JavaFunction;
import li.cil.repack.com.naef.jnlua.LuaState;
import li.cil.repack.com.naef.jnlua.LuaType;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The libraries the kernel uses, as globals of a native Lua state: {@code component}, {@code computer},
 * {@code os}, {@code system}, {@code unicode} and {@code userdata}. The kernel wraps them into the sandbox
 * programs see.
 */
final class NativeLuaLibraries {

    private NativeLuaLibraries() {}

    static void install(NativeLuaArchitecture owner) {
        installComponent(owner);
        installComputer(owner);
        installOs(owner);
        installSystem(owner);
        installUnicode(owner);
        installUserdata(owner);
    }

    private static void set(LuaState lua, String name, JavaFunction function) {
        lua.pushJavaFunction(function);
        lua.setField(-2, name);
    }

    private static int noSuchComponent(LuaState lua) {
        lua.pushNil();
        lua.pushString(ErrorMessage.NO_SUCH_COMPONENT);
        return 2;
    }

    // ----------------------------------------------------------------------- //

    private static void installComponent(NativeLuaArchitecture owner) {
        Machine machine = owner.machine;
        LuaState lua = owner.lua;
        lua.newTable();

        set(lua, "list", state -> {
            String filter = state.isString(1) ? state.toString(1) : null;
            boolean exact = !state.isBoolean(2) || state.toBoolean(2);
            Map<String, String> components = machine.components();
            state.newTable(0, components.size());
            for (Map.Entry<String, String> entry : components.entrySet()) {
                String name = entry.getValue();
                if (filter == null || (exact ? name.equals(filter) : name.contains(filter))) {
                    state.pushString(entry.getKey());
                    state.pushString(name);
                    state.rawSet(-3);
                }
            }
            return 1;
        });

        set(lua, "type", state -> {
            String name = machine.components().get(state.checkString(1));
            if (name == null) {
                return noSuchComponent(state);
            }
            state.pushString(name);
            return 1;
        });

        set(lua, "slot", state -> {
            String address = state.checkString(1);
            if (!machine.components().containsKey(address)) {
                return noSuchComponent(state);
            }
            state.pushInteger(machine.host().componentSlot(address));
            return 1;
        });

        set(lua, "methods", state -> {
            Component component = LuaSupport.visibleComponent(machine, state.checkString(1));
            if (component == null) {
                return noSuchComponent(state);
            }
            state.newTable();
            for (Map.Entry<String, Callback> entry : machine.methods(component.host()).entrySet()) {
                state.pushString(entry.getKey());
                state.newTable();
                state.pushBoolean(entry.getValue().direct());
                state.setField(-2, "direct");
                state.pushBoolean(entry.getValue().getter());
                state.setField(-2, "getter");
                state.pushBoolean(entry.getValue().setter());
                state.setField(-2, "setter");
                state.rawSet(-3);
            }
            return 1;
        });

        set(lua, "invoke", state -> {
            String address = state.checkString(1);
            String method = state.checkString(2);
            Object[] args = NativeLuaValues.toSimpleJavaObjects(state, 3);
            return owner.invoke(state, () -> machine.invoke(address, method, args));
        });

        set(lua, "doc", state -> {
            Component component = LuaSupport.visibleComponent(machine, state.checkString(1));
            if (component == null) {
                return noSuchComponent(state);
            }
            String method = state.checkString(2);
            Callback callback = machine.methods(component.host()).get(method);
            return NativeLuaArchitecture.documentation(state, () -> callback == null ? null : callback.doc());
        });

        lua.setGlobal("component");
    }

    // ----------------------------------------------------------------------- //

    private static void installComputer(NativeLuaArchitecture owner) {
        Machine machine = owner.machine;
        LuaState lua = owner.lua;
        lua.newTable();

        // The real world time, for timeouts.
        set(lua, "realTime", state -> {
            state.pushNumber(System.currentTimeMillis() / 1000.0);
            return 1;
        });
        set(lua, "uptime", state -> {
            state.pushNumber(machine.upTime());
            return 1;
        });
        set(lua, "address", state -> {
            String address = machine.node() == null ? null : machine.node().address();
            if (address == null) {
                state.pushNil();
            } else {
                state.pushString(address);
            }
            return 1;
        });
        set(lua, "freeMemory", state -> {
            // Very unlikely, but don't report more than the total.
            int free = Math.min(state.getFreeMemory(), state.getTotalMemory() - owner.kernelMemory);
            state.pushInteger((int) (free / owner.ramScale));
            return 1;
        });
        set(lua, "totalMemory", state -> {
            state.pushInteger((int) ((state.getTotalMemory() - owner.kernelMemory) / owner.ramScale));
            return 1;
        });
        set(lua, "pushSignal", state -> {
            state.pushBoolean(machine.signal(state.checkString(1), NativeLuaValues.toSimpleJavaObjects(state, 2)));
            return 1;
        });
        set(lua, "tmpAddress", state -> {
            String address = machine.tmpAddress();
            if (address == null) {
                state.pushNil();
            } else {
                state.pushString(address);
            }
            return 1;
        });
        set(lua, "users", state -> {
            String[] users = machine.users();
            for (String user : users) {
                state.pushString(user);
            }
            return users.length;
        });
        set(lua, "addUser", state -> {
            String user = state.checkString(1);
            try {
                machine.addUser(user);
                state.pushBoolean(true);
                return 1;
            } catch (Exception e) {
                state.pushNil();
                state.pushString(e.getMessage() != null ? e.getMessage() : e.toString());
                return 2;
            }
        });
        set(lua, "removeUser", state -> {
            state.pushBoolean(machine.removeUser(state.checkString(1)));
            return 1;
        });
        set(lua, "energy", state -> {
            state.pushNumber(LuaSupport.energy(machine));
            return 1;
        });
        set(lua, "maxEnergy", state -> {
            state.pushNumber(LuaSupport.maxEnergy(machine));
            return 1;
        });
        set(lua, "getArchitectures", state -> {
            NativeLuaValues.push(state, LuaSupport.architectures(machine));
            return 1;
        });
        set(lua, "getArchitecture", state -> {
            String architecture = LuaSupport.architecture(machine);
            if (architecture == null) {
                return 0;
            }
            state.pushString(architecture);
            return 1;
        });
        set(lua, "setArchitecture", state -> {
            switch (LuaSupport.setArchitecture(machine, state.checkString(1))) {
                case CHANGED -> {
                    state.pushBoolean(true);
                    return 1;
                }
                case UNCHANGED -> {
                    state.pushBoolean(false);
                    return 1;
                }
                case UNKNOWN -> {
                    state.pushNil();
                    state.pushString("unknown architecture");
                    return 2;
                }
                default -> {
                    return 0;
                }
            }
        });

        lua.setGlobal("computer");
    }

    // ----------------------------------------------------------------------- //

    private static void installOs(NativeLuaArchitecture owner) {
        Machine machine = owner.machine;
        LuaState lua = owner.lua;
        lua.getGlobal("os");

        // The time the computer actually spent running, rather than the host's process time.
        set(lua, "clock", state -> {
            state.pushNumber(machine.cpuTime());
            return 1;
        });

        set(lua, "date", state -> {
            String format = state.getTop() > 0 && state.isString(1) ? state.toString(1) : "%d/%m/%y %H:%M:%S";
            double time = state.getTop() > 1 && state.isNumber(2) ? state.toNumber(2) :
                    LuaSupport.gameDateTimestamp(machine);
            // Ignore the allowed leading '!': Minecraft has no time zones.
            if (format.startsWith("!")) {
                format = format.substring(1);
            }
            GameTimeFormatter.DateTime dt = GameTimeFormatter.parse(time);
            if (format.equals("*t")) {
                state.newTable(0, 8);
                Map<String, Integer> fields = new LinkedHashMap<>();
                fields.put("year", dt.year());
                fields.put("month", dt.month());
                fields.put("day", dt.day());
                fields.put("hour", dt.hour());
                fields.put("min", dt.minute());
                fields.put("sec", dt.second());
                fields.put("wday", dt.weekDay());
                fields.put("yday", dt.yearDay());
                for (Map.Entry<String, Integer> field : fields.entrySet()) {
                    state.pushInteger(field.getValue());
                    state.setField(-2, field.getKey());
                }
            } else {
                state.pushString(GameTimeFormatter.format(format, dt));
            }
            return 1;
        });

        set(lua, "time", state -> {
            if (state.isNoneOrNil(1)) {
                state.pushNumber(LuaSupport.gameTimestamp(machine));
                return 1;
            }
            state.checkType(1, LuaType.TABLE);
            state.setTop(1);
            Function<String, Integer> field = key -> {
                state.getField(-1, key);
                Long value = state.toIntegerX(-1);
                state.pop(1);
                return value == null ? null : value.intValue();
            };
            Integer day = field.apply("day");
            Integer month = field.apply("month");
            Integer year = field.apply("year");
            if (day == null || month == null || year == null) {
                String missing = day == null ? "day" : month == null ? "month" : "year";
                throw new IllegalArgumentException("field '" + missing + "' missing in date table");
            }
            Integer hour = field.apply("hour");
            Integer min = field.apply("min");
            Integer sec = field.apply("sec");
            state.pushNumber(GameTimeFormatter.mktime(year, month, day, hour == null ? 12 : hour,
                    min == null ? 0 : min, sec == null ? 0 : sec));
            return 1;
        });

        lua.pop(1);
    }

    // ----------------------------------------------------------------------- //

    private static void installSystem(NativeLuaArchitecture owner) {
        LuaState lua = owner.lua;

        // Until there are screens, output goes to the log.
        lua.pushJavaFunction(state -> {
            StringBuilder line = new StringBuilder();
            for (int i = 1; i <= state.getTop(); i++) {
                if (i > 1) {
                    line.append("  ");
                }
                LuaType type = state.type(i);
                line.append(switch (type == null ? LuaType.NIL : type) {
                    case NIL -> "nil";
                    case BOOLEAN -> String.valueOf(state.toBoolean(i));
                    case NUMBER -> state.isInteger(i) ? String.valueOf(state.toInteger(i)) :
                            String.valueOf(state.toNumber(i));
                    case STRING -> state.toString(i);
                    case TABLE -> "table";
                    case FUNCTION -> "function";
                    case THREAD -> "thread";
                    default -> "userdata";
                });
            }
            OpenComputers.log().info("[Lua] {}", line);
            return 0;
        });
        lua.setGlobal("print");

        lua.newTable();
        // Whether bytecode may be loaded directly.
        set(lua, "allowBytecode", state -> {
            state.pushBoolean(ConfigModules.get(LuaConfig.class).allowBytecode);
            return 1;
        });
        // Whether custom __gc callbacks are allowed.
        set(lua, "allowGC", state -> {
            state.pushBoolean(ConfigModules.get(LuaConfig.class).allowGC);
            return 1;
        });
        // How long programs may run without yielding before they're stopped.
        set(lua, "timeout", state -> {
            state.pushNumber(ConfigModules.get(LuaConfig.class).timeout);
            return 1;
        });
        lua.setGlobal("system");
    }

    // ----------------------------------------------------------------------- //

    private static void installUnicode(NativeLuaArchitecture owner) {
        LuaState lua = owner.lua;
        lua.newTable();

        set(lua, "char", state -> {
            int[] codePoints = new int[state.getTop()];
            for (int i = 0; i < codePoints.length; i++) {
                codePoints[i] = state.checkInt32(i + 1);
            }
            state.pushString(LuaUnicode.character(codePoints));
            return 1;
        });
        set(lua, "len", state -> {
            state.pushInteger(LuaUnicode.length(state.checkString(1)));
            return 1;
        });
        set(lua, "lower", state -> {
            state.pushString(state.checkString(1).toLowerCase());
            return 1;
        });
        set(lua, "upper", state -> {
            state.pushString(state.checkString(1).toUpperCase());
            return 1;
        });
        set(lua, "reverse", state -> {
            state.pushString(LuaUnicode.reverse(state.checkString(1)));
            return 1;
        });
        set(lua, "sub", state -> {
            String s = state.checkString(1);
            int i = state.checkInt32(2);
            Integer j = state.getTop() > 2 ? state.checkInt32(3) : null;
            state.pushString(LuaUnicode.sub(s, i, j));
            return 1;
        });
        set(lua, "isWide", state -> {
            state.pushBoolean(LuaUnicode.isWide(state.checkString(1)));
            return 1;
        });
        set(lua, "charWidth", state -> {
            state.pushInteger(LuaUnicode.charWidth(state.checkString(1)));
            return 1;
        });
        set(lua, "wlen", state -> {
            state.pushInteger(LuaUnicode.wlen(state.checkString(1)));
            return 1;
        });
        set(lua, "wtrunc", state -> {
            state.pushString(LuaUnicode.wtrunc(state.checkString(1), state.checkInt32(2)));
            return 1;
        });

        lua.setGlobal("unicode");
    }

    // ----------------------------------------------------------------------- //

    private static void installUserdata(NativeLuaArchitecture owner) {
        Machine machine = owner.machine;
        LuaState lua = owner.lua;
        lua.newTable();

        // Used by the kernel's persistence functions for userdata: Java values save and load as NBT.
        set(lua, "save", state -> {
            Persistable persistable = (Persistable) state.toJavaObjectRaw(1);
            CompoundTag nbt = new CompoundTag();
            persistable.save(nbt);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            try {
                NbtIo.write(nbt, new DataOutputStream(out));
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
            state.pushString(persistable.getClass().getName());
            state.pushByteArray(out.toByteArray());
            return 2;
        });
        set(lua, "load", state -> {
            String className = state.toString(1);
            try {
                Class<?> type = Class.forName(className, false, NativeLuaLibraries.class.getClassLoader());
                // Only values can be userdata; don't instantiate arbitrary classes named in saved data.
                if (!Value.class.isAssignableFrom(type)) {
                    throw new IllegalArgumentException("not a userdata type: " + className);
                }
                Value value = (Value) type.getConstructor().newInstance();
                CompoundTag nbt = NbtIo.read(new DataInputStream(new ByteArrayInputStream(state.toByteArray(2))));
                value.load(nbt);
                state.pushJavaObjectRaw(value);
                return 1;
            } catch (ReflectiveOperationException | IOException | RuntimeException e) {
                OpenComputers.log().warn("Error in userdata load function.", e);
                throw new IllegalStateException("failed loading userdata of type " + className, e);
            }
        });
        set(lua, "apply", state -> {
            Value value = (Value) state.toJavaObjectRaw(1);
            Object[] args = NativeLuaValues.toSimpleJavaObjects(state, 2);
            return owner.invoke(state, () -> DriverRegistry.INSTANCE.convert(
                    new Object[] { value.apply(machine, new ArgumentsImpl(args)) }));
        });
        set(lua, "unapply", state -> {
            Value value = (Value) state.toJavaObjectRaw(1);
            Object[] args = NativeLuaValues.toSimpleJavaObjects(state, 2);
            return owner.invoke(state, () -> {
                value.unapply(machine, new ArgumentsImpl(args));
                return null;
            });
        });
        set(lua, "call", state -> {
            Value value = (Value) state.toJavaObjectRaw(1);
            Object[] args = NativeLuaValues.toSimpleJavaObjects(state, 2);
            return owner.invoke(state, () -> DriverRegistry.INSTANCE.convert(
                    value.call(machine, new ArgumentsImpl(args))));
        });
        set(lua, "dispose", state -> {
            Value value = (Value) state.toJavaObjectRaw(1);
            try {
                value.dispose(machine);
            } catch (Throwable t) {
                OpenComputers.log().warn("Error in dispose method of userdata of type {}.", value.getClass().getName(),
                        t);
            }
            return 0;
        });
        set(lua, "methods", state -> {
            Value value = (Value) state.toJavaObjectRaw(1);
            Map<String, Boolean> methods = machine.methods(value).entrySet().stream()
                    .collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue().direct()));
            NativeLuaValues.push(state, methods);
            return 1;
        });
        set(lua, "invoke", state -> {
            Value value = (Value) state.toJavaObjectRaw(1);
            String method = state.checkString(2);
            Object[] args = NativeLuaValues.toSimpleJavaObjects(state, 3);
            return owner.invoke(state, () -> machine.invoke(value, method, args));
        });
        set(lua, "doc", state -> {
            Value value = (Value) state.toJavaObjectRaw(1);
            String method = state.checkString(2);
            return NativeLuaArchitecture.documentation(state, () -> {
                Callback callback = machine.methods(value).get(method);
                return callback == null ? null : callback.doc();
            });
        });

        lua.setGlobal("userdata");
    }
}
