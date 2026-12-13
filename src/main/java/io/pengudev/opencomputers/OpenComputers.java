package io.pengudev.opencomputers;

import io.pengudev.opencomputers.client.ClientProxy;
import io.pengudev.opencomputers.common.CommonProxy;
import io.pengudev.opencomputers.common.api.OpenComputersAPIImpl;
import io.pengudev.opencomputers.config.ConfigModules;

import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLLoader;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.server.ServerLifecycleHooks;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

@Mod(Constants.MOD_ID)
public class OpenComputers {

    private static final Logger LOGGER = LoggerFactory.getLogger(OpenComputers.class);

    public OpenComputers(FMLJavaModLoadingContext context) {
        log().info("{} is initializing...", Constants.MOD_NAME);
        OpenComputersAPIImpl.install();
        ConfigModules.registerAll();
        IEventBus bus = context.getModEventBus();
        new CommonProxy(bus);
        if (FMLEnvironment.dist.isClient()) {
            new ClientProxy(bus);
        }
    }

    public static Logger log() {
        return LOGGER;
    }

    public static boolean isProd() {
        return FMLLoader.isProduction();
    }

    public static boolean isDev() {
        return !isProd();
    }

    public static boolean isDataGen() {
        return FMLLoader.getLaunchHandler().isData();
    }

    public static MinecraftServer getMinecraftServer() {
        return ServerLifecycleHooks.getCurrentServer();
    }

    public static boolean isClientThread() {
        return isClientSide() && Minecraft.getInstance().isSameThread();
    }

    public static boolean isClientSide() {
        return FMLEnvironment.dist.isClient();
    }

    public static boolean canGetServerLevel() {
        if (isClientSide()) {
            return Minecraft.getInstance().level != null;
        }
        var server = getMinecraftServer();
        return server != null &&
                !(server.isStopped() || server.isShutdown() || !server.isRunning() || server.isCurrentlySaving());
    }

    public static Path getGameDir() {
        return FMLPaths.GAMEDIR.get();
    }
}
