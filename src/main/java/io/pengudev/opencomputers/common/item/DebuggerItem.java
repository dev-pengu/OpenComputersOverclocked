package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.api.network.Environment;
import io.pengudev.opencomputers.api.network.SidedEnvironment;
import io.pengudev.opencomputers.server.network.NetworkDebugger;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.util.FakePlayer;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * The network debugger: used on a block, it joins its network and logs what happens in it (see
 * {@link NetworkDebugger}); used on anything else, it leaves.
 */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class DebuggerItem extends Item {

    public DebuggerItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        if (context.getPlayer() == null || context.getPlayer() instanceof FakePlayer) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide() && context.getPlayer() instanceof ServerPlayer) {
            BlockEntity blockEntity = level.getBlockEntity(context.getClickedPos());
            if (blockEntity instanceof SidedEnvironment sided) {
                NetworkDebugger.INSTANCE.reconnect(sided.sidedNode(context.getClickedFace()));
            } else if (blockEntity instanceof Environment environment) {
                NetworkDebugger.INSTANCE.reconnect(environment.node());
            } else {
                NetworkDebugger.INSTANCE.disconnect();
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
