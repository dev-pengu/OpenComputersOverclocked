package io.pengudev.opencomputers.common.network.packet;

import io.pengudev.opencomputers.api.machine.Machine;
import io.pengudev.opencomputers.common.menu.CaseMenu;
import io.pengudev.opencomputers.common.menu.DroneMenu;
import io.pengudev.opencomputers.common.menu.RobotMenu;
import io.pengudev.opencomputers.common.network.NetworkService;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

/** The power button in a computer's interface: turns the computer of the player's open menu on or off. */
public record ComputerPowerPacket(boolean on) implements NetworkService.ServerboundPacket {

    public static ComputerPowerPacket decode(FriendlyByteBuf buffer) {
        return new ComputerPowerPacket(buffer.readBoolean());
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBoolean(on);
    }

    @Override
    public void handle(ServerPlayer player) {
        if (!player.containerMenu.stillValid(player)) {
            return;
        }
        if (player.containerMenu instanceof DroneMenu droneMenu) {
            if (droneMenu.drone() != null) {
                if (on) {
                    droneMenu.drone().start();
                } else {
                    droneMenu.drone().stop();
                }
            }
            return;
        }
        Machine machine = player.containerMenu instanceof CaseMenu menu ? menu.computer().machine() :
                player.containerMenu instanceof RobotMenu robotMenu &&
                        robotMenu.robot() != null ? robotMenu.robot().machine() : null;
        if (machine == null) {
            return;
        }
        if (on) {
            machine.start();
        } else {
            machine.stop();
        }
    }
}
