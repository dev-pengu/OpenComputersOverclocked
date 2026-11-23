package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.api.driver.item.Chargeable;
import io.pengudev.opencomputers.api.machine.Machine;
import io.pengudev.opencomputers.common.item.data.TabletData;
import io.pengudev.opencomputers.server.tablet.TabletWrapper;
import io.pengudev.opencomputers.server.tablet.Tablets;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * A tablet: a computer in an item, made by the assembler. It runs while it's in a player's inventory (see
 * {@link Tablets}); using it starts it and shows its screen, sneak-using it stops it. Chargers charge it.
 */
public class TabletItem extends Item implements Chargeable, CreativeTabVariants {

    public static final int SCREEN_SLOT = -2;
    public static final String RUNNING_PROPERTY = "running";

    private static final String TAG_ID = "oc:tablet";

    public TabletItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public List<ItemStack> creativeTabStacks() {
        return List.of();
    }

    public static String id(ItemStack stack) {
        String id = existingId(stack);
        if (id == null) {
            id = UUID.randomUUID().toString();
            stack.getOrCreateTag().putString(TAG_ID, id);
        }
        return id;
    }

    public static @Nullable String existingId(ItemStack stack) {
        return stack.getTag() != null && stack.getTag().contains(TAG_ID) ? stack.getTag().getString(TAG_ID) : null;
    }

    public static boolean isRunning(ItemStack stack) {
        return stack.getTag() != null && stack.getTag().getBoolean(TabletData.TAG_RUNNING);
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!level.isClientSide() && entity instanceof ServerPlayer player) {
            Tablets.update(stack, player);
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            TabletWrapper tablet = Tablets.update(stack, serverPlayer);
            Machine machine = tablet.machine();
            if (player.isShiftKeyDown()) {
                machine.stop();
            } else {
                machine.start();
                if (machine.lastError() != null) {
                    player.displayClientMessage(Component.translatable(AnalyzerItem.LAST_ERROR,
                            Component.translatable(machine.lastError())), false);
                }
                Tablets.open(serverPlayer, tablet);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() == null) {
            return InteractionResult.PASS;
        }
        return use(context.getLevel(), context.getPlayer(), context.getHand()).getResult();
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !newStack.is(this) || existingId(oldStack) == null ||
                !existingId(oldStack).equals(existingId(newStack));
    }

    // ----------------------------------------------------------------------- //
    // Energy

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return new TabletData(stack).maxEnergy > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        TabletData data = new TabletData(stack);
        return data.maxEnergy <= 0 ? 0 : (int) Math.round(13 * Mth.clamp(data.energy / data.maxEnergy, 0, 1));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        TabletData data = new TabletData(stack);
        float ratio = data.maxEnergy <= 0 ? 0 : (float) Mth.clamp(data.energy / data.maxEnergy, 0, 1);
        return Mth.hsvToRgb(ratio / 3f, 1, 1);
    }

    @Override
    public boolean canCharge(ItemStack stack) {
        return true;
    }

    @Override
    public long charge(ItemStack stack, long amount, boolean simulate) {
        return (long) Math.ceil(charge(stack, (double) amount, simulate));
    }

    public static double charge(ItemStack stack, double amount, boolean simulate) {
        if (amount <= 0) {
            return amount;
        }
        TabletWrapper tablet = simulate ? null : Tablets.loaded(stack);
        if (tablet != null) {
            return tablet.charge(amount);
        }
        TabletData data = new TabletData(stack);
        double charge = Math.min(Math.max(0, data.maxEnergy - data.energy), amount);
        if (!simulate && charge > 0) {
            stack.getOrCreateTag().putDouble(TabletData.TAG_ENERGY, data.energy + charge);
        }
        return amount - charge;
    }

    // ----------------------------------------------------------------------- //

    @Override
    public Rarity getRarity(ItemStack stack) {
        return switch (new TabletData(stack).tier) {
            case 0 -> Rarity.COMMON;
            case 1 -> Rarity.UNCOMMON;
            case 2 -> Rarity.RARE;
            default -> Rarity.EPIC;
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        List<ItemStack> items = new TabletData(stack).items;
        if (items.size() > 1) {
            tooltip.add(Component.translatable(ServerItem.COMPONENTS).withStyle(ChatFormatting.GRAY));
            for (ItemStack item : items.subList(1, items.size())) {
                if (!item.isEmpty()) {
                    tooltip.add(Component.literal("- ").append(item.getHoverName()).withStyle(ChatFormatting.GRAY));
                }
            }
        }
    }
}
