package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.server.component.DebugCard;
import io.pengudev.opencomputers.server.debug.DebugCardAccess;
import io.pengudev.opencomputers.server.driver.item.DriverDebugCard;

import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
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

/** The debug card: sneak-using it binds it to the player, or unbinds it, for the whitelist. */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class DebugCardItem extends Item {

    public DebugCardItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide()) {
            CompoundTag data = DriverDebugCard.INSTANCE.getOrCreateDataTag(stack);
            DebugCardAccess.Context access = DebugCard.loadAccess(data);
            String name = player.getGameProfile().getName();
            if (access != null && access.player().equals(name)) {
                DebugCard.saveAccess(null, data);
            } else {
                DebugCardAccess.Whitelist whitelist = DebugCardAccess.whitelistIfEnabled();
                String nonce = whitelist == null ? "" : whitelist.nonce(name);
                if (nonce == null) {
                    player.sendSystemMessage(Component.literal("You are not whitelisted to use debug card")
                            .withStyle(ChatFormatting.RED));
                    return InteractionResultHolder.fail(stack);
                }
                DebugCard.saveAccess(new DebugCardAccess.Context(name, nonce), data);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        CompoundTag data = ItemTooltips.dataTag(stack);
        DebugCardAccess.Context access = data == null ? null : DebugCard.loadAccess(data);
        if (access != null) {
            tooltip.add(Component.literal(access.player()).withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
