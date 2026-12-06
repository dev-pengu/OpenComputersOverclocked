package io.pengudev.opencomputers.server.machine.lua;

import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.machine.Architecture;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.LuaConfig;
import io.pengudev.opencomputers.server.machine.MachineAPIImpl;
import io.pengudev.opencomputers.server.machine.luac.LuaStateFactory;
import io.pengudev.opencomputers.server.machine.luac.NativeLuaArchitecture;
import io.pengudev.opencomputers.server.machine.luaj.LuaJLuaArchitecture;

import org.jetbrains.annotations.Nullable;

/** Registers the Lua architectures that are available and enabled. */
public final class LuaArchitectures {

    private static volatile @Nullable Class<? extends Architecture> defaultArchitecture;

    private LuaArchitectures() {}

    /**
     * Registers the native architectures whose libraries load (5.3, 5.4, then 5.2, as enabled), and LuaJ if none
     * does or the config asks for it.
     */
    public static synchronized void register() {
        LuaConfig config = ConfigModules.get(LuaConfig.class);
        MachineAPIImpl api = MachineAPIImpl.INSTANCE;

        boolean lua52 = !config.forceLuaJ && LuaStateFactory.LUA52.isAvailable();
        boolean lua53 = !config.forceLuaJ && config.enableLua53 && LuaStateFactory.LUA53.isAvailable();
        boolean lua54 = !config.forceLuaJ && config.enableLua54 && LuaStateFactory.LUA54.isAvailable();
        if (lua53) api.add(NativeLuaArchitecture.Lua53.class);
        if (lua54) api.add(NativeLuaArchitecture.Lua54.class);
        if (lua52) api.add(NativeLuaArchitecture.Lua52.class);

        boolean anyNative = lua52 || lua53 || lua54;
        if (!anyNative || config.forceLuaJ || config.registerLuaJArchitecture) {
            api.add(LuaJLuaArchitecture.class);
        }
        if (!anyNative && !config.forceLuaJ) {
            OpenComputers.log().warn("No native Lua library could be loaded on this platform, so computers will " +
                    "use LuaJ and can't persist their state (they restart when the world loads).");
        }

        if (config.forceLuaJ || !anyNative) {
            defaultArchitecture = LuaJLuaArchitecture.class;
        } else if (lua53 && (config.defaultLua53 || !lua52)) {
            defaultArchitecture = NativeLuaArchitecture.Lua53.class;
        } else if (lua52) {
            defaultArchitecture = NativeLuaArchitecture.Lua52.class;
        } else {
            defaultArchitecture = NativeLuaArchitecture.Lua54.class;
        }
        OpenComputers.log().info("Registered Lua architectures: {} (default: {}).",
                api.architectures().stream().map(api::getArchitectureName).toList(),
                api.getArchitectureName(defaultArchitecture));
    }

    /** The architecture new CPUs use, or null before {@link #register()} ran. */
    public static @Nullable Class<? extends Architecture> defaultArchitecture() {
        return defaultArchitecture;
    }
}
