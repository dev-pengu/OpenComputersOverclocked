package io.pengudev.opencomputers.server.machine.luac;

import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.LuaConfig;

import net.minecraft.nbt.CompoundTag;

import li.cil.repack.com.naef.jnlua.LuaState;
import li.cil.repack.com.naef.jnlua.LuaType;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Persists native Lua states with Eris, so running programs survive world reloads.
 * <p>
 * Eris can't serialize C functions (which is what Java callbacks are to Lua), so all values reachable from the
 * globals after the APIs are installed are registered as "permanent" values: they're stored by name and looked
 * up by name when unpersisting, which only works if a fresh state assigns them the same names.
 */
final class NativePersistence {

    private final NativeLuaArchitecture owner;
    private String persistKey = "__persist" + UUID.randomUUID().toString().replace("-", "");

    NativePersistence(NativeLuaArchitecture owner) {
        this.owner = owner;
    }

    private static boolean enabled() {
        return !ConfigModules.get(LuaConfig.class).disablePersistence;
    }

    /** Registers the permanent values. Must run after all other APIs were installed. */
    void initialize() {
        LuaState lua = owner.lua;
        // Replaced by the saved key when loading.
        lua.pushJavaFunction(state -> {
            state.pushString(persistKey);
            return 1;
        });
        lua.setGlobal("persistKey");

        if (!enabled()) {
            return;
        }
        lua.newTable(); /* ... perms */
        lua.newTable(); /* ... perms uperms */
        int perms = lua.getTop() - 1;
        int uperms = lua.getTop();

        // Mark everything globally reachable at this point as permanent.
        lua.pushString("_G"); /* ... perms uperms k */
        lua.getGlobal("_G"); /* ... perms uperms k v */
        flattenAndStore(lua, perms, uperms); /* ... perms uperms */
        lua.setField(lua.getRegistryIndex(), "uperms"); /* ... perms */
        lua.setField(lua.getRegistryIndex(), "perms"); /* ... */
    }

    /** Registers the value on top of the stack under the key below it, recursing into tables. Pops both. */
    private static void flattenAndStore(LuaState lua, int perms, int uperms) {
        /* ... k v */
        // Only tables and functions need handling, other values can be persisted as they are.
        if (lua.isFunction(-1) || lua.isTable(-1)) {
            lua.pushValue(-1); /* ... k v v */
            lua.getTable(perms); /* ... k v perms[v] */
            boolean isNew = lua.isNil(-1);
            lua.pop(1); /* ... k v */
            // For aliases it's enough to store the value once.
            if (isNew) {
                lua.pushValue(-1); /* ... k v v */
                lua.pushValue(-3); /* ... k v v k */
                lua.rawSet(perms); /* ... k v ; perms[v] = k */
                lua.pushValue(-2); /* ... k v k */
                lua.pushValue(-2); /* ... k v k v */
                lua.rawSet(uperms); /* ... k v ; uperms[k] = v */
                if (lua.isTable(-1)) {
                    String key = lua.toString(-2);
                    List<String> childKeys = new ArrayList<>();
                    lua.pushNil(); /* ... k v nil */
                    while (lua.next(-2)) {
                        /* ... k v ck cv */
                        lua.pop(1); /* ... k v ck */
                        // Only string keys: isString() is true for numbers too, and converting a key in place
                        // would break next().
                        if (lua.type(-1) == LuaType.STRING) {
                            childKeys.add(lua.toString(-1));
                        }
                    }
                    // Visit children in a fixed order, so aliases get the same name in every state. (The original
                    // meant to sort, but discarded the sorted list.)
                    childKeys.sort(String::compareTo);
                    for (String childKey : childKeys) {
                        lua.pushString(key + "." + childKey); /* ... k v ck */
                        lua.getField(-2, childKey); /* ... k v ck cv */
                        flattenAndStore(lua, perms, uperms); /* ... k v */
                    }
                }
            }
        }
        lua.pop(2); /* ... */
    }

    private void configure() {
        LuaState lua = owner.lua;
        lua.getGlobal("eris");

        lua.getField(-1, "settings");
        lua.pushString("spkey");
        lua.pushString(persistKey);
        lua.call(2, 0);

        lua.getField(-1, "settings");
        lua.pushString("path");
        lua.pushBoolean(ConfigModules.get(LuaConfig.class).verbosePersistenceErrors);
        lua.call(2, 0);

        lua.pop(1);
    }

    /** Serializes the value at the index; empty if persistence is disabled or failed. */
    byte[] persist(int index) {
        if (!enabled()) {
            return new byte[0];
        }
        LuaState lua = owner.lua;
        configure();
        try {
            lua.gc(LuaState.GcAction.STOP, 0);
            lua.getGlobal("eris"); // ... eris
            lua.getField(-1, "persist"); // ... eris persist
            if (lua.isFunction(-1)) {
                lua.getField(lua.getRegistryIndex(), "perms"); // ... eris persist perms
                lua.pushValue(index); // ... eris persist perms obj
                try {
                    lua.call(2, 1); // ... eris str?
                } catch (RuntimeException e) {
                    lua.pop(1);
                    throw e;
                }
                if (lua.isString(-1)) {
                    // ... eris str
                    byte[] result = lua.toByteArray(-1);
                    lua.pop(2); // ...
                    return result;
                }
            }
            lua.pop(2); // ...
        } finally {
            lua.gc(LuaState.GcAction.RESTART, 0);
        }
        return new byte[0];
    }

    /** Deserializes the value and pushes it. Returns false if persistence is disabled or failed. */
    boolean unpersist(byte[] value) {
        if (!enabled()) {
            return false;
        }
        LuaState lua = owner.lua;
        configure();
        try {
            lua.gc(LuaState.GcAction.STOP, 0);
            lua.getGlobal("eris"); // ... eris
            lua.getField(-1, "unpersist"); // ... eris unpersist
            if (lua.isFunction(-1)) {
                lua.getField(lua.getRegistryIndex(), "uperms"); // ... eris unpersist uperms
                lua.pushByteArray(value); // ... eris unpersist uperms str
                lua.call(2, 1); // ... eris obj
                lua.insert(-2); // ... obj eris
                lua.pop(1); // ... obj
                return true;
            }
            lua.pop(2);
        } finally {
            lua.gc(LuaState.GcAction.RESTART, 0);
        }
        return false;
    }

    void load(CompoundTag nbt) {
        if (nbt.contains("persistKey")) {
            persistKey = nbt.getString("persistKey");
        }
    }

    void save(CompoundTag nbt) {
        nbt.putString("persistKey", persistKey);
    }
}
