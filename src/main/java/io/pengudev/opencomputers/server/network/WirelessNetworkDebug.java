package io.pengudev.opencomputers.server.network;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.network.WirelessEndpoint;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.common.network.packet.WirelessNetworkDebugPacket;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Shows players who asked for it ({@code /oc_renderWirelessNetwork}) the wireless endpoints registered around them, by
 * sending them the endpoints' positions once a second. This shows what's in it instead, on any server.
 */
@Mod.EventBusSubscriber(modid = Constants.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WirelessNetworkDebug {

    private static final int INTERVAL_TICKS = 20;

    private static final Set<UUID> WATCHERS = ConcurrentHashMap.newKeySet();

    private static int ticks;

    private WirelessNetworkDebug() {}

    public static boolean isEnabled(ServerPlayer player) {
        return WATCHERS.contains(player.getUUID());
    }

    public static void setEnabled(ServerPlayer player, boolean enabled) {
        if (enabled) {
            WATCHERS.add(player.getUUID());
            send(player);
        } else if (WATCHERS.remove(player.getUUID())) {
            NetworkService.sendToPlayer(player, WirelessNetworkDebugPacket.CLEAR);
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || WATCHERS.isEmpty() || ++ticks < INTERVAL_TICKS) {
            return;
        }
        ticks = 0;
        for (UUID id : WATCHERS) {
            ServerPlayer player = e.getServer().getPlayerList().getPlayer(id);
            if (player == null) {
                WATCHERS.remove(id);
            } else {
                send(player);
            }
        }
    }

    @SubscribeEvent
    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent e) {
        WATCHERS.remove(e.getEntity().getUUID());
    }

    private static void send(ServerPlayer player) {
        double range = player.server.getPlayerList().getViewDistance() * 16.0;
        double rangeSq = range * range;
        List<BlockPos> blocks = new ArrayList<>();
        List<BlockPos> others = new ArrayList<>();
        for (WirelessEndpoint endpoint : WirelessNetwork.endpoints(player.level().dimension())) {
            BlockPos pos = new BlockPos(endpoint.x(), endpoint.y(), endpoint.z());
            if (pos.distToCenterSqr(player.position()) <= rangeSq) {
                (endpoint instanceof BlockEntity ? blocks : others).add(pos);
            }
        }
        NetworkService.sendToPlayer(player, new WirelessNetworkDebugPacket(blocks, others));
    }
}
