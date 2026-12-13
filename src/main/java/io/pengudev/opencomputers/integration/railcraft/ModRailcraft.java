package io.pengudev.opencomputers.integration.railcraft;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.tool.Wrenches;
import io.pengudev.opencomputers.integration.ContentIntegration;
import io.pengudev.opencomputers.server.driver.DriverRegistry;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.ForgeRegistries;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import mods.railcraft.api.item.Crowbar;

/**
 * Railcraft Reborn integration: adapters read steam boilers, steam turbines and world spikes,
 * and crowbars work as wrenches on our blocks.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ModRailcraft implements ContentIntegration<ModRailcraft> {

    private static ModRailcraft INSTANCE;

    public static ModRailcraft instance() {
        if (INSTANCE == null) {
            INSTANCE = new ModRailcraft();
        }
        return INSTANCE;
    }

    @Override
    public void registerDrivers(DriverRegistry drivers) {
        RailcraftComponentDocs.register();
        drivers.add(new DriverSteamBoiler());
        drivers.add(new DriverSteamTurbine());
        drivers.add(new DriverWorldSpike());
        Wrenches.addType(new CrowbarWrench());
    }

    @Override
    public void registerEvents(IEventBus modBus, IEventBus forgeBus) {
        forgeBus.addListener(ModRailcraft::onRightClickBlock);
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
