package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.RobotConfig;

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

/** A hover upgrade: lets robots fly higher above the ground, see {@link RobotConfig#hoverFlightHeight}. */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class HoverUpgradeItem extends Item {

    public static final String MAX_HEIGHT = "tooltip." + Constants.MOD_ID + ".hover_upgrade.max_height";

    private final int tier;

    public HoverUpgradeItem(Properties properties, int tier) {
        super(properties);
        this.tier = tier;
    }

    public int tier() {
        return tier;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable(MAX_HEIGHT, ConfigModules.get(RobotConfig.class).hoverFlightHeight(tier))
                .withStyle(ChatFormatting.GRAY));
    }
}
