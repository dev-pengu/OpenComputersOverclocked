package io.pengudev.opencomputers.server.tablet;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.common.item.TabletItem;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.common.network.packet.TerminalClosePacket;
import io.pengudev.opencomputers.common.network.packet.TerminalOpenPacket;
import io.pengudev.opencomputers.common.network.packet.TextBufferPacket;
import io.pengudev.opencomputers.server.component.ScreenTextBuffer;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The tablets in players' inventories, on the server, by their ids. A tablet lives while its item is ticked in an
 * inventory; when it hasn't been for a while, it's stopped and saved to its item. Also which tablet's screen each
 * player is looking at.
 */
@Mod.EventBusSubscriber(modid = Constants.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Tablets {

    private static final int TIMEOUT = 10 * 20;

    private static final Map<String, Entry> LOADED = new HashMap<>();
    private static final Map<UUID, String> VIEWERS = new HashMap<>();

    private static long serverTicks;

    private Tablets() {}

    private static final class Entry {

        final TabletWrapper tablet;
        long lastAccess;

        Entry(TabletWrapper tablet) {
            this.tablet = tablet;
        }
    }

    public static synchronized TabletWrapper update(ItemStack stack, ServerPlayer player) {
        TabletWrapper tablet = get(stack, player);
        tablet.update(player, stack);
        return tablet;
    }

    public static synchronized TabletWrapper get(ItemStack stack, ServerPlayer player) {
        String id = TabletItem.id(stack);
        Entry entry = LOADED.get(id);
        if (entry != null && entry.tablet.level != player.level()) {
            LOADED.remove(id);
            entry.tablet.stack = stack;
            entry.tablet.dispose();
            entry = null;
        }
        if (entry == null) {
            entry = new Entry(new TabletWrapper(id, stack, player));
            LOADED.put(id, entry);
        }
        entry.lastAccess = serverTicks;
        entry.tablet.stack = stack;
        return entry.tablet;
    }

    public static synchronized @Nullable TabletWrapper loaded(ItemStack stack) {
        String id = TabletItem.existingId(stack);
        Entry entry = id == null ? null : LOADED.get(id);
        return entry == null ? null : entry.tablet;
    }

    public static synchronized void unload(ItemStack stack) {
        String id = TabletItem.existingId(stack);
        Entry entry = id == null ? null : LOADED.remove(id);
        if (entry != null) {
            entry.tablet.stack = stack;
            dispose(entry.tablet);
        }
    }

    // ----------------------------------------------------------------------- //
    // Looking at a tablet's screen

    public static synchronized void open(ServerPlayer player, TabletWrapper tablet) {
        ScreenTextBuffer buffer = tablet.buffer();
        if (buffer == null) {
            return;
        }
        VIEWERS.put(player.getUUID(), tablet.id);
        NetworkService.sendToPlayer(player,
                new TerminalOpenPacket(BlockPos.ZERO, TabletItem.SCREEN_SLOT, buffer.saveClientState()));
    }

    public static synchronized void close(ServerPlayer player) {
        VIEWERS.remove(player.getUUID());
    }

    public static synchronized @Nullable TabletWrapper viewed(ServerPlayer player) {
        String id = VIEWERS.get(player.getUUID());
        Entry entry = id == null ? null : LOADED.get(id);
        return entry != null && holds(player, id) ? entry.tablet : null;
    }

    private static boolean holds(ServerPlayer player, String id) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.getItem() instanceof TabletItem && id.equals(TabletItem.existingId(stack))) {
                return true;
            }
        }
        return false;
    }

    static synchronized void sendScreen(TabletWrapper tablet, ServerPlayer player) {
        ScreenTextBuffer buffer = tablet.buffer();
        if (buffer == null) {
            return;
        }
        byte[] operations = buffer.takePendingOperations();
        if (!tablet.id.equals(VIEWERS.get(player.getUUID()))) {
            return;
        }
        if (!holds(player, tablet.id)) {
            VIEWERS.remove(player.getUUID());
            NetworkService.sendToPlayer(player, new TerminalClosePacket(BlockPos.ZERO, TabletItem.SCREEN_SLOT));
            return;
        }
        if (operations != null) {
            NetworkService.sendToPlayer(player,
                    new TextBufferPacket(BlockPos.ZERO, TabletItem.SCREEN_SLOT, operations));
        }
    }

    // ----------------------------------------------------------------------- //

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        synchronized (Tablets.class) {
            serverTicks++;
            Iterator<Map.Entry<String, Entry>> it = LOADED.entrySet().iterator();
            while (it.hasNext()) {
                Entry entry = it.next().getValue();
                if (serverTicks - entry.lastAccess > TIMEOUT) {
                    it.remove();
                    dispose(entry.tablet);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLevelSave(LevelEvent.Save e) {
        synchronized (Tablets.class) {
            for (Entry entry : LOADED.values()) {
                if (entry.tablet.level == e.getLevel()) {
                    try {
                        entry.tablet.writeToStack();
                    } catch (RuntimeException ex) {
                        OpenComputers.log().warn("Failed saving a tablet.", ex);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent e) {
        synchronized (Tablets.class) {
            for (Entry entry : List.copyOf(LOADED.values())) {
                dispose(entry.tablet);
            }
            LOADED.clear();
            VIEWERS.clear();
        }
    }

    private static void dispose(TabletWrapper tablet) {
        try {
            tablet.dispose();
        } catch (RuntimeException ex) {
            OpenComputers.log().warn("Failed stopping a tablet.", ex);
        }
    }
}
