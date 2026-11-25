package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.driver.item.Chargeable;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PowerConfig;

import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * A battery upgrade. Its charge is its component's saved buffer ({@code oc:data.node.buffer}), shown as its bar.
 * Chargers charge it.
 */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class BatteryUpgradeItem extends Item implements Chargeable {

    public static final String STORED = "tooltip." + Constants.MOD_ID + ".battery_upgrade.stored";

    private final int tier;

    public BatteryUpgradeItem(Properties properties, int tier) {
        super(properties.stacksTo(1));
        this.tier = tier;
    }

    public int tier() {
        return tier;
    }

    private double capacity() {
        return ConfigModules.get(PowerConfig.class).batteryUpgradeBuffer(tier);
    }

    private static CompoundTag nodeTag(ItemStack stack, boolean create) {
        CompoundTag tag = create ? stack.getOrCreateTag() : stack.getTag();
        if (tag == null) {
            return new CompoundTag();
        }
        CompoundTag data = tag.getCompound(ItemTooltips.TAG_DATA);
        CompoundTag node = data.getCompound("node");
        if (create) {
            data.put("node", node);
            tag.put(ItemTooltips.TAG_DATA, data);
        }
        return node;
    }

    public static double stored(ItemStack stack) {
        return nodeTag(stack, false).getDouble("buffer");
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return (int) Math.round(13 * Mth.clamp(stored(stack) / capacity(), 0, 1));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return Mth.hsvToRgb((float) Mth.clamp(stored(stack) / capacity(), 0, 1) / 3f, 1, 1);
    }

    @Override
    public boolean canCharge(ItemStack stack) {
        return true;
    }

    @Override
    public long charge(ItemStack stack, long amount, boolean simulate) {
        if (amount <= 0) {
            return amount;
        }
        double buffer = stored(stack);
        double charge = Math.min(amount, Math.max(0, capacity() - buffer));
        if (!simulate && charge > 0) {
            nodeTag(stack, true).putDouble("buffer", buffer + charge);
        }
        return amount - (long) charge;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable(STORED, (long) stored(stack) + " / " + (long) capacity())
                .withStyle(ChatFormatting.GRAY));
    }
}
