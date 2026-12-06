package io.pengudev.opencomputers.client.gui;

import io.pengudev.opencomputers.common.blockentity.ScreenBlockEntity;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

public final class ClientScreens {

    private ClientScreens() {}

    public static void openScreen(BlockPos pos) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.level.getBlockEntity(pos) instanceof ScreenBlockEntity screen) {
            minecraft.setScreen(new ScreenGui(screen.origin()));
        }
    }
}
