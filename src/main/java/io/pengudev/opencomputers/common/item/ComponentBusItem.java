package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ComputerConfig;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Component buses: let servers support more components, like CPUs do. Tier 3 is creative. */
public class ComponentBusItem extends CardItem {

    public ComponentBusItem(Properties properties, int tier) {
        super(properties, tier);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(ItemTooltips.line(ItemTooltips.CPU_COMPONENTS,
                ConfigModules.get(ComputerConfig.class).cpuComponentCount(tier())));
    }
}
