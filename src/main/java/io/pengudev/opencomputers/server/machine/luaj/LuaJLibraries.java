package io.pengudev.opencomputers.server.machine.luaj;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.OpenComputers;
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

import li.cil.repack.org.luaj.vm2.Globals;
import li.cil.repack.org.luaj.vm2.LuaTable;
import li.cil.repack.org.luaj.vm2.LuaValue;
import li.cil.repack.org.luaj.vm2.Varargs;

import java.util.Map;

import static io.pengudev.opencomputers.server.machine.luaj.LuaJValues.function;

/**
 * The libraries the kernel uses, as globals of a LuaJ state; the same as the native architecture's (see
 * {@code NativeLuaLibraries}), minus persistence.
 */
final class LuaJLibraries {

    private LuaJLibraries() {}

    static void install(LuaJLuaArchitecture owner) {
        Globals lua = owner.lua;
        lua.set("component", component(owner));
        lua.set("computer", computer(owner));
        lua.set("os", os(owner));
        lua.set("system", system());
        lua.set("unicode", unicode());
        lua.set("userdata", userdata(owner));
    }

    private static Varargs noSuchComponent() {
        return LuaValue.varargsOf(LuaValue.NIL, LuaValue.valueOf(ErrorMessage.NO_SUCH_COMPONENT));
    }

    // ----------------------------------------------------------------------- //

    private static LuaTable component(LuaJLuaArchitecture owner) {
        Machine machine = owner.machine;
        LuaTable component = LuaValue.tableOf();

        component.set("list", function(args -> {
            String filter = args.isstring(1) ? args.tojstring(1) : null;
            boolean exact = args.optboolean(2, false);
            Map<String, String> components = machine.components();
            LuaTable table = LuaValue.tableOf(0, components.size());
            for (Map.Entry<String, String> entry : components.entrySet()) {
                String name = entry.getValue();
                if (filter == null || (exact ? name.equals(filter) : name.contains(filter))) {
                    table.set(entry.getKey(), name);
                }
            }
            return table;
        }));

        component.set("type", function(args -> {
            String name = machine.components().get(args.checkjstring(1));
            return name == null ? noSuchComponent() : LuaValue.valueOf(name);
        }));

        component.set("slot", function(args -> {
            String address = args.checkjstring(1);
            return machine.components().containsKey(address) ?
                    LuaValue.valueOf(machine.host().componentSlot(address)) : noSuchComponent();
        }));

        component.set("methods", function(args -> {
            Component target = LuaSupport.visibleComponent(machine, args.checkjstring(1));
            if (target == null) {
                return noSuchComponent();
            }
            LuaTable table = LuaValue.tableOf();
            for (Map.Entry<String, Callback> entry : machine.methods(target.host()).entrySet()) {
                LuaTable info = LuaValue.tableOf();
                info.set("direct", LuaValue.valueOf(entry.getValue().direct()));
                info.set("getter", LuaValue.valueOf(entry.getValue().getter()));
                info.set("setter", LuaValue.valueOf(entry.getValue().setter()));
                table.set(entry.getKey(), info);
            }
            return table;
        }));

        component.set("invoke", function(args -> {
            String address = args.checkjstring(1);
            String method = args.checkjstring(2);
            Object[] params = LuaJValues.toSimpleJavaObjects(args, 3);
            return owner.invoke(() -> machine.invoke(address, method, params));
        }));

        component.set("doc", function(args -> {
            Component target = LuaSupport.visibleComponent(machine, args.checkjstring(1));
            if (target == null) {
                return noSuchComponent();
            }
            Callback callback = machine.methods(target.host()).get(args.checkjstring(2));
            return LuaJLuaArchitecture.documentation(() -> callback == null ? null : callback.doc());
        }));

        return component;
    }

    // ----------------------------------------------------------------------- //

    private static LuaTable computer(LuaJLuaArchitecture owner) {
        Machine machine = owner.machine;
        LuaTable computer = LuaValue.tableOf();

        computer.set("realTime", function(args -> LuaValue.valueOf(System.currentTimeMillis() / 1000.0)));
        computer.set("uptime", function(args -> LuaValue.valueOf(machine.upTime())));
        computer.set("address", function(args -> machine.node() == null || machine.node().address() == null ?
                LuaValue.NIL : LuaValue.valueOf(machine.node().address())));
        // LuaJ can't measure its memory use, so this is made up.
        computer.set("freeMemory", function(args -> LuaValue.valueOf(owner.memory / 2)));
        computer.set("totalMemory", function(args -> LuaValue.valueOf(owner.memory)));
        computer.set("pushSignal", function(args -> LuaValue.valueOf(
                machine.signal(args.checkjstring(1), LuaJValues.toSimpleJavaObjects(args, 2)))));
        computer.set("tmpAddress", function(args -> machine.tmpAddress() == null ? LuaValue.NIL :
                LuaValue.valueOf(machine.tmpAddress())));
        computer.set("users", function(args -> LuaJValues.varargs((Object[]) machine.users())));
        computer.set("addUser", function(args -> {
            try {
                machine.addUser(args.checkjstring(1));
                return LuaValue.TRUE;
            } catch (Exception e) {
                return LuaValue.varargsOf(LuaValue.NIL,
                        LuaValue.valueOf(e.getMessage() != null ? e.getMessage() : e.toString()));
            }
        }));
        computer.set("removeUser", function(args -> LuaValue.valueOf(machine.removeUser(args.checkjstring(1)))));
        computer.set("energy", function(args -> LuaValue.valueOf(LuaSupport.energy(machine))));
        computer.set("maxEnergy", function(args -> LuaValue.valueOf(LuaSupport.maxEnergy(machine))));
        computer.set("getArchitectures", function(args -> LuaJValues.toLuaValue(LuaSupport.architectures(machine))));
        computer.set("getArchitecture", function(args -> {
            String architecture = LuaSupport.architecture(machine);
            return architecture == null ? LuaValue.NONE : LuaValue.valueOf(architecture);
        }));
        computer.set("setArchitecture", function(args -> switch (LuaSupport.setArchitecture(machine,
                args.checkjstring(1))) {
            case CHANGED -> LuaValue.TRUE;
            case UNCHANGED -> LuaValue.FALSE;
            case UNKNOWN -> LuaValue.varargsOf(LuaValue.NIL, LuaValue.valueOf("unknown architecture"));
            case UNSUPPORTED -> LuaValue.NONE;
        }));

        return computer;
    }

    // ----------------------------------------------------------------------- //

    private static LuaTable os(LuaJLuaArchitecture owner) {
        Machine machine = owner.machine;
        LuaTable os = LuaValue.tableOf();

        os.set("clock", function(args -> LuaValue.valueOf(machine.cpuTime())));

        os.set("date", function(args -> {
            String format = args.narg() > 0 && args.isstring(1) ? args.tojstring(1) : "%d/%m/%y %H:%M:%S";
            double time = args.narg() > 1 && args.isnumber(2) ? args.todouble(2) :
                    LuaSupport.gameDateTimestamp(machine);
            // Ignore the allowed leading '!': Minecraft has no time zones.
            if (format.startsWith("!")) {
                format = format.substring(1);
            }
            GameTimeFormatter.DateTime dt = GameTimeFormatter.parse(time);
            if (format.equals("*t")) {
                LuaTable table = LuaValue.tableOf(0, 8);
                table.set("year", LuaValue.valueOf(dt.year()));
                table.set("month", LuaValue.valueOf(dt.month()));
                table.set("day", LuaValue.valueOf(dt.day()));
                table.set("hour", LuaValue.valueOf(dt.hour()));
                table.set("min", LuaValue.valueOf(dt.minute()));
                table.set("sec", LuaValue.valueOf(dt.second()));
                table.set("wday", LuaValue.valueOf(dt.weekDay()));
                table.set("yday", LuaValue.valueOf(dt.yearDay()));
                return table;
            }
            return LuaValue.valueOf(GameTimeFormatter.format(format, dt));
        }));

        os.set("time", function(args -> {
            if (args.isnoneornil(1)) {
                return LuaValue.valueOf(LuaSupport.gameTimestamp(machine));
            }
            LuaTable table = args.checktable(1);
            int day = requiredField(table, "day");
            int month = requiredField(table, "month");
            int year = requiredField(table, "year");
            int hour = table.get("hour").isint() ? table.get("hour").toint() : 12;
            int min = table.get("min").isint() ? table.get("min").toint() : 0;
            int sec = table.get("sec").isint() ? table.get("sec").toint() : 0;
            return LuaValue.valueOf(GameTimeFormatter.mktime(year, month, day, hour, min, sec));
        }));

        return os;
    }

    private static int requiredField(LuaTable table, String key) {
        LuaValue value = table.get(key);
        if (!value.isint()) {
            throw new IllegalArgumentException("field '" + key + "' missing in date table");
        }
        return value.toint();
    }

    // ----------------------------------------------------------------------- //

    private static LuaTable system() {
        LuaTable system = LuaValue.tableOf();
        // Whether bytecode may be loaded directly.
        system.set("allowBytecode",
                function(args -> LuaValue.valueOf(ConfigModules.get(LuaConfig.class).allowBytecode)));
        // Whether custom __gc callbacks are allowed.
        system.set("allowGC", function(args -> LuaValue.valueOf(ConfigModules.get(LuaConfig.class).allowGC)));
        // How long programs may run without yielding before they're stopped.
        system.set("timeout", function(args -> LuaValue.valueOf(ConfigModules.get(LuaConfig.class).timeout)));
        return system;
    }

    // ----------------------------------------------------------------------- //

    private static LuaTable unicode() {
        LuaTable unicode = LuaValue.tableOf();
        unicode.set("lower", function(args -> LuaValue.valueOf(args.checkjstring(1).toLowerCase())));
        unicode.set("upper", function(args -> LuaValue.valueOf(args.checkjstring(1).toUpperCase())));
        unicode.set("char", function(args -> {
            int[] codePoints = new int[args.narg()];
            for (int i = 0; i < codePoints.length; i++) {
                codePoints[i] = args.checkint(i + 1);
            }
            return LuaValue.valueOf(LuaUnicode.character(codePoints));
        }));
        unicode.set("len", function(args -> LuaValue.valueOf(LuaUnicode.length(args.checkjstring(1)))));
        unicode.set("reverse", function(args -> LuaValue.valueOf(LuaUnicode.reverse(args.checkjstring(1)))));
        unicode.set("sub", function(args -> LuaValue.valueOf(LuaUnicode.sub(args.checkjstring(1), args.checkint(2),
                args.narg() > 2 ? args.checkint(3) : null))));
        unicode.set("isWide", function(args -> LuaValue.valueOf(LuaUnicode.isWide(args.checkjstring(1)))));
        unicode.set("charWidth", function(args -> LuaValue.valueOf(LuaUnicode.charWidth(args.checkjstring(1)))));
        unicode.set("wlen", function(args -> LuaValue.valueOf(LuaUnicode.wlen(args.checkjstring(1)))));
        unicode.set("wtrunc", function(args -> LuaValue.valueOf(LuaUnicode.wtrunc(args.checkjstring(1),
                args.checkint(2)))));
        return unicode;
    }

    // ----------------------------------------------------------------------- //

    private static LuaTable userdata(LuaJLuaArchitecture owner) {
        Machine machine = owner.machine;
        LuaTable userdata = LuaValue.tableOf();

        userdata.set("apply", function(args -> {
            Value value = (Value) args.checkuserdata(1, Value.class);
            Object[] params = LuaJValues.toSimpleJavaObjects(args, 2);
            return owner.invoke(() -> DriverRegistry.INSTANCE.convert(
                    new Object[] { value.apply(machine, new ArgumentsImpl(params)) }));
        }));
        userdata.set("unapply", function(args -> {
            Value value = (Value) args.checkuserdata(1, Value.class);
            Object[] params = LuaJValues.toSimpleJavaObjects(args, 2);
            return owner.invoke(() -> {
                value.unapply(machine, new ArgumentsImpl(params));
                return null;
            });
        }));
        userdata.set("call", function(args -> {
            Value value = (Value) args.checkuserdata(1, Value.class);
            Object[] params = LuaJValues.toSimpleJavaObjects(args, 2);
            return owner.invoke(() -> DriverRegistry.INSTANCE.convert(value.call(machine, new ArgumentsImpl(params))));
        }));
        userdata.set("dispose", function(args -> {
            Value value = (Value) args.checkuserdata(1, Value.class);
            try {
                value.dispose(machine);
            } catch (Throwable t) {
                OpenComputers.log().warn("Error in dispose method of userdata of type {}.", value.getClass().getName(),
                        t);
            }
            return LuaValue.NIL;
        }));
        userdata.set("methods", function(args -> {
            Value value = (Value) args.checkuserdata(1, Value.class);
            LuaTable table = LuaValue.tableOf();
            for (Map.Entry<String, Callback> entry : machine.methods(value).entrySet()) {
                table.set(entry.getKey(), LuaValue.valueOf(entry.getValue().direct()));
            }
            return table;
        }));
        userdata.set("invoke", function(args -> {
            Value value = (Value) args.checkuserdata(1, Value.class);
            String method = args.checkjstring(2);
            Object[] params = LuaJValues.toSimpleJavaObjects(args, 3);
            return owner.invoke(() -> machine.invoke(value, method, params));
        }));
        userdata.set("doc", function(args -> {
            Value value = (Value) args.checkuserdata(1, Value.class);
            String method = args.checkjstring(2);
            return LuaJLuaArchitecture.documentation(() -> {
                Callback callback = machine.methods(value).get(method);
                return callback == null ? null : callback.doc();
            });
        }));

        return userdata;
    }
}
