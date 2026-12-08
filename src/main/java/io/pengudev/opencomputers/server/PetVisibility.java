package io.pengudev.opencomputers.server;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.common.network.packet.PetVisibilityPacket;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Which players asked for their pet to be hidden (their client's {@code hideOwnPet} option), relayed to everyone so
 * their pet is hidden on all clients, not just their own. Keyed by UUID.
 */
@Mod.EventBusSubscriber(modid = Constants.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PetVisibility {

    private static final Set<UUID> HIDDEN = ConcurrentHashMap.newKeySet();

    private PetVisibility() {}

    public static void set(ServerPlayer player, boolean visible) {
        UUID id = player.getUUID();
        boolean changed = visible ? HIDDEN.remove(id) : HIDDEN.add(id);
        if (changed) {
            NetworkService.sendToAll(new PetVisibilityPacket(Map.of(id, visible)));
        }
    }

    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer player) {
            Map<UUID, Boolean> hidden = new HashMap<>();
            HIDDEN.forEach(id -> hidden.put(id, false));
            NetworkService.sendToPlayer(player, new PetVisibilityPacket(hidden));
        }
    }

    @SubscribeEvent
    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent e) {
        HIDDEN.remove(e.getEntity().getUUID());
    }
}
