package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.Constants;

import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * The MFU: a remote adapter side. Sneak-using it on a side of a block binds it there; in an adapter nearby, the
 * adapter then acts as if it was next to that side.
 */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class MfuItem extends Item {

    public static final String LINKED = "tooltip." + Constants.MOD_ID + ".mfu.linked";
    public static final String UNLINKED = "tooltip." + Constants.MOD_ID + ".mfu.unlinked";
    public static final String BOUND = "message." + Constants.MOD_ID + ".mfu.bound";

    private static final String TAG_BOUND = "oc:bound";

    public record Binding(ResourceKey<Level> dimension, BlockPos pos, Direction side) {}

    public MfuItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static @Nullable Binding binding(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(TAG_BOUND)) {
            return null;
        }
        CompoundTag bound = tag.getCompound(TAG_BOUND);
        ResourceLocation dimension = ResourceLocation.tryParse(bound.getString("dimension"));
        if (dimension == null) {
            return null;
        }
        return new Binding(ResourceKey.create(Registries.DIMENSION, dimension),
                NbtUtils.readBlockPos(bound.getCompound("pos")), Direction.from3DDataValue(bound.getByte("side")));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() == null || !context.getPlayer().isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        if (!context.getLevel().isClientSide()) {
            CompoundTag bound = new CompoundTag();
            bound.putString("dimension", context.getLevel().dimension().location().toString());
            bound.put("pos", NbtUtils.writeBlockPos(context.getClickedPos()));
            bound.putByte("side", (byte) context.getClickedFace().get3DDataValue());
            context.getItemInHand().getOrCreateTag().put(TAG_BOUND, bound);
            context.getPlayer().displayClientMessage(Component.translatable(BOUND), true);
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide());
    }

    @Override
    public boolean doesSneakBypassUse(ItemStack stack, net.minecraft.world.level.LevelReader level, BlockPos pos,
                                      net.minecraft.world.entity.player.Player player) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable(binding(stack) != null ? LINKED : UNLINKED).withStyle(ChatFormatting.GRAY));
    }
}
