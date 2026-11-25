package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.server.component.TerminalServer;

import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.nbt.CompoundTag;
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

    public static final String TAG_KEY = "oc:key";
    public static final String TAG_SERVER = "oc:server";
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

    public static @Nullable String key(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(TAG_KEY) ? tag.getString(TAG_KEY) : null;
    }

    public static @Nullable String server(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(TAG_SERVER) ? tag.getString(TAG_SERVER) : null;
    }

    public static boolean isBound(ItemStack stack) {
        return key(stack) != null && server(stack) != null;
    }

    public static void bind(ItemStack stack, String key, String server) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString(TAG_KEY, key);
        tag.putString(TAG_SERVER, server);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown() || !isBound(stack)) {
            return InteractionResultHolder.pass(stack);
        }
        if (player instanceof ServerPlayer serverPlayer) {
            TerminalServer server = TerminalServer.find(server(stack));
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
        String server = server(stack);
        if (server != null) {
            tooltip.add(Component.literal(server.substring(0, Math.min(13, server.length())) + "...")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
