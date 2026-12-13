package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.StateAware;
import io.pengudev.opencomputers.api.component.RackBusConnectable;
import io.pengudev.opencomputers.api.component.RackMountable;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.network.Analyzable;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.common.blockentity.RackBlockEntity;
import io.pengudev.opencomputers.common.item.TerminalItem;
import io.pengudev.opencomputers.common.item.data.TerminalData;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.common.network.packet.TerminalClosePacket;
import io.pengudev.opencomputers.common.network.packet.TerminalOpenPacket;
import io.pengudev.opencomputers.common.network.packet.TextBufferPacket;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.NetworkConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * A terminal server: a virtual screen and keyboard in a rack, used remotely with remote terminals bound to it.
 * Wiring it to a side of the rack makes its screen and keyboard components there. Up to four terminals can be bound
 * to one; binding more unbinds the oldest. Server side only.
 */
public class TerminalServer implements RackMountable, EnvironmentHost, Analyzable, DeviceInfo {

    public static final int TERMINALS_PER_SERVER = 4;
    private static final String TAG_BUFFER = "oc:buffer";
    private static final String TAG_KEYBOARD = "oc:keyboard";
    private static final String TAG_KEYS = "oc:keys";

    private static final Map<String, String> DEVICE_INFO = Map.of(
            DeviceAttribute.Class, DeviceClass.Generic,
            DeviceAttribute.Description, "Terminal server",
            DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
            DeviceAttribute.Product, "RemoteViewing EX");

    private static final Map<String, TerminalServer> LOADED = new HashMap<>();

    private final RackBlockEntity rack;
    private final int slot;
    private final Node node;
    private final ScreenTextBuffer buffer;
    private final Keyboard keyboard;
    private final List<String> keys = new ArrayList<>();
    private final Set<UUID> viewers = new HashSet<>();

    public TerminalServer(RackBlockEntity rack, int slot) {
        this.rack = rack;
        this.slot = slot;
        node = NetworkAPIImpl.INSTANCE.newNode(this, Visibility.None).create();
        buffer = new ScreenTextBuffer(this, 2);
        keyboard = new Keyboard(this);
        keyboard.setUsableOverride((keyboard, player) -> holdsBoundTerminal(player));
    }

    public static synchronized @Nullable TerminalServer find(String address) {
        return LOADED.get(address);
    }

    public static synchronized void clear() {
        LOADED.clear();
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return DEVICE_INFO;
    }

    public ScreenTextBuffer buffer() {
        return buffer;
    }

    public double range() {
        return ConfigModules.get(NetworkConfig.class).maxWirelessRange(1);
    }

    // ----------------------------------------------------------------------- //
    // Terminals

    /** Binds the terminal to this server, with a new key. */
    public void bind(ItemStack terminal) {
        String old = TerminalData.key(terminal);
        if (old != null) {
            keys.remove(old);
        }
        while (keys.size() >= TERMINALS_PER_SERVER) {
            keys.remove(0);
        }
        String key = UUID.randomUUID().toString();
        keys.add(key);
        TerminalData.bind(terminal, key, node.address());
        rack.markChanged(slot);
        rack.setChanged();
    }

    private boolean isBound(ItemStack stack) {
        return stack.getItem() instanceof TerminalItem && keys.contains(TerminalData.key(stack)) &&
                node.address() != null && node.address().equals(TerminalData.server(stack));
    }

    private boolean holdsBoundTerminal(Player player) {
        return isBound(player.getMainHandItem()) || isBound(player.getOffhandItem());
    }

    private boolean isInRange(Player player) {
        Level level = rack.getLevel();
        double range = range();
        return level != null && player.level() == level && player.isAlive() && !rack.isRemoved() &&
                player.distanceToSqr(xPosition(), yPosition(), zPosition()) < range * range;
    }

    public boolean isViewer(Player player) {
        synchronized (viewers) {
            if (!viewers.contains(player.getUUID())) {
                return false;
            }
        }
        return isInRange(player) && holdsBoundTerminal(player);
    }

    public void open(ServerPlayer player, ItemStack terminal) {
        if (!isInRange(player)) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable(TerminalItem.OUT_OF_RANGE),
                    true);
            return;
        }
        if (!isBound(terminal)) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable(TerminalItem.INVALID_KEY),
                    true);
            return;
        }
        synchronized (viewers) {
            viewers.add(player.getUUID());
        }
        NetworkService.sendToPlayer(player, new TerminalOpenPacket(rack.getBlockPos(), slot,
                buffer.saveClientState()));
    }

    public void close(Player player) {
        synchronized (viewers) {
            viewers.remove(player.getUUID());
        }
    }

    // ----------------------------------------------------------------------- //
    // ManagedEnvironment

    @Override
    public Node node() {
        return node;
    }

    @Override
    public boolean canUpdate() {
        return true;
    }

    @Override
    public void update() {
        if (node.network() == null) {
            return;
        }
        buffer.update();
        byte[] operations = buffer.takePendingOperations();
        MinecraftServer server = OpenComputers.getMinecraftServer();
        if (server == null) {
            return;
        }
        List<UUID> current;
        synchronized (viewers) {
            current = List.copyOf(viewers);
        }
        for (UUID id : current) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null || !isInRange(player) || !holdsBoundTerminal(player)) {
                close(player == null ? null : player, id);
                continue;
            }
            if (operations != null) {
                NetworkService.sendToPlayer(player, new TextBufferPacket(rack.getBlockPos(), slot, operations));
            }
        }
    }

    private void close(@Nullable ServerPlayer player, UUID id) {
        synchronized (viewers) {
            viewers.remove(id);
        }
        if (player != null) {
            NetworkService.sendToPlayer(player, new TerminalClosePacket(rack.getBlockPos(), slot));
        }
    }

    @Override
    public void onConnect(Node node) {
        if (node == this.node) {
            node.connect(buffer.node());
            node.connect(keyboard.node());
            buffer.node().connect(keyboard.node());
            synchronized (TerminalServer.class) {
                LOADED.putIfAbsent(node.address(), this);
            }
        }
    }

    @Override
    public void onDisconnect(Node node) {
        if (node == this.node) {
            buffer.node().remove();
            keyboard.node().remove();
            synchronized (TerminalServer.class) {
                LOADED.remove(node.address(), this);
            }
            MinecraftServer server = OpenComputers.getMinecraftServer();
            List<UUID> current;
            synchronized (viewers) {
                current = List.copyOf(viewers);
            }
            for (UUID id : current) {
                close(server == null ? null : server.getPlayerList().getPlayer(id), id);
            }
        }
    }

    @Override
    public void onMessage(Message message) {}

    @Override
    public void load(CompoundTag nbt) {
        node.load(nbt.getCompound("node"));
        buffer.load(nbt.getCompound(TAG_BUFFER));
        keyboard.load(nbt.getCompound(TAG_KEYBOARD));
        keys.clear();
        ListTag list = nbt.getList(TAG_KEYS, Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            keys.add(list.getString(i));
        }
    }

    @Override
    public void save(CompoundTag nbt) {
        CompoundTag nodeTag = new CompoundTag();
        node.save(nodeTag);
        nbt.put("node", nodeTag);
        CompoundTag bufferTag = new CompoundTag();
        buffer.save(bufferTag);
        nbt.put(TAG_BUFFER, bufferTag);
        CompoundTag keyboardTag = new CompoundTag();
        keyboard.save(keyboardTag);
        nbt.put(TAG_KEYBOARD, keyboardTag);
        nbt.put(TAG_KEYS, keysTag());
    }

    private ListTag keysTag() {
        ListTag list = new ListTag();
        for (String key : keys) {
            list.add(StringTag.valueOf(key));
        }
        return list;
    }

    // ----------------------------------------------------------------------- //
    // RackMountable

    @Override
    public CompoundTag getData() {
        CompoundTag nbt = new CompoundTag();
        nbt.put("keys", keysTag());
        if (node.address() != null) {
            nbt.putString("terminalAddress", node.address());
        }
        return nbt;
    }

    @Override
    public int getConnectableCount() {
        return 0;
    }

    @Override
    public @Nullable RackBusConnectable getConnectableAt(int index) {
        return null;
    }

    @Override
    public boolean onActivate(Player player, float hitX, float hitY) {
        ItemStack stack = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (!(stack.getItem() instanceof TerminalItem)) {
            return false;
        }
        if (node.address() == null) {
            NetworkAPIImpl.INSTANCE.joinNewNetwork(node);
        }
        bind(stack);
        player.getInventory().setChanged();
        return true;
    }

    @Override
    public EnumSet<State> getCurrentState() {
        return EnumSet.noneOf(StateAware.State.class);
    }

    // ----------------------------------------------------------------------- //
    // EnvironmentHost, for the screen and keyboard

    @Override
    public Level level() {
        return rack.getLevel();
    }

    @Override
    public double xPosition() {
        return rack.xPosition();
    }

    @Override
    public double yPosition() {
        return rack.yPosition();
    }

    @Override
    public double zPosition() {
        return rack.zPosition();
    }

    @Override
    public void markDirty() {
        rack.markDirty();
    }

    @Override
    public Node[] onAnalyze(ItemStack analyzer, UseOnContext context) {
        return new Node[] { buffer.node(), keyboard.node() };
    }
}
