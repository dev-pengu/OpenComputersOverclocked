package io.pengudev.opencomputers.server.chunkloading;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.OpenComputers;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.world.ForgeChunkManager;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * The chunks forced by chunkloader upgrades, which Forge keeps in the world save, owned by the upgrades' addresses.
 * When the world loads, the upgrades that load chunks aren't back yet: their chunks are kept until they reclaim
 * them, and released at the next world save if they don't.
 */
@Mod.EventBusSubscriber(modid = Constants.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ChunkloaderTickets {

    public record Restored(ResourceKey<Level> dimension, LongSet chunks) {}

    private static final Map<UUID, Restored> RESTORED = new HashMap<>();

    private ChunkloaderTickets() {}

    public static void register() {
        ForgeChunkManager.setForcedChunkLoadingCallback(Constants.MOD_ID, (level, helper) -> {
            synchronized (RESTORED) {
                helper.getEntityTickets().forEach((owner, chunks) -> {
                    LongSet all = new LongOpenHashSet(chunks.getFirst());
                    all.addAll(chunks.getSecond());
                    RESTORED.put(owner, new Restored(level.dimension(), all));
                });
            }
        });
    }

    public static @Nullable Restored reclaim(UUID owner) {
        synchronized (RESTORED) {
            return RESTORED.remove(owner);
        }
    }

    public static void clear() {
        synchronized (RESTORED) {
            RESTORED.clear();
        }
    }

    public static void force(ServerLevel level, UUID owner, long chunk, boolean add) {
        ChunkPos pos = new ChunkPos(chunk);
        ForgeChunkManager.forceChunk(level, Constants.MOD_ID, owner, pos.x, pos.z, add, true);
    }

    @SubscribeEvent
    public static void onLevelSave(LevelEvent.Save e) {
        if (!(e.getLevel() instanceof ServerLevel level)) {
            return;
        }
        synchronized (RESTORED) {
            Iterator<Map.Entry<UUID, Restored>> it = RESTORED.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<UUID, Restored> entry = it.next();
                if (entry.getValue().dimension() != level.dimension()) {
                    continue;
                }
                OpenComputers.log().warn("A chunkloader upgrade's chunks have been orphaned! Address: {}. " +
                        "Releasing them.", entry.getKey());
                for (long chunk : entry.getValue().chunks()) {
                    force(level, entry.getKey(), chunk, false);
                }
                it.remove();
            }
        }
    }
}
