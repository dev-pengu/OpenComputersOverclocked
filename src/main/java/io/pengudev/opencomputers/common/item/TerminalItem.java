package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.item.data.TerminalData;
import io.pengudev.opencomputers.server.component.TerminalServer;

import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * The remote terminal: bound to a terminal server by clicking its front in a rack, using it shows the server's
 * screen, with its keyboard, while in range.
 */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class TerminalItem extends Item {

    public static final String BOUND_PROPERTY = "bound";

    private static final String PREFIX = "gui." + Constants.MOD_ID + ".terminal.";
    public static final String INVALID_KEY = PREFIX + "invalid_key";
    public static final String OUT_OF_RANGE = PREFIX + "out_of_range";

    public static final String[][] ENGLISH = {
            { INVALID_KEY, "Invalid key, most likely another terminal has been bound to the server." },
            { OUT_OF_RANGE, "No signal." } };

    public TerminalItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown() || !TerminalData.isBound(stack)) {
            return InteractionResultHolder.pass(stack);
        }
        if (player instanceof ServerPlayer serverPlayer) {
            TerminalServer server = TerminalServer.find(TerminalData.server(stack));
            if (server == null) {
                player.displayClientMessage(Component.translatable(OUT_OF_RANGE), true);
            } else {
                server.open(serverPlayer, stack);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        String server = TerminalData.server(stack);
        if (server != null) {
            tooltip.add(Component.literal(server.substring(0, Math.min(13, server.length())) + "...")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
