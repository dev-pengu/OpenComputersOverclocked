package io.pengudev.opencomputers.client.datapad;

import io.pengudev.opencomputers.api.manual.ManualLocation;
import io.pengudev.opencomputers.common.manual.ManualAPIImpl;
import io.pengudev.opencomputers.common.registry.OCItems;

import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;

import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;

import java.util.Optional;

/**
 * Looking items up in the Data Pad: while it's in the player's inventory, items it explains say so in their tooltip,
 * and holding the lookup key over one in an inventory opens its page. Key mappings don't update while a screen is
 * open, so the key is polled.
 */
public final class DataPadLookup {

    public static final KeyMapping KEY = new KeyMapping(DataPadText.LOOKUP_KEY.key(), KeyConflictContext.GUI,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_M, DataPadText.KEY_CATEGORY.key());

    /** How long to hold the key, in ticks. */
    private static final int HOLD = 12;
    private static final int BAR = 10;

    private static ItemStack held = ItemStack.EMPTY;
    private static int ticks;

    private DataPadLookup() {}

    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(KEY);
    }

    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        ItemStack hovered = minecraft.screen instanceof AbstractContainerScreen<?> screen ?
                Optional.ofNullable(screen.getSlotUnderMouse()).map(Slot::getItem).orElse(ItemStack.EMPTY) :
                ItemStack.EMPTY;
        if (hovered.isEmpty() || !keyDown(minecraft) || !hasDataPad(minecraft.player)) {
            ticks = 0;
            return;
        }
        if (!ItemStack.isSameItemSameTags(hovered, held)) {
            held = hovered.copy();
            ticks = 0;
        }
        if (++ticks == HOLD) {
            ManualAPIImpl.INSTANCE.locate(hovered).ifPresent(DataPadScreen::open);
        }
    }

    public static void onItemTooltip(ItemTooltipEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        ItemStack stack = event.getItemStack();
        if (KEY.isUnbound() || !hasDataPad(event.getEntity()) || stack.is(OCItems.DATA_PAD.get())) {
            return;
        }
        Optional<ManualLocation> location = ManualAPIImpl.INSTANCE.locate(stack);
        if (location.isEmpty()) {
            return;
        }
        int filled = ItemStack.isSameItemSameTags(stack, held) && keyDown(minecraft) ?
                Math.min(BAR, ticks * BAR / HOLD) : 0;
        Component bar = Component.literal(" " + "|".repeat(filled)).withStyle(ChatFormatting.GREEN)
                .append(Component.literal("|".repeat(BAR - filled)).withStyle(ChatFormatting.DARK_GRAY));
        event.getToolTip().add(DataPadText.LOOKUP_HINT.text(KEY.getTranslatedKeyMessage())
                .withStyle(ChatFormatting.DARK_GREEN).append(filled > 0 ? bar : Component.empty()));
    }

    private static boolean keyDown(Minecraft minecraft) {
        if (KEY.isUnbound() || KEY.getKey().getType() != InputConstants.Type.KEYSYM) {
            return false;
        }
        return InputConstants.isKeyDown(minecraft.getWindow().getWindow(), KEY.getKey().getValue());
    }

    private static boolean hasDataPad(Player player) {
        return player != null && (player.isCreative() ||
                player.getInventory().contains(new ItemStack(OCItems.DATA_PAD.get())));
    }
}
