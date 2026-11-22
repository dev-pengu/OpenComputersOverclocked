package io.pengudev.opencomputers.common;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.common.registry.*;
import io.pengudev.opencomputers.datagen.OCDatagen;
import io.pengudev.opencomputers.integration.theoneprobe.TheOneProbePlugin;

import net.minecraftforge.eventbus.api.SubscribeEvent;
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
        OCBlocks.init();
        OCBlockEntities.init();
        OCDatagen.init();
        OCRegistration.REGISTRATE.registerRegistrate();
    }

    @SubscribeEvent
    public void loadComplete(FMLLoadCompleteEvent e) {
        // Like the original locking its driver registry in postInit: no registration after loading is done.
        OCRegistry.REGISTERED.values().forEach(OCRegistry::freeze);
        e.enqueueWork(() -> {
            if (Constants.Integrations.isModLoaded(Constants.Integrations.TOP)) {
                OpenComputers.log().info("TheOneProbe found. Enabling integration...");
                TheOneProbePlugin.init(TheOneProbe.theOneProbeImp);
            }
        });
    }
}
