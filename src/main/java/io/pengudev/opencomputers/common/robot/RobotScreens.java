package io.pengudev.opencomputers.common.robot;

import io.pengudev.opencomputers.common.menu.RobotMenu;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.common.network.packet.TextBufferPacket;
import io.pengudev.opencomputers.server.component.ScreenTextBuffer;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Sends the changes of a robot's screen to the players looking at it in its GUI. The packets use the
 * {@link #SCREEN_SLOT} "slot", and the client applies them to the open robot GUI.
 */
public final class RobotScreens {

    public static final int SCREEN_SLOT = -3;

    private RobotScreens() {}

    static void update(Robot robot) {
        ScreenTextBuffer buffer = robot.screen();
        if (buffer == null) {
            return;
        }
        byte[] operations = buffer.takePendingOperations();
        if (operations == null) {
            return;
        }
        MinecraftServer server = robot.level().getServer();
        if (server == null) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.containerMenu instanceof RobotMenu menu && menu.robot() == robot) {
                NetworkService.sendToPlayer(player, new TextBufferPacket(robot.pos(), SCREEN_SLOT, operations));
            }
        }
    }

    static void closeAll(Robot robot) {
        if (robot.level() == null || robot.level().getServer() == null) {
            return;
        }
        for (ServerPlayer player : robot.level().getServer().getPlayerList().getPlayers()) {
            if (player.containerMenu instanceof RobotMenu menu && menu.robot() == robot) {
                player.closeContainer();
            }
        }
    }
}
