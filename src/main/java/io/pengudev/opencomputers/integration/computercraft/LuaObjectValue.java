package io.pengudev.opencomputers.integration.computercraft;

import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.ManagedPeripheral;
import io.pengudev.opencomputers.api.prefab.AbstractValue;

import dan200.computercraft.core.methods.LuaMethod;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.TreeMap;

/**
 * An object a ComputerCraft method returned that has methods of its own, like a file handle, as userdata. It can't
 * be saved with the computer's state: after a reload its methods fail.
 */
public final class LuaObjectValue extends AbstractValue implements ManagedPeripheral {

    private final @Nullable Object target;
    private final Map<String, LuaMethod> methods;

    public LuaObjectValue() {
        this.target = null;
        this.methods = Map.of();
    }

    LuaObjectValue(Object target) {
        this.target = target;
        this.methods = new TreeMap<>(CCInternals.luaMethods(target));
    }

    @Override
    public String[] methods() {
        return methods.keySet().toArray(String[]::new);
    }

    @Override
    public Object[] invoke(String method, Context context, Arguments args) throws Exception {
        if (target == null) {
            return new Object[] { null, "ComputerCraft userdata cannot be persisted" };
        }
        LuaMethod luaMethod = methods.get(method);
        if (luaMethod == null) {
            throw new NoSuchMethodException(method);
        }
        return LuaCalls.call(lua -> luaMethod.apply(target, lua, LuaCalls.arguments(args)));
    }
}
