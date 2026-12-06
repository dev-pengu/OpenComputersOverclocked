package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.common.item.data.RobotData;

import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import org.jetbrains.annotations.Nullable;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

/** An assembled robot: its rarity by its tier, and its parts and energy in its tooltip. */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class RobotItem extends BlockItem {

    public RobotItem(Block block, Properties properties) {
        super(block, properties.stacksTo(1));
    }

    @Override
    public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(new net.minecraftforge.client.extensions.common.IClientItemExtensions() {

            private net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer renderer;

            @Override
            public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new io.pengudev.opencomputers.client.render.RobotRenderer.ItemRenderer();
                }
                return renderer;
            }
        });
    }

    @Override
    public Rarity getRarity(ItemStack stack) {
        return switch (new RobotData(stack).tier) {
            case 0 -> Rarity.COMMON;
            case 1 -> Rarity.UNCOMMON;
            case 2 -> Rarity.RARE;
            default -> Rarity.EPIC;
        };
    }

    public static final String STORED_ENERGY = "tooltip." + io.pengudev.opencomputers.Constants.MOD_ID +
            ".robot.stored_energy";

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        RobotData data = new RobotData(stack);
        for (ItemStack part : data.containers) {
            tooltip.add(Component.literal("- ").append(part.getHoverName()).withStyle(ChatFormatting.GRAY));
        }
        for (ItemStack part : data.components) {
            tooltip.add(Component.literal("- ").append(part.getHoverName()).withStyle(ChatFormatting.GRAY));
        }
        if (data.totalEnergy > 0) {
            tooltip.add(Component.translatable(STORED_ENERGY, data.totalEnergy).withStyle(ChatFormatting.GRAY));
        }
    }
}
