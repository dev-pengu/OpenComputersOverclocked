package io.pengudev.opencomputers.common;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.common.block.RackBlock;
import io.pengudev.opencomputers.common.blockentity.RackBlockEntity;
import io.pengudev.opencomputers.common.item.AnalyzerItem;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.common.registry.*;
import io.pengudev.opencomputers.common.template.AssemblerTemplates;
import io.pengudev.opencomputers.common.template.DroneTemplate;
import io.pengudev.opencomputers.common.template.MicrocontrollerTemplate;
import io.pengudev.opencomputers.common.template.RobotTemplate;
import io.pengudev.opencomputers.common.template.TabletTemplate;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ComputerConfig;
import io.pengudev.opencomputers.datagen.OCDatagen;
import io.pengudev.opencomputers.integration.theoneprobe.TheOneProbePlugin;
import io.pengudev.opencomputers.integration.vanilla.ModVanilla;
import io.pengudev.opencomputers.server.SaveHandler;
import io.pengudev.opencomputers.server.chunkloading.ChunkloaderTickets;
import io.pengudev.opencomputers.server.command.DebugWhitelistCommand;
import io.pengudev.opencomputers.server.component.RobotUpgradeHandlers;
import io.pengudev.opencomputers.server.driver.DriverRegistry;
import io.pengudev.opencomputers.server.driver.item.ItemDrivers;
import io.pengudev.opencomputers.server.fs.BufferedFileSystem;
import io.pengudev.opencomputers.server.internet.InternetFilter;
import io.pengudev.opencomputers.server.machine.Callbacks;
import io.pengudev.opencomputers.server.machine.MachineExecutor;
import io.pengudev.opencomputers.server.machine.lua.LuaArchitectures;
import io.pengudev.opencomputers.server.network.WirelessNetwork;
import io.pengudev.opencomputers.server.tablet.Tablets;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

import mcjty.theoneprobe.TheOneProbe;

public class CommonProxy {

    public CommonProxy() {
        var eventBus = FMLJavaModLoadingContext.get().getModEventBus();
        eventBus.register(this);
        OCRegistries.init();
        NetworkService.init();
        OCCreativeModeTabs.init();
        OCItems.init();
        OCSounds.init();
        OCRecipes.init();
        OCBlocks.init();
        OCBlockEntities.init();
        OCEntities.init();
        OCMenus.init();
        OCDatagen.init();
        OCRegistration.REGISTRATE.registerRegistrate();

        MinecraftForge.EVENT_BUS.register(WirelessNetwork.class);
        MinecraftForge.EVENT_BUS.register(MachineExecutor.class);
        MinecraftForge.EVENT_BUS.register(ChunkloaderTickets.class);
        MinecraftForge.EVENT_BUS.register(Tablets.class);
        MinecraftForge.EVENT_BUS.register(SaveHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(RobotUpgradeHandlers.class);
        MinecraftForge.EVENT_BUS.addListener(AnalyzerItem::onEntityInteract);
        MinecraftForge.EVENT_BUS.addListener(RackBlock::onRightClickBlock);
        MinecraftForge.EVENT_BUS.register(RackBlockEntity.class);
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.RegisterCommandsEvent e) -> DebugWhitelistCommand
                .register(e.getDispatcher()));
        MinecraftForge.EVENT_BUS.addListener(
                (ServerStartingEvent e) -> InternetFilter.warnOnServerStart(e.getServer().isDedicatedServer()));
        // Config changes may influence which callbacks are enabled, so re-scan them for the next server.
        MinecraftForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            // Hard drives and external state save in the background; make sure everything is on disk before the server
            // is gone.
            BufferedFileSystem.awaitPendingSaves();
            SaveHandler.INSTANCE.awaitPendingSaves();
            Callbacks.clear();
        });
    }

    @SubscribeEvent
    public void commonSetup(FMLCommonSetupEvent e) {
        // Loads the native Lua libraries, which takes a moment, so not in the mod constructor.
        e.enqueueWork(LuaArchitectures::register);
        ItemDrivers.register(DriverRegistry.INSTANCE);
        ModVanilla.register(DriverRegistry.INSTANCE);
        e.enqueueWork(ChunkloaderTickets::register);
        MicrocontrollerTemplate.register();
        DroneTemplate.register();
        DriverRegistry.INSTANCE.blacklistHost(io.pengudev.opencomputers.api.internal.Drone.class,
                OCBlocks.KEYBOARD.get(), OCBlocks.SCREEN_0.get(), OCBlocks.TRANSPOSER.get(), OCItems.ANALYZER.get(),
                OCItems.APU0.get(), OCItems.APU1.get(), OCItems.GRAPHICS_CARD_0.get(), OCItems.GRAPHICS_CARD_1.get(),
                OCItems.GRAPHICS_CARD_2.get(), OCItems.NETWORK_CARD.get(), OCItems.REDSTONE_CARD_0.get(),
                OCItems.ANGEL_UPGRADE.get(), OCItems.CRAFTING_UPGRADE.get(), OCItems.HOVER_UPGRADE_0.get(),
                OCItems.HOVER_UPGRADE_1.get());
        TabletTemplate.register();
        RobotTemplate.register();
        AssemblerTemplates.addFilter(stack -> !java.util.Arrays.asList(
                ConfigModules.get(ComputerConfig.class).assemblerBlacklist)
                .contains(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(stack.getItem()).toString()));
    }

    @SubscribeEvent
    public void loadComplete(FMLLoadCompleteEvent e) {
        OCRegistry.REGISTERED.values().forEach(OCRegistry::freeze);
        DriverRegistry.INSTANCE.lock();
        e.enqueueWork(() -> {
            if (Constants.Integrations.isModLoaded(Constants.Integrations.TOP)) {
                OpenComputers.log().info("TheOneProbe found. Enabling integration...");
                TheOneProbePlugin.init(TheOneProbe.theOneProbeImp);
            }
        });
    }
}
