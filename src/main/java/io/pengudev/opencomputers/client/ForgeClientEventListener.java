package io.pengudev.opencomputers.client;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.client.datapad.DataPadLookup;
import io.pengudev.opencomputers.client.render.HologramRenderer;
import io.pengudev.opencomputers.client.render.PetRenderer;
import io.pengudev.opencomputers.client.render.ScreenRenderer;
import io.pengudev.opencomputers.client.render.WirelessNetworkDebugRenderer;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ForgeClientEventListener {

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        ScreenRenderer.onRenderLevelStage(event);
        HologramRenderer.onRenderLevelStage(event);
        WirelessNetworkDebugRenderer.onRenderLevelStage(event);
    }

    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Post event) {
        PetRenderer.onRenderPlayer(event);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        PetRenderer.onClientTick(event);
        DataPadLookup.onClientTick(event);
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        HologramRenderer.onLevelUnload(event);
        ScreenRenderer.onLevelUnload(event);
    }

    @SubscribeEvent
    public static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        PetRenderer.onLoggingIn(event);
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        WirelessNetworkDebugRenderer.onLoggingOut(event);
    }

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        DataPadLookup.onItemTooltip(event);
    }
}
