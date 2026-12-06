package io.pengudev.opencomputers.common.item;

import io.pengudev.opencomputers.common.entity.DroneEntity;
import io.pengudev.opencomputers.common.item.data.DroneData;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PowerConfig;

import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * An assembled drone: using it on a block deploys it there. Its rarity is by its tier, its tooltip lists its parts
 * and energy. It's drawn by the drone's model. The creative tab has a fully equipped creative drone.
 */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class DroneItem extends Item implements CreativeTabVariants {

    public DroneItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public void initializeClient(Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(new net.minecraftforge.client.extensions.common.IClientItemExtensions() {

            private net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer renderer;

            @Override
            public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new io.pengudev.opencomputers.client.render.DroneRenderer.ItemRenderer();
                }
                return renderer;
            }
        });
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (!level.isClientSide()) {
            Vec3 corner = Vec3.atLowerCornerWithOffset(context.getClickedPos(), 0, 0, 0);
            Vec3 position = corner.add(context.getClickLocation().subtract(corner).scale(1.1));
            DroneEntity drone = new DroneEntity(level);
            drone.initializeFromStack(context.getItemInHand(), context.getPlayer(), position);
            level.addFreshEntity(drone);
        }
        context.getItemInHand().shrink(1);
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public Rarity getRarity(ItemStack stack) {
        return switch (new DroneData(stack).tier) {
            case 0 -> Rarity.COMMON;
            case 1 -> Rarity.UNCOMMON;
            case 2 -> Rarity.RARE;
            default -> Rarity.EPIC;
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        DroneData data = new DroneData(stack);
        for (ItemStack part : data.components) {
            tooltip.add(Component.literal("- ").append(part.getHoverName()).withStyle(ChatFormatting.GRAY));
        }
        if (data.storedEnergy > 0) {
            tooltip.add(
                    Component.translatable(RobotItem.STORED_ENERGY, data.storedEnergy).withStyle(ChatFormatting.GRAY));
        }
    }

    @Override
    public List<ItemStack> creativeTabStacks() {
        DroneData data = new DroneData();
        data.name = "Crecopter";
        data.tier = 3;
        data.storedEnergy = (int) ConfigModules.get(PowerConfig.class).droneBuffer;
        for (Item item : List.of(OCItems.INVENTORY_UPGRADE.get(), OCItems.INVENTORY_UPGRADE.get(),
                OCItems.INVENTORY_CONTROLLER_UPGRADE.get(), OCItems.TANK_UPGRADE.get(),
                OCItems.TANK_CONTROLLER_UPGRADE.get(), OCItems.LEASH_UPGRADE.get(),
                OCItems.WIRELESS_NETWORK_CARD_1.get(), OCItems.CPU2.get(), OCItems.MEMORY_5.get(),
                OCItems.MEMORY_5.get())) {
            data.components.add(new ItemStack(item));
        }
        return List.of(data.createItemStack());
    }
}
