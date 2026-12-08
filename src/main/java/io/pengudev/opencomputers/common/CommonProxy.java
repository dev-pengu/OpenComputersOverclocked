package io.pengudev.opencomputers.common;

import io.pengudev.opencomputers.common.apidoc.ComponentDocs;
import io.pengudev.opencomputers.common.apidoc.CoreComponentDocs;
import io.pengudev.opencomputers.common.item.HoverBootsEvents;
import io.pengudev.opencomputers.common.loot.AddTableLootModifier;
import io.pengudev.opencomputers.common.loot.LootDisk;
import io.pengudev.opencomputers.common.loot.SetLootDiskFunction;
import io.pengudev.opencomputers.common.nanomachines.NanomachinesEvents;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.common.recipe.RecipeSetEvents;
import io.pengudev.opencomputers.common.registry.*;
import io.pengudev.opencomputers.datagen.OCDatagen;
import io.pengudev.opencomputers.integration.ModIntegration;
import io.pengudev.opencomputers.integration.theoneprobe.TheOneProbePlugin;
import io.pengudev.opencomputers.server.SaveHandler;
import io.pengudev.opencomputers.server.chunkloading.ChunkloaderTickets;
import io.pengudev.opencomputers.server.driver.DriverRegistry;
import io.pengudev.opencomputers.server.driver.HostBlacklists;
import io.pengudev.opencomputers.server.driver.item.ItemDrivers;
import io.pengudev.opencomputers.server.machine.lua.LuaArchitectures;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.InterModComms;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.minecraftforge.fml.event.lifecycle.InterModEnqueueEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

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
        SetLootDiskFunction.init();
        AddTableLootModifier.init();
        eventBus.addListener(LootDisk::onNewRegistry);
        ModIntegration.registerAll(eventBus, MinecraftForge.EVENT_BUS);
        eventBus.addListener(RecipeSetEvents::onRegister);
        MinecraftForge.EVENT_BUS.addListener(RecipeSetEvents::onDatapackSync);
        eventBus.addListener(NanomachinesEvents::onRegisterCapabilities);
        OCMenus.init();
        OCManuals.init();
        OCDatagen.init();
        OCRegistration.REGISTRATE.registerRegistrate();

        MinecraftForge.EVENT_BUS.register(SaveHandler.INSTANCE);
    }

    @SubscribeEvent
    public void commonSetup(FMLCommonSetupEvent e) {
        // Loads the native Lua libraries, which takes a moment, so not in the mod constructor.
        e.enqueueWork(LuaArchitectures::register);
        CoreComponentDocs.register();
        // After every mod's common setup, so everyone's docs are in.
        e.enqueueWork(() -> ComponentDocs.freeze(OCManuals.MANUAL.get()));
        ItemDrivers.register(DriverRegistry.INSTANCE);
        ModIntegration.registerAll(DriverRegistry.INSTANCE);
        OCNanomachines.init(DriverRegistry.INSTANCE);
        e.enqueueWork(ChunkloaderTickets::register);
        e.enqueueWork(() -> HoverBootsEvents.registerCauldronWashing(OCItems.HOVER_BOOTS.get()));
        HostBlacklists.register(DriverRegistry.INSTANCE);
        OCAssemblerTemplates.init();
        OCDisassemblerTemplates.init();
    }

    @SubscribeEvent
    public void enqueueIMC(InterModEnqueueEvent e) {
        if (ModIntegration.TOP.isLoaded()) {
            InterModComms.sendTo(
                    ModIntegration.TOP.getModId(), TheOneProbePlugin.IMC_METHOD, TheOneProbePlugin::new);
        }
    }

    @SubscribeEvent
    public void loadComplete(FMLLoadCompleteEvent e) {
        OCRegistry.REGISTERED.values().forEach(OCRegistry::freeze);
        DriverRegistry.INSTANCE.lock();
    }
}
