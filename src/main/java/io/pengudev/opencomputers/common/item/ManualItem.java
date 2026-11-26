package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.module.ManualAPI;
import io.pengudev.opencomputers.common.manual.ManualAPIImpl;
import io.pengudev.opencomputers.common.registry.OCManuals;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * The manual, a Patchouli book (see {@link OCManuals#MANUAL}). Using it opens it where it was left; sneak-using it on a
 * block opens the block's entry. Without Patchouli it says so.
 */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class ManualItem extends Item {

    public static final String NEEDS_PATCHOULI = "item." + Constants.MOD_ID + ".manual.needs_patchouli";

    public static final List<String[]> ENGLISH = List.<String[]>of(
            new String[] { NEEDS_PATCHOULI, "The manual needs Patchouli to be installed." });

    public ManualItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer) {
            if (manual().isAvailable()) {
                manual().open(serverPlayer);
            } else {
                serverPlayer.displayClientMessage(Component.translatable(NEEDS_PATCHOULI), true);
            }
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }

    /** Sneak-using it on a block opens the block's entry; blocks without one fall through to {@link #use}. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !player.isShiftKeyDown() || !manual().isAvailable() ||
                manual().locate(context.getLevel(), context.getClickedPos()).isEmpty()) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            manual().openFor(serverPlayer, context.getLevel(), context.getClickedPos());
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide());
    }

    private static ManualAPI manual() {
        return ManualAPIImpl.INSTANCE;
    }
}
