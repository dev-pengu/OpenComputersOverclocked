package io.pengudev.opencomputers.common.recipe;

import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.common.network.packet.RecipeSetPacket;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.registries.RegisterEvent;

import java.util.List;

/** Registers {@link RecipeSetCondition} and tells clients the active {@link RecipeSet}. */
public final class RecipeSetEvents {

    private RecipeSetEvents() {}

    /** On the mod event bus. Conditions are registered with the recipe serializers, before data packs load. */
    public static void onRegister(RegisterEvent e) {
        if (e.getRegistryKey().equals(Registries.RECIPE_SERIALIZER)) {
            CraftingHelper.register(RecipeSetCondition.SERIALIZER);
        }
    }

    /** On the Forge event bus: when a player joins, and for everyone after {@code /reload}. */
    public static void onDatapackSync(OnDatapackSyncEvent e) {
        List<ServerPlayer> players = e.getPlayer() != null ? List.of(e.getPlayer()) : e.getPlayerList().getPlayers();
        RecipeSetPacket packet = new RecipeSetPacket(RecipeSet.active());
        players.forEach(player -> NetworkService.sendToPlayer(player, packet));
    }
}
