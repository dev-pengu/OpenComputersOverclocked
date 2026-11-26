package io.pengudev.opencomputers.client.gui;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.nanomachines.NanomachineController;
import io.pengudev.opencomputers.common.nanomachines.NanomachinesAPIImpl;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.NanomachinesConfig;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;

/** How charged the player's nanomachines are, left of the health bar by default. */
public final class NanomachinesOverlay {

    private static final ResourceLocation ICON = Constants.resource("textures/gui/nanomachines_power.png");
    private static final ResourceLocation BAR = Constants.resource("textures/gui/nanomachines_power_bar.png");
    private static final int WIDTH = 8;
    private static final int HEIGHT = 12;

    private NanomachinesOverlay() {}

    public static void register(RegisterGuiOverlaysEvent e) {
        e.registerAbove(VanillaGuiOverlay.PLAYER_HEALTH.id(), "nanomachines", (gui, graphics, partialTick, width,
                                                                               height) -> {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player == null || minecraft.options.hideGui) {
                return;
            }
            NanomachineController controller = NanomachinesAPIImpl.INSTANCE.getController(minecraft.player);
            if (controller == null) {
                return;
            }
            double[] position = ConfigModules.get(NanomachinesConfig.class).hudPosition;
            double x = position.length > 0 ? position[0] : -1;
            double y = position.length > 1 ? position[1] : -1;
            int left = (int) Math.min(width - WIDTH, x < 0 ? width / 2 - 91 - 12 : x < 1 ? width * x : x);
            int top = (int) Math.min(height - HEIGHT, y < 0 ? height - 39 : y < 1 ? height * y : y);
            double fill = controller.getLocalBufferSize() <= 0 ? 0 :
                    controller.getLocalBuffer() / controller.getLocalBufferSize();
            int filled = (int) Math.round(HEIGHT * Math.max(0, Math.min(1, fill)));
            graphics.blit(ICON, left, top, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);
            graphics.blit(BAR, left, top + HEIGHT - filled, 0, HEIGHT - filled, WIDTH, filled, WIDTH, HEIGHT);
        });
    }
}
