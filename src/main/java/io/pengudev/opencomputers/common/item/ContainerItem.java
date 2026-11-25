package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.driver.item.Slot;

import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * A card or upgrade container: installed in an assembled device, it provides a slot of its kind and tier that can be
 * changed later.
 */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class ContainerItem extends Item {

    public static final String MAX_TIER = "tooltip." + Constants.MOD_ID + ".container.max_tier";

    private final Slot provides;
    private final int tier;

    public ContainerItem(Properties properties, Slot provides, int tier) {
        super(properties);
        this.provides = provides;
        this.tier = tier;
    }

    public Slot provides() {
        return provides;
    }

    public int tier() {
        return tier;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable(MAX_TIER, tier + 1).withStyle(ChatFormatting.GRAY));
    }
}
