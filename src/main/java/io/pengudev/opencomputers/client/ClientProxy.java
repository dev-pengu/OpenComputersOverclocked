package io.pengudev.opencomputers.client;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.client.render.GlyphAtlas;
import io.pengudev.opencomputers.common.CommonProxy;
import io.pengudev.opencomputers.common.block.CaseBlock;
import io.pengudev.opencomputers.common.block.ScreenBlock;
import io.pengudev.opencomputers.common.item.FloppyDiskItem;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.common.registry.OCItems;

import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public class ClientProxy extends CommonProxy {

    private static final int CABLE_COLOR = 0xABABAB;

    public ClientProxy() {
        super();
        MinecraftForge.EVENT_BUS.register(ClientEvents.class);
    }

    @SubscribeEvent
    public void clientSetup(FMLClientSetupEvent e) {
        e.enqueueWork(ClientProxy::registerItemProperties);
        GlyphAtlas.preload();
    }

    /** Cases and screens are tinted by tier, cables light gray, like in the original. */
    @SubscribeEvent
    public void registerBlockColors(RegisterColorHandlersEvent.Block e) {
        e.register((state, level, pos, tintIndex) -> tintIndex == 0 ? color(state.getBlock()) : -1,
                blocksWithColor());
    }

    @SubscribeEvent
    public void registerItemColors(RegisterColorHandlersEvent.Item e) {
        e.register((stack, tintIndex) -> tintIndex == 0 && stack.getItem() instanceof BlockItem item ?
                color(item.getBlock()) : -1, blocksWithColor());
    }

    private static Block[] blocksWithColor() {
        return new Block[] { OCBlocks.CASE_0.get(), OCBlocks.CASE_1.get(), OCBlocks.CASE_2.get(),
                OCBlocks.CASE_3.get(), OCBlocks.SCREEN_0.get(), OCBlocks.SCREEN_1.get(), OCBlocks.SCREEN_2.get(),
                OCBlocks.CABLE.get() };
    }

    private static int color(Block block) {
        if (block instanceof CaseBlock computerCase) {
            return CaseBlock.tierColor(computerCase.tier());
        }
        if (block instanceof ScreenBlock screen) {
            return CaseBlock.tierColor(screen.tier());
        }
        return CABLE_COLOR;
    }

    /** Item properties that item models use to pick textures. */
    private static void registerItemProperties() {
        ItemProperties.register(
                OCItems.FLOPPY_DISK.get(),
                Constants.resource(FloppyDiskItem.COLOR_PROPERTY),
                (stack, level, entity, seed) -> FloppyDiskItem.colorProperty(FloppyDiskItem.getColor(stack)));
    }
}
