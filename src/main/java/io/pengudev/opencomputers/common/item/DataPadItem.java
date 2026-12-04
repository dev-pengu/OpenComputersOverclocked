package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.client.datapad.DataPadScreen;
import io.pengudev.opencomputers.common.manual.ManualAPIImpl;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * The Data Pad, a handheld device showing the manual (see {@code DataPadScreen}). Using it opens it where it was
 * left; sneak-using it on a block opens the block's page. Everything happens on the client.
 */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class DataPadItem extends Item {

    public DataPadItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> DataPadScreen.open(null));
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }

    /** Sneak-using it on a block opens the block's page; blocks without one fall through to {@link #use}. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        var location = ManualAPIImpl.INSTANCE.locate(context.getLevel(), context.getClickedPos());
        if (location.isEmpty()) {
            return InteractionResult.PASS;
        }
        if (context.getLevel().isClientSide()) {
            var state = context.getLevel().getBlockState(context.getClickedPos());
            var stack = state.getBlock().getCloneItemStack(context.getLevel(), context.getClickedPos(), state);
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> DataPadScreen.open(location.get(), stack));
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide());
    }
}
