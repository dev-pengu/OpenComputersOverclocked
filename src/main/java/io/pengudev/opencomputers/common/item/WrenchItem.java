package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.common.tool.Wrenches;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * The scrench: rotates blocks around the axis of the clicked face. Sneaking uses the block instead, as other mods
 * expect of wrenches. Other mods recognize it by its tags, see {@link Wrenches}.
 */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class WrenchItem extends Item {

    public WrenchItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (player == null || player.isShiftKeyDown() || !level.isLoaded(pos) || !level.mayInteract(player, pos) ||
                !player.mayUseItemAt(pos, context.getClickedFace(), stack)) {
            return InteractionResult.PASS;
        }
        return Wrenches.rotate(level, pos, context.getClickedFace()) ?
                InteractionResult.sidedSuccess(level.isClientSide()) : InteractionResult.PASS;
    }

    @Override
    public boolean doesSneakBypassUse(ItemStack stack, LevelReader level, BlockPos pos, Player player) {
        return true;
    }
}
