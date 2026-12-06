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
import io.pengudev.opencomputers.common.network.packet.AnalyzePacket;
import io.pengudev.opencomputers.common.network.packet.BeepPacket;
import io.pengudev.opencomputers.common.network.packet.BlockActivityPacket;
import io.pengudev.opencomputers.common.network.packet.ClipboardPacket;
import io.pengudev.opencomputers.common.network.packet.ComputerUsersPacket;
import io.pengudev.opencomputers.common.network.packet.FileSystemActivityPacket;
import io.pengudev.opencomputers.common.network.packet.HologramStatePacket;
import io.pengudev.opencomputers.common.network.packet.HologramVolumePacket;
import io.pengudev.opencomputers.common.network.packet.NetworkActivityPacket;
import io.pengudev.opencomputers.common.network.packet.OpenManualPacket;
import io.pengudev.opencomputers.common.network.packet.PetVisibilityPacket;
import io.pengudev.opencomputers.common.network.packet.RecipeSetPacket;
import io.pengudev.opencomputers.common.network.packet.TextBufferPacket;
import io.pengudev.opencomputers.common.network.packet.WirelessNetworkDebugPacket;
import io.pengudev.opencomputers.common.robot.RobotScreens;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.MinecraftForge;

/**
 * Client side packet logic, kept out of the packet classes so that they can be loaded on a
 * dedicated server.
 */
public class ClientPacketHandler {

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

    public static void onNanomachinesSync(
                                          io.pengudev.opencomputers.common.network.packet.NanomachinesSyncPacket packet) {
        var player = player(packet.entityId());
        if (player != null) {
            io.pengudev.opencomputers.common.nanomachines.NanomachinesAPIImpl.INSTANCE.applySync(player,
                    packet.state());
        }
    }

    public static void onNanomachinesInputs(
                                            io.pengudev.opencomputers.common.network.packet.NanomachinesInputsPacket packet) {
        var player = player(packet.entityId());
        var controller = player == null ? null :
                io.pengudev.opencomputers.common.nanomachines.NanomachinesAPIImpl.INSTANCE.getController(player);
        if (controller != null) {
            controller.applyTriggers(packet.inputs());
        }
    }

    public static void onNanomachinesPower(
                                           io.pengudev.opencomputers.common.network.packet.NanomachinesPowerPacket packet) {
        var player = player(packet.entityId());
        var controller = player == null ? null :
                io.pengudev.opencomputers.common.nanomachines.NanomachinesAPIImpl.INSTANCE.getController(player);
        if (controller != null) {
            controller.applyEnergy(packet.energy());
        }
    }

    /** The server's recipe set: the manual shows the pages for it. */
    public static void onRecipeSet(RecipeSetPacket packet) {
        ManualAPIImpl.INSTANCE.setRecipeSet(packet.set());
    }

    public static void onOpenManual(OpenManualPacket packet) {
        DataPadScreen.open(packet.location().orElse(null));
    }

    public static void onClipboard(ClipboardPacket packet) {
        Minecraft.getInstance().keyboardHandler.setClipboard(packet.text());
    }

    /** Posts the client side access event, which plays the sound (see {@link ClientEvents}). */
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

    /** Posts the client side network activity event. */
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

    /** Applies changes to a screen's text buffer. */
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
