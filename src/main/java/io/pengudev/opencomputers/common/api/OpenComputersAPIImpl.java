package io.pengudev.opencomputers.common.api;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.OpenComputersAPI;
import io.pengudev.opencomputers.api.internal.OpenComputersAPIHolder;
import io.pengudev.opencomputers.api.module.*;
import io.pengudev.opencomputers.common.manual.ManualAPIImpl;
import io.pengudev.opencomputers.common.nanomachines.NanomachinesAPIImpl;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.server.driver.DriverRegistry;
import io.pengudev.opencomputers.server.fs.FileSystemAPIImpl;
import io.pengudev.opencomputers.server.machine.MachineAPIImpl;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraftforge.fml.ModList;

import java.util.Map;

/** The mod's implementation of the public addon API. */
public final class OpenComputersAPIImpl implements OpenComputersAPI {

    private OpenComputersAPIImpl() {}

    /**
     * Installs the API so addons can reach it through {@link OpenComputersAPI#get()}. Call once, from the mod
     * constructor.
     */
    public static void install() {
        OpenComputersAPIHolder.install(new OpenComputersAPIImpl());
    }

    @Override
    public String getModVersion() {
        return ModList.get().getModContainerById(Constants.MOD_ID)
                .map(container -> container.getModInfo().getVersion().toString())
                .orElse("unknown");
    }

    @Override
    public <T> T configModule(Class<T> configModule) {
        return ConfigModules.get(configModule);
    }

    @Override
    public Map<Class<?>, Object> config() {
        return ConfigModules.all();
    }

    @Override
    public DriverAPI driver() {
        return DriverRegistry.INSTANCE;
    }

    @Override
    public FileSystemAPI fileSystem() {
        return FileSystemAPIImpl.INSTANCE;
    }

    @Override
    public ItemAPI items() {
        return null;
    }

    @Override
    public MachineAPI machine() {
        return MachineAPIImpl.INSTANCE;
    }

    @Override
    public ManualAPI manual() {
        return ManualAPIImpl.INSTANCE;
    }

    @Override
    public NanomachinesAPI nanomachines() {
        return NanomachinesAPIImpl.INSTANCE;
    }

    @Override
    public NetworkAPI network() {
        return NetworkAPIImpl.INSTANCE;
    }
}
