package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.block.AdapterBlock;
import io.pengudev.opencomputers.common.block.NetSplitterBlock;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.common.tool.Wrenches;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.ParametersAreNonnullByDefault;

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
        if (player == null || !level.isLoaded(pos) || !level.mayInteract(player, pos) ||
                !player.mayUseItemAt(pos, context.getClickedFace(), stack)) {
            return InteractionResult.PASS;
        }
        if (player.isShiftKeyDown()) {
            return canRemove(level.getBlockState(pos)) ? remove(level, pos, player, stack) : InteractionResult.PASS;
        }
        return Wrenches.rotate(level, pos, context.getClickedFace()) ?
                InteractionResult.sidedSuccess(level.isClientSide()) : InteractionResult.PASS;
    }

    private static boolean canRemove(BlockState state) {
        Block block = state.getBlock();
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(block);
        return id != null && Constants.MOD_ID.equals(id.getNamespace()) && !(block instanceof AdapterBlock) &&
                !(block instanceof NetSplitterBlock) && !state.is(OCBlocks.ROBOT_AFTERIMAGE.get()) &&
                state.getDestroySpeed(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO) >= 0;
    }

    private static InteractionResult remove(Level level, BlockPos pos, Player player, ItemStack stack) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;
        }
        BlockState state = level.getBlockState(pos);
        if (ForgeHooks.onBlockBreakEvent(level, serverPlayer.gameMode.getGameModeForPlayer(), serverPlayer, pos) <
                0) {
            return InteractionResult.FAIL;
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        Block block = state.getBlock();
        block.playerWillDestroy(level, pos, state, player);
        if (state.onDestroyedByPlayer(level, pos, player, true, level.getFluidState(pos))) {
            block.destroy(level, pos, state);
            if (!player.isCreative()) {
                block.playerDestroy(level, player, pos, state, blockEntity, stack.copy());
            }
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean doesSneakBypassUse(ItemStack stack, LevelReader level, BlockPos pos, Player player) {
        return true;
    }
}
