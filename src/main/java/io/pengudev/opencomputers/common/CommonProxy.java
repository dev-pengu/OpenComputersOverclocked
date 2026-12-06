package io.pengudev.opencomputers.common;

import io.pengudev.opencomputers.common.apidoc.ComponentDocs;
import io.pengudev.opencomputers.common.apidoc.CoreComponentDocs;
import io.pengudev.opencomputers.common.block.CableBlock;
import io.pengudev.opencomputers.common.block.DiskDriveBlock;
import io.pengudev.opencomputers.common.block.RackBlock;
import io.pengudev.opencomputers.common.blockentity.RackBlockEntity;
import io.pengudev.opencomputers.common.item.AnalyzerItem;
import io.pengudev.opencomputers.common.item.HoverBootsEvents;
import io.pengudev.opencomputers.common.item.NanomachinesItem;
import io.pengudev.opencomputers.common.loot.AddTableLootModifier;
import io.pengudev.opencomputers.common.loot.LootDisk;
import io.pengudev.opencomputers.common.loot.LootDisks;
import io.pengudev.opencomputers.common.loot.SetLootDiskFunction;
import io.pengudev.opencomputers.common.nanomachines.NanomachinesAPIImpl;
import io.pengudev.opencomputers.common.nanomachines.NanomachinesEvents;
import io.pengudev.opencomputers.common.nanomachines.behavior.DisintegrationProvider;
import io.pengudev.opencomputers.common.nanomachines.behavior.HungryProvider;
import io.pengudev.opencomputers.common.nanomachines.behavior.MagnetProvider;
import io.pengudev.opencomputers.common.nanomachines.behavior.ParticleProvider;
import io.pengudev.opencomputers.common.nanomachines.behavior.PotionProvider;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.common.recipe.RecipeSetEvents;
import io.pengudev.opencomputers.common.registry.*;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.common.registry.OCManuals;
import io.pengudev.opencomputers.common.template.AssemblerTemplates;
import io.pengudev.opencomputers.common.template.DisassemblerTemplates;
import io.pengudev.opencomputers.common.template.DroneTemplate;
import io.pengudev.opencomputers.common.template.MicrocontrollerTemplate;
import io.pengudev.opencomputers.common.template.RobotTemplate;
import io.pengudev.opencomputers.common.template.TabletTemplate;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ComputerConfig;
import io.pengudev.opencomputers.datagen.OCDatagen;
import io.pengudev.opencomputers.integration.ModIntegration;
import io.pengudev.opencomputers.integration.adastra.AdAstraWorldConditions;
import io.pengudev.opencomputers.integration.agricraft.ModAgriCraft;
import io.pengudev.opencomputers.integration.appeng.ModAppEng;
import io.pengudev.opencomputers.integration.bloodmagic.ModBloodMagic;
import io.pengudev.opencomputers.integration.cofh.ModCoFH;
import io.pengudev.opencomputers.integration.computercraft.ModComputerCraft;
import io.pengudev.opencomputers.integration.create.ModCreate;
import io.pengudev.opencomputers.integration.enderstorage.DriverFrequencyOwner;
import io.pengudev.opencomputers.integration.enderstorage.EnderStorageComponentDocs;
import io.pengudev.opencomputers.integration.extendedae.ModExtendedAE;
import io.pengudev.opencomputers.integration.forestry.ModForestry;
import io.pengudev.opencomputers.integration.gregtech.ModGregTech;
import io.pengudev.opencomputers.integration.mekanism.ModMekanism;
import io.pengudev.opencomputers.integration.morered.ModMoreRed;
import io.pengudev.opencomputers.integration.powah.PowahIntegration;
import io.pengudev.opencomputers.integration.projectred.ModProjectRed;
import io.pengudev.opencomputers.integration.railcraft.ModRailcraft;
import io.pengudev.opencomputers.integration.tconstruct.ModTinkersConstruct;
import io.pengudev.opencomputers.integration.theoneprobe.TheOneProbePlugin;
import io.pengudev.opencomputers.integration.tis3d.ModTIS3D;
import io.pengudev.opencomputers.integration.tis3d.TIS3DComponentDocs;
import io.pengudev.opencomputers.integration.vanilla.ModVanilla;
import io.pengudev.opencomputers.integration.wirelessredstone.ModWirelessRedstone;
import io.pengudev.opencomputers.server.SaveHandler;
import io.pengudev.opencomputers.server.chunkloading.ChunkloaderTickets;
import io.pengudev.opencomputers.server.command.DebugWhitelistCommand;
import io.pengudev.opencomputers.server.command.NanomachinesCommand;
import io.pengudev.opencomputers.server.command.NetworkProfilingCommand;
import io.pengudev.opencomputers.server.command.PreventDisassemblingCommand;
import io.pengudev.opencomputers.server.command.SendDebugMessageCommand;
import io.pengudev.opencomputers.server.command.SpawnComputerCommand;
import io.pengudev.opencomputers.server.command.WirelessRenderingCommand;
import io.pengudev.opencomputers.server.component.RobotUpgradeHandlers;
import io.pengudev.opencomputers.server.component.WorldSensorCard;
import io.pengudev.opencomputers.server.driver.DriverRegistry;
import io.pengudev.opencomputers.server.driver.HostBlacklists;
import io.pengudev.opencomputers.server.driver.item.ItemDrivers;
import io.pengudev.opencomputers.server.fs.BufferedFileSystem;
import io.pengudev.opencomputers.server.internet.InternetFilter;
import io.pengudev.opencomputers.server.machine.Callbacks;
import io.pengudev.opencomputers.server.machine.MachineExecutor;
import io.pengudev.opencomputers.server.machine.lua.LuaArchitectures;
import io.pengudev.opencomputers.server.network.WirelessNetwork;
import io.pengudev.opencomputers.server.network.WirelessNetworkDebug;
import io.pengudev.opencomputers.server.tablet.Tablets;

import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.InterModComms;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.minecraftforge.fml.event.lifecycle.InterModEnqueueEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Arrays;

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
        if (ModIntegration.TIS3D.isLoaded()) {
            ModTIS3D.init(eventBus);
        }
        eventBus.addListener(RecipeSetEvents::onRegister);
        MinecraftForge.EVENT_BUS.addListener(RecipeSetEvents::onDatapackSync);
        eventBus.addListener(NanomachinesEvents::onRegisterCapabilities);
        MinecraftForge.EVENT_BUS.addGenericListener(net.minecraft.world.entity.Entity.class,
                NanomachinesEvents::onAttachCapabilities);
        MinecraftForge.EVENT_BUS.addListener(NanomachinesEvents::onPlayerTick);
        MinecraftForge.EVENT_BUS.register(HoverBootsEvents.class);
        MinecraftForge.EVENT_BUS.addListener(NanomachinesEvents::onClone);
        MinecraftForge.EVENT_BUS.addListener(NanomachinesEvents::onLoggedOut);
        MinecraftForge.EVENT_BUS.addListener(NanomachinesEvents::onStartTracking);
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> NanomachinesCommand
                .register(e.getDispatcher()));
        OCMenus.init();
        OCManuals.init();
        OCDatagen.init();
        OCRegistration.REGISTRATE.registerRegistrate();

        MinecraftForge.EVENT_BUS.register(WirelessNetwork.class);
        MinecraftForge.EVENT_BUS.register(MachineExecutor.class);
        MinecraftForge.EVENT_BUS.register(ChunkloaderTickets.class);
        MinecraftForge.EVENT_BUS.register(Tablets.class);
        MinecraftForge.EVENT_BUS.register(io.pengudev.opencomputers.common.blockentity.ComputerUsers.class);
        MinecraftForge.EVENT_BUS.register(SaveHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(RobotUpgradeHandlers.class);
        MinecraftForge.EVENT_BUS.addListener(AnalyzerItem::onEntityInteract);
        MinecraftForge.EVENT_BUS.addListener(RackBlock::onRightClickBlock);
        MinecraftForge.EVENT_BUS.register(RackBlockEntity.class);
        MinecraftForge.EVENT_BUS.addListener(DiskDriveBlock::onRightClickBlock);
        MinecraftForge.EVENT_BUS.addListener(CableBlock::onRightClickBlock);
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> DebugWhitelistCommand
                .register(e.getDispatcher()));
        MinecraftForge.EVENT_BUS
                .addListener((RegisterCommandsEvent e) -> PreventDisassemblingCommand
                        .register(e.getDispatcher()));
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> SendDebugMessageCommand
                .register(e.getDispatcher()));
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> SpawnComputerCommand
                .register(e.getDispatcher()));
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> NetworkProfilingCommand
                .register(e.getDispatcher()));
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> WirelessRenderingCommand
                .register(e.getDispatcher()));
        MinecraftForge.EVENT_BUS.register(WirelessNetworkDebug.class);
        MinecraftForge.EVENT_BUS.register(io.pengudev.opencomputers.server.PetVisibility.class);
        MinecraftForge.EVENT_BUS.addListener(
                (ServerStartingEvent e) -> InternetFilter.warnOnServerStart(e.getServer().isDedicatedServer()));
        MinecraftForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> LootDisks.clearCache());
        MinecraftForge.EVENT_BUS.addListener((AddReloadListenerEvent e) -> e
                .addListener((ResourceManagerReloadListener) manager -> LootDisks
                        .clearCache()));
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
        CoreComponentDocs.register();
        // After every mod's common setup, so everyone's docs are in.
        e.enqueueWork(() -> ComponentDocs.freeze(OCManuals.MANUAL.get()));
        ItemDrivers.register(DriverRegistry.INSTANCE);
        ModVanilla.register(DriverRegistry.INSTANCE);
        if (ModIntegration.COMPUTERCRAFT.isEnabled()) {
            ModComputerCraft.register(DriverRegistry.INSTANCE);
        }
        if (ModIntegration.MORERED.isEnabled()) {
            ModMoreRed.register();
        }
        if (ModIntegration.PROJECTRED.isEnabled()) {
            ModProjectRed.register();
        }
        if (ModIntegration.WIRELESSREDSTONE.isEnabled()) {
            ModWirelessRedstone.register();
        }
        if (ModIntegration.CREATE.isEnabled()) {
            ModCreate.register(DriverRegistry.INSTANCE);
        }
        if (ModIntegration.AE2.isEnabled()) {
            ModAppEng.register(DriverRegistry.INSTANCE);
            if (ModIntegration.EXTENDEDAE.isEnabled()) {
                ModExtendedAE.register(DriverRegistry.INSTANCE);
            }
        }
        if (ModIntegration.GTCEU.isEnabled()) {
            ModGregTech.register(DriverRegistry.INSTANCE);
        }
        if (ModIntegration.FORESTRY.isEnabled()) {
            ModForestry.register(DriverRegistry.INSTANCE);
        }
        if (ModIntegration.ENDERSTORAGE.isEnabled()) {
            DriverRegistry.INSTANCE.add(new DriverFrequencyOwner());
            EnderStorageComponentDocs.register();
        }
        if (ModIntegration.TIS3D.isEnabled()) {
            TIS3DComponentDocs.register();
        }
        if (ModIntegration.ADASTRA.isEnabled()) {
            WorldSensorCard.setConditions(new AdAstraWorldConditions());
        }
        if (ModIntegration.MEKANISM.isEnabled()) {
            ModMekanism.register(DriverRegistry.INSTANCE);
        }
        if (ModIntegration.AGRICRAFT.isEnabled()) {
            ModAgriCraft.register(DriverRegistry.INSTANCE);
        }
        if (ModIntegration.COFH.isEnabled()) {
            ModCoFH.register(DriverRegistry.INSTANCE);
        }
        if (ModIntegration.TCONSTRUCT.isEnabled()) {
            ModTinkersConstruct.register(DriverRegistry.INSTANCE);
        }
        if (ModIntegration.RAILCRAFT.isEnabled()) {
            ModRailcraft.register(DriverRegistry.INSTANCE);
        }
        if (ModIntegration.BLOODMAGIC.isEnabled()) {
            ModBloodMagic.register(DriverRegistry.INSTANCE);
        }
        NanomachinesAPIImpl.INSTANCE.addProvider(new DisintegrationProvider());
        NanomachinesAPIImpl.INSTANCE.addProvider(new HungryProvider());
        NanomachinesAPIImpl.INSTANCE.addProvider(new ParticleProvider());
        NanomachinesAPIImpl.INSTANCE.addProvider(new PotionProvider());
        NanomachinesAPIImpl.INSTANCE.addProvider(new MagnetProvider());
        DriverRegistry.INSTANCE.add(NanomachinesItem.CONVERTER);
        e.enqueueWork(ChunkloaderTickets::register);
        e.enqueueWork(() -> HoverBootsEvents.registerCauldronWashing(OCItems.HOVER_BOOTS.get()));
        MicrocontrollerTemplate.register();
        DroneTemplate.register();
        HostBlacklists.register(DriverRegistry.INSTANCE);
        TabletTemplate.register();
        RobotTemplate.register();
        DisassemblerTemplates.registerDefaults();
        AssemblerTemplates.addFilter(stack -> !Arrays.asList(
                ConfigModules.get(ComputerConfig.class).assemblerBlacklist)
                .contains(ForgeRegistries.ITEMS.getKey(stack.getItem()).toString()));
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
        e.enqueueWork(
                () -> {
                    if (ModIntegration.POWAH.isLoaded()) {
                        PowahIntegration.init();
                    }
                });
    }
}
