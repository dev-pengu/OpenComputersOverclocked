package io.pengudev.opencomputers.integration.railcraft;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.tool.Wrenches;
import io.pengudev.opencomputers.server.driver.DriverRegistry;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.registries.ForgeRegistries;

import mods.railcraft.api.item.Crowbar;

/**
 * Railcraft Reborn integration: adapters read steam boilers, steam turbines and world spikes,
 * and crowbars work as wrenches on our blocks.
 */
public final class ModRailcraft {

    private ModRailcraft() {}

    public static void register(DriverRegistry drivers) {
        RailcraftComponentDocs.register();
        drivers.add(new DriverSteamBoiler());
        drivers.add(new DriverSteamTurbine());
        drivers.add(new DriverWorldSpike());
        Wrenches.addType(new CrowbarWrench());
        MinecraftForge.EVENT_BUS.addListener(ModRailcraft::onRightClickBlock);
    }

    private static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getItemStack().getItem() instanceof Crowbar && Constants.MOD_ID.equals(ForgeRegistries.BLOCKS
                .getKey(event.getLevel().getBlockState(event.getPos()).getBlock()).getNamespace())) {
            event.setUseItem(Event.Result.DENY);
        }
    }

    private static final class CrowbarWrench implements Wrenches.WrenchType {

        @Override
        public boolean isWrench(ItemStack stack) {
            return stack.getItem() instanceof Crowbar;
        }

        @Override
        public void used(Player player, InteractionHand hand, ItemStack stack, BlockPos pos) {
            if (stack.getItem() instanceof Crowbar crowbar && crowbar.canWhack(player, hand, stack, pos)) {
                crowbar.onWhack(player, hand, stack, pos);
            }
        }
    }
}
