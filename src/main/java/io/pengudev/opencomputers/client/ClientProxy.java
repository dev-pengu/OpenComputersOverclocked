package io.pengudev.opencomputers.client;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.client.audio.Beeper;
import io.pengudev.opencomputers.client.audio.RunningSounds;
import io.pengudev.opencomputers.client.datapad.DataPadLookup;
import io.pengudev.opencomputers.client.model.FacadeItemModel;
import io.pengudev.opencomputers.client.model.FacadedCableModel;
import io.pengudev.opencomputers.client.model.PrintModel;
import io.pengudev.opencomputers.client.render.GlyphAtlas;
import io.pengudev.opencomputers.client.render.HologramRenderer;
import io.pengudev.opencomputers.client.render.HoverBootsLayer;
import io.pengudev.opencomputers.client.render.PetRenderer;
import io.pengudev.opencomputers.client.render.WirelessNetworkDebugRenderer;
import io.pengudev.opencomputers.common.CommonProxy;
import io.pengudev.opencomputers.common.block.CableBlock;
import io.pengudev.opencomputers.common.block.CaseBlock;
import io.pengudev.opencomputers.common.block.ChameliumBlock;
import io.pengudev.opencomputers.common.block.ScreenBlock;
import io.pengudev.opencomputers.common.item.FloppyDiskItem;
import io.pengudev.opencomputers.common.item.HoverBootsItem;
import io.pengudev.opencomputers.common.item.PocketGeneratorItem;
import io.pengudev.opencomputers.common.item.TabletItem;
import io.pengudev.opencomputers.common.item.TerminalItem;
import io.pengudev.opencomputers.common.item.TexturePickerItem;
import io.pengudev.opencomputers.common.manual.ManualAPIImpl;
import io.pengudev.opencomputers.common.recipe.RecipeSet;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.common.registry.OCItems;

import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import java.util.stream.Stream;

public class ClientProxy extends CommonProxy {

    public ClientProxy() {
        super();
        MinecraftForge.EVENT_BUS.register(ClientEvents.class);
        MinecraftForge.EVENT_BUS.register(RunningSounds.class);
        MinecraftForge.EVENT_BUS.register(Beeper.class);
        MinecraftForge.EVENT_BUS
                .addListener(HologramRenderer::onRenderLevelStage);
        MinecraftForge.EVENT_BUS.addListener(HologramRenderer::onLevelUnload);
        MinecraftForge.EVENT_BUS.addListener(PetRenderer::onRenderPlayer);
        MinecraftForge.EVENT_BUS.addListener(PetRenderer::onClientTick);
        MinecraftForge.EVENT_BUS.addListener(PetRenderer::onLoggingIn);
        MinecraftForge.EVENT_BUS.addListener(
                WirelessNetworkDebugRenderer::onRenderLevelStage);
        MinecraftForge.EVENT_BUS.addListener(
                WirelessNetworkDebugRenderer::onLoggingOut);
        MinecraftForge.EVENT_BUS.addListener(DataPadLookup::onClientTick);
        MinecraftForge.EVENT_BUS.addListener(DataPadLookup::onItemTooltip);
    }

    @SubscribeEvent
    public void registerKeys(net.minecraftforge.client.event.RegisterKeyMappingsEvent e) {
        DataPadLookup.registerKeys(e);
    }

    @SubscribeEvent
    public void registerOverlays(net.minecraftforge.client.event.RegisterGuiOverlaysEvent e) {
        io.pengudev.opencomputers.client.gui.NanomachinesOverlay.register(e);
    }

    @SubscribeEvent
    public void clientSetup(FMLClientSetupEvent e) {
        e.enqueueWork(ClientProxy::registerItemProperties);
        TexturePickerItem.lookup = TexturePickerLookup::find;
        // Until a server says otherwise, so the manual's pages for it have their flags from the start.
        e.enqueueWork(() -> ManualAPIImpl.INSTANCE.setRecipeSet(RecipeSet.DEFAULT));
        GlyphAtlas.preload();
    }

    @SubscribeEvent
    public void registerBlockColors(RegisterColorHandlersEvent.Block e) {
        e.register((state, level, pos, tintIndex) -> {
            if (tintIndex != 0) {
                return -1;
            }
            return state.hasProperty(CableBlock.COLOR) ? CableBlock.tint(state.getValue(CableBlock.COLOR)) :
                    color(state.getBlock());
        }, blocksWithColor());
    }

    @SubscribeEvent
    public void registerGeometryLoaders(ModelEvent.RegisterGeometryLoaders e) {
        PrintModel.registerLoader(e);
        FacadeItemModel.registerLoader(e);
    }

    @SubscribeEvent
    public void modifyBakingResult(ModelEvent.ModifyBakingResult e) {
        FacadedCableModel.install(e);
    }

    @SubscribeEvent
    public void onModelsBaked(ModelEvent.BakingCompleted e) {
        PrintModel.onBakingCompleted(e);
        FacadedCableModel.onBakingCompleted(e);
        FacadeItemModel.onBakingCompleted(e);
    }

    @SubscribeEvent
    public void addLayers(EntityRenderersEvent.AddLayers e) {
        HoverBootsLayer.addLayers(e);
    }

    @SubscribeEvent
    public void registerItemColors(RegisterColorHandlersEvent.Item e) {
        e.register((stack, tintIndex) -> tintIndex == 1 ? HoverBootsItem.color(stack) : -1, OCItems.HOVER_BOOTS.get());
        e.register((stack, tintIndex) -> {
            if (tintIndex != 0 || !(stack.getItem() instanceof BlockItem item)) {
                return -1;
            }
            return item.getBlock() instanceof CableBlock ? CableBlock.tint(CableBlock.color(stack)) :
                    color(item.getBlock());
        }, blocksWithColor());
    }

    private static Block[] blocksWithColor() {
        return Stream.concat(Stream.of(OCBlocks.CASE_0, OCBlocks.CASE_1, OCBlocks.CASE_2, OCBlocks.CASE_3,
                OCBlocks.SCREEN_0, OCBlocks.SCREEN_1, OCBlocks.SCREEN_2, OCBlocks.CABLE),
                OCBlocks.CHAMELIUM_BLOCKS.values().stream())
                .map(entry -> (Block) entry.get())
                .toArray(Block[]::new);
    }

    private static int color(Block block) {
        if (block instanceof CaseBlock computerCase) {
            return CaseBlock.tierColor(computerCase.tier());
        }
        if (block instanceof ScreenBlock screen) {
            return CaseBlock.tierColor(screen.tier());
        }
        if (block instanceof ChameliumBlock chamelium) {
            return chamelium.tint();
        }
        return -1;
    }

    /** Item properties that item models use to pick textures. */
    private static void registerItemProperties() {
        ItemProperties.register(OCItems.TABLET.get(), Constants.resource(TabletItem.RUNNING_PROPERTY),
                (stack, level, entity, seed) -> TabletItem.isRunning(stack) ? 1 : 0);
        ItemProperties.register(OCItems.POCKET_GENERATOR.get(), Constants.resource(PocketGeneratorItem.LIT_PROPERTY),
                (stack, level, entity, seed) -> PocketGeneratorItem.isLit(stack) ? 1 : 0);
        ItemProperties.register(OCItems.TERMINAL.get(), Constants.resource(TerminalItem.BOUND_PROPERTY),
                (stack, level, entity, seed) -> TerminalItem.isBound(stack) ? 1 : 0);
        ItemProperties.register(
                OCItems.FLOPPY_DISK.get(),
                Constants.resource(FloppyDiskItem.COLOR_PROPERTY),
                (stack, level, entity, seed) -> FloppyDiskItem.colorProperty(FloppyDiskItem.getColor(stack)));
    }
}
