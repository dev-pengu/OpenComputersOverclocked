package io.pengudev.opencomputers.client;

import io.pengudev.opencomputers.api.event.FileSystemAccessEvent;
import io.pengudev.opencomputers.api.event.NetworkActivityEvent;
import io.pengudev.opencomputers.client.audio.Beeper;
import io.pengudev.opencomputers.client.datapad.DataPadScreen;
import io.pengudev.opencomputers.client.render.PetRenderer;
import io.pengudev.opencomputers.client.render.WirelessNetworkDebugRenderer;
import io.pengudev.opencomputers.common.blockentity.ActivityLight;
import io.pengudev.opencomputers.common.blockentity.ComputerUsers;
import io.pengudev.opencomputers.common.blockentity.HologramBlockEntity;
import io.pengudev.opencomputers.common.blockentity.ScreenBlockEntity;
import io.pengudev.opencomputers.common.item.TabletItem;
import io.pengudev.opencomputers.common.manual.ManualAPIImpl;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.common.network.NetworkService.NetPacket;
import io.pengudev.opencomputers.common.network.packet.AnalyzePacket;
import io.pengudev.opencomputers.common.network.packet.BeepPacket;
import io.pengudev.opencomputers.common.network.packet.BlockActivityPacket;
import io.pengudev.opencomputers.common.network.packet.ClipboardPacket;
import io.pengudev.opencomputers.common.network.packet.ComputerUsersPacket;
import io.pengudev.opencomputers.common.network.packet.FileSystemActivityPacket;
import io.pengudev.opencomputers.common.network.packet.HologramStatePacket;
import io.pengudev.opencomputers.common.network.packet.HologramVolumePacket;
import io.pengudev.opencomputers.common.network.packet.NanomachinesInputsPacket;
import io.pengudev.opencomputers.common.network.packet.NanomachinesPowerPacket;
import io.pengudev.opencomputers.common.network.packet.NanomachinesSyncPacket;
import io.pengudev.opencomputers.common.network.packet.NetworkActivityPacket;
import io.pengudev.opencomputers.common.network.packet.OpenManualPacket;
import io.pengudev.opencomputers.common.network.packet.PetVisibilityPacket;
import io.pengudev.opencomputers.common.network.packet.RecipeSetPacket;
import io.pengudev.opencomputers.common.network.packet.TerminalClosePacket;
import io.pengudev.opencomputers.common.network.packet.TerminalOpenPacket;
import io.pengudev.opencomputers.common.network.packet.TextBufferPacket;
import io.pengudev.opencomputers.common.network.packet.WirelessNetworkDebugPacket;
import io.pengudev.opencomputers.common.robot.RobotScreens;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.MinecraftForge;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Client side packet logic, kept out of the packet classes so that they can be loaded on a dedicated server.
 * {@link NetworkService} hands every packet a client receives to {@link #handle}, only on a client.
 */
public class ClientPacketHandler {

    private static final Map<Class<?>, Consumer<?>> HANDLERS = new HashMap<>();

    static {
        on(AnalyzePacket.class, ClientPacketHandler::onAnalyze);
        on(BeepPacket.class, ClientPacketHandler::onBeep);
        on(BlockActivityPacket.class, ClientPacketHandler::onBlockActivity);
        on(ClipboardPacket.class, ClientPacketHandler::onClipboard);
        on(ComputerUsersPacket.class, ClientPacketHandler::onComputerUsers);
        on(FileSystemActivityPacket.class, ClientPacketHandler::onFileSystemActivity);
        on(HologramStatePacket.class, ClientPacketHandler::onHologramState);
        on(HologramVolumePacket.class, ClientPacketHandler::onHologramVolume);
        on(NanomachinesInputsPacket.class, ClientPacketHandler::onNanomachinesInputs);
        on(NanomachinesPowerPacket.class, ClientPacketHandler::onNanomachinesPower);
        on(NanomachinesSyncPacket.class, ClientPacketHandler::onNanomachinesSync);
        on(NetworkActivityPacket.class, ClientPacketHandler::onNetworkActivity);
        on(OpenManualPacket.class, ClientPacketHandler::onOpenManual);
        on(PetVisibilityPacket.class, ClientPacketHandler::onPetVisibility);
        on(RecipeSetPacket.class, ClientPacketHandler::onRecipeSet);
        on(TerminalClosePacket.class, ClientTerminals::close);
        on(TerminalOpenPacket.class, ClientTerminals::open);
        on(TextBufferPacket.class, ClientPacketHandler::onTextBuffer);
        on(WirelessNetworkDebugPacket.class, ClientPacketHandler::onWirelessNetworkDebug);
    }

    private static <T extends NetPacket> void on(Class<T> type, Consumer<T> handler) {
        HANDLERS.put(type, handler);
    }

    @SuppressWarnings("unchecked")
    public static void handle(NetPacket packet) {
        Consumer<NetPacket> handler = (Consumer<NetPacket>) HANDLERS.get(packet.getClass());
        if (handler == null) {
            throw new IllegalStateException("No client handler for " + packet.getClass().getSimpleName());
        }
        handler.accept(packet);
    }

    public static void checkHandlers() {
        for (Class<?> type : NetworkService.clientbound()) {
            if (!HANDLERS.containsKey(type)) {
                throw new IllegalStateException("No client handler for " + type.getSimpleName());
            }
        }
    }

    public static void onAnalyze(AnalyzePacket packet) {
        if (Screen.hasControlDown()) {
            Minecraft.getInstance().keyboardHandler.setClipboard(packet.address());
            if (Minecraft.getInstance().player != null) {
                Minecraft.getInstance().player
                        .sendSystemMessage(
                                net.minecraft.network.chat.Component.translatable(
                                        io.pengudev.opencomputers.common.item.AnalyzerItem.ADDRESS_COPIED));
            }
        }
    }

    public static void onComputerUsers(ComputerUsersPacket packet) {
        Level level = Minecraft.getInstance().level;
        if (level != null && level.isLoaded(packet.pos()) &&
                level.getBlockEntity(packet.pos()) instanceof ComputerUsers.Holder holder) {
            holder.users().set(packet.users());
        }
    }

    public static void onBeep(BeepPacket packet) {
        Beeper.play(packet.position(), packet.pattern(), packet.frequency(), packet.duration());
    }

    public static void onPetVisibility(PetVisibilityPacket packet) {
        PetRenderer.onVisibility(packet);
    }

    public static void onWirelessNetworkDebug(WirelessNetworkDebugPacket packet) {
        WirelessNetworkDebugRenderer.update(packet);
    }

    public static void onBlockActivity(BlockActivityPacket packet) {
        Level level = Minecraft.getInstance().level;
        if (level != null && level.getBlockEntity(packet
                .pos()) instanceof ActivityLight light) {
            light.onActivity();
        }
    }

    public static void onHologramVolume(HologramVolumePacket packet) {
        Level level = Minecraft.getInstance().level;
        if (level != null && level.getBlockEntity(
                packet.pos()) instanceof HologramBlockEntity hologram) {
            hologram.applyVolume(packet);
        }
    }

    public static void onHologramState(HologramStatePacket packet) {
        Level level = Minecraft.getInstance().level;
        if (level != null && level.getBlockEntity(
                packet.pos()) instanceof HologramBlockEntity hologram) {
            hologram.applyState(packet.state());
        }
    }

    private static @org.jetbrains.annotations.Nullable net.minecraft.world.entity.player.Player player(int id) {
        Level level = Minecraft.getInstance().level;
        return level != null && level.getEntity(id) instanceof net.minecraft.world.entity.player.Player player ?
                player : null;
    }

    public static void onNanomachinesSync(NanomachinesSyncPacket packet) {
        var player = player(packet.entityId());
        if (player != null) {
            io.pengudev.opencomputers.common.nanomachines.NanomachinesAPIImpl.INSTANCE.applySync(player,
                    packet.state());
        }
    }

    public static void onNanomachinesInputs(NanomachinesInputsPacket packet) {
        var player = player(packet.entityId());
        var controller = player == null ? null :
                io.pengudev.opencomputers.common.nanomachines.NanomachinesAPIImpl.INSTANCE.getController(player);
        if (controller != null) {
            controller.applyTriggers(packet.inputs());
        }
    }

    public static void onNanomachinesPower(NanomachinesPowerPacket packet) {
        var player = player(packet.entityId());
        var controller = player == null ? null :
                io.pengudev.opencomputers.common.nanomachines.NanomachinesAPIImpl.INSTANCE.getController(player);
        if (controller != null) {
            controller.applyEnergy(packet.energy());
        }
    }

    public static void onRecipeSet(RecipeSetPacket packet) {
        ManualAPIImpl.INSTANCE.setRecipeSet(packet.set());
    }

    public static void onOpenManual(OpenManualPacket packet) {
        DataPadScreen.open(packet.location().orElse(null));
    }

    public static void onClipboard(ClipboardPacket packet) {
        Minecraft.getInstance().keyboardHandler.setClipboard(packet.text());
    }

    public static void onFileSystemActivity(FileSystemActivityPacket packet) {
        Level level = Minecraft.getInstance().level;
        if (level == null || !level.dimension().location().equals(packet.dimension())) {
            return;
        }
        BlockEntity blockEntity = packet.blockEntity() == null ? null : level.getBlockEntity(packet.blockEntity());
        MinecraftForge.EVENT_BUS.post(
                blockEntity != null ? new FileSystemAccessEvent.Client(packet.sound(), blockEntity, packet.data()) :
                        new FileSystemAccessEvent.Client(
                                packet.sound(), level, packet.x(), packet.y(), packet.z(), packet.data()));
    }

    public static void onNetworkActivity(NetworkActivityPacket packet) {
        Level level = Minecraft.getInstance().level;
        if (level == null || !level.dimension().location().equals(packet.dimension())) {
            return;
        }
        BlockEntity blockEntity = packet.blockEntity() == null ? null : level.getBlockEntity(packet.blockEntity());
        MinecraftForge.EVENT_BUS.post(blockEntity != null ?
                new NetworkActivityEvent.Client(blockEntity, packet.data()) :
                new NetworkActivityEvent.Client(level, packet.x(), packet.y(),
                        packet.z(), packet.data()));
    }

    public static void onTextBuffer(TextBufferPacket packet) {
        if (packet.slot() == RobotScreens.SCREEN_SLOT) {
            io.pengudev.opencomputers.client.gui.RobotScreen.onTextBuffer(packet);
            return;
        }
        if (packet.slot() >= 0 || packet.slot() == TabletItem.SCREEN_SLOT) {
            ClientTerminals.onTextBuffer(packet);
            return;
        }
        Level level = Minecraft.getInstance().level;
        if (level != null && level.getBlockEntity(packet.pos()) instanceof ScreenBlockEntity screen) {
            screen.buffer().applyOperations(packet.operations());
        }
    }
}
