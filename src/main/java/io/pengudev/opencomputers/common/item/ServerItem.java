package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.common.inventory.ServerItemInventory;
import io.pengudev.opencomputers.common.menu.ServerMenu;

import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import javax.annotation.ParametersAreNonnullByDefault;

/** Servers: computers for racks. Using one in hand opens its components. Tier 3 is creative. */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class ServerItem extends CardItem {

    public static final String COMPONENTS = "tooltip.open_computers_rebooted.server.components";

    public ServerItem(Properties properties, int tier) {
        super(properties.stacksTo(1), tier);
    }

    public static int tier(ItemStack stack) {
        return stack.getItem() instanceof ServerItem server ? server.tier() : 0;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            return InteractionResultHolder.pass(stack);
        }
        if (player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, new SimpleMenuProvider(
                    (id, inventory, p) -> new ServerMenu(id, inventory, hand), stack.getHoverName()), buffer -> {
                        buffer.writeBoolean(false);
                        buffer.writeEnum(hand);
                    });
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        ServerItemInventory inventory = new ServerItemInventory(stack);
        Map<String, Integer> counts = new TreeMap<>();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack item = inventory.getItem(slot);
            if (!item.isEmpty()) {
                counts.merge(item.getHoverName().getString(), 1, Integer::sum);
            }
        }
        if (!counts.isEmpty()) {
            tooltip.add(Component.translatable(COMPONENTS).withStyle(ChatFormatting.GRAY));
            counts.forEach((name, count) -> tooltip.add(Component.literal("- " + count + "x " + name)
                    .withStyle(ChatFormatting.GRAY)));
        }
    }
}
