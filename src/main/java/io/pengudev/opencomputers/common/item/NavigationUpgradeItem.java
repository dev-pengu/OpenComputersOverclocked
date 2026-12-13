package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.item.data.NavigationUpgradeData;

import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * A navigation upgrade. It works relative to a map, which it's crafted with ({@code oc:data.oc:map}), like in the
 * original.
 */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class NavigationUpgradeItem extends Item {

    public static final String MAP = "tooltip." + Constants.MOD_ID + ".navigation_upgrade.map";
    public static final String NO_MAP = "tooltip." + Constants.MOD_ID + ".navigation_upgrade.no_map";

    public NavigationUpgradeItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        ItemStack map = NavigationUpgradeData.map(stack);
        Integer id = map.isEmpty() ? null : MapItem.getMapId(map);
        tooltip.add((id == null ? Component.translatable(NO_MAP) : Component.translatable(MAP, "#" + id))
                .withStyle(ChatFormatting.GRAY));
    }
}
