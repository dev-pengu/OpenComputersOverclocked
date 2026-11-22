package io.pengudev.opencomputers.client;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.CommonProxy;
import io.pengudev.opencomputers.common.item.FloppyDiskItem;
import io.pengudev.opencomputers.common.registry.OCItems;

import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public class ClientProxy extends CommonProxy {

    public ClientProxy() {
        super();
        MinecraftForge.EVENT_BUS.register(ClientEvents.class);
    }

    @SubscribeEvent
    public void clientSetup(FMLClientSetupEvent e) {
        e.enqueueWork(ClientProxy::registerItemProperties);
    }

    /** Item properties that item models use to pick textures. */
    private static void registerItemProperties() {
        ItemProperties.register(
                OCItems.FLOPPY_DISK.get(),
                Constants.resource(FloppyDiskItem.COLOR_PROPERTY),
                (stack, level, entity, seed) -> FloppyDiskItem.colorProperty(FloppyDiskItem.getColor(stack)));
    }
}
