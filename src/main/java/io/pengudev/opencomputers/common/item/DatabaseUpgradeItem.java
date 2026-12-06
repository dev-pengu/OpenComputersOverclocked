package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.common.inventory.DatabaseInventory;
import io.pengudev.opencomputers.common.menu.DatabaseMenu;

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

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * The database upgrade: using it opens its entries, where items can be copied in; sneak-using it clears them.
 */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class DatabaseUpgradeItem extends CardItem {

    private static final int[] ENTRIES = { 9, 25, 81 };

    public DatabaseUpgradeItem(Properties properties, int tier) {
        super(properties.stacksTo(1), tier);
    }

    public static int tier(ItemStack stack) {
        return stack.getItem() instanceof DatabaseUpgradeItem item ? Math.max(0, Math.min(2, item.tier())) : 0;
    }

    public static int entries(ItemStack stack) {
        return ENTRIES[tier(stack)];
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) {
            if (player instanceof ServerPlayer serverPlayer) {
                NetworkHooks.openScreen(serverPlayer, new SimpleMenuProvider(
                        (id, inventory, p) -> new DatabaseMenu(id, inventory, hand), stack.getHoverName()),
                        buffer -> buffer.writeEnum(hand));
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
        if (stack.getTag() != null && stack.getTag().contains(DatabaseInventory.TAG_ITEMS)) {
            if (!level.isClientSide()) {
                stack.removeTagKey(DatabaseInventory.TAG_ITEMS);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(ItemTooltips.line(ItemTooltips.DATABASE_ENTRIES, entries(stack)));
    }
}
