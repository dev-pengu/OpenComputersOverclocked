package io.pengudev.opencomputers.common.block;

import io.pengudev.opencomputers.common.blockentity.ComponentInventoryBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkHooks;

final class BlockUtil {

    private BlockUtil() {}

    /** Saves the components to their items and drops them, before the block entity is removed. */
    static void dropComponents(Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof ComponentInventoryBlockEntity inventory) {
            inventory.saveAllComponents();
            Containers.dropContents(level, pos, inventory.items());
            inventory.items().replaceAll(stack -> net.minecraft.world.item.ItemStack.EMPTY);
        }
    }

    /** Opens the block entity's menu for the player, sending the position to the client. */
    static void openMenu(ServerPlayer player, BlockEntity blockEntity) {
        if (blockEntity instanceof MenuProvider provider) {
            NetworkHooks.openScreen(player, provider, blockEntity.getBlockPos());
        }
    }
}
