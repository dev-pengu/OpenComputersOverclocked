package io.pengudev.opencomputers.integration.vanilla;

import io.pengudev.opencomputers.api.event.RobotUsedToolEvent;
import io.pengudev.opencomputers.integration.ContentIntegration;
import io.pengudev.opencomputers.server.driver.DriverRegistry;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

/**
 * The drivers for vanilla's blocks, used by adapters, and the converters for its things.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ModVanilla implements ContentIntegration<ModVanilla> {

    private static ModVanilla INSTANCE;

    public static ModVanilla instance() {
        if (INSTANCE == null) {
            INSTANCE = new ModVanilla();
        }
        return INSTANCE;
    }

    @Override
    public void registerDrivers(DriverRegistry registry) {
        VanillaComponentDocs.register();
        registry.add(new DriverBeacon());
        registry.add(new DriverBrewingStand());
        registry.add(new DriverComparator());
        registry.add(new DriverFurnace());
        registry.add(new DriverMobSpawner());
        registry.add(new DriverNoteBlock());
        registry.add(new DriverJukebox());
        registry.add(new DriverCommandBlock());
        registry.add(new DriverInventory());
        registry.add(new DriverFluidHandler());
        registry.add(new DriverFluidTank());
        registry.add(new DriverEnergyHandler());

        registry.add(VanillaConverters.ITEM_STACK);
        registry.add(VanillaConverters.FLUID_STACK);
        registry.add(VanillaConverters.ENERGY_ITEM);
        registry.add(VanillaConverters.FLUID_TANK_INFO);
        registry.add(VanillaConverters.NBT);
        registry.add(VanillaConverters.LEVEL);
    }

    @Override
    public void registerEvents(IEventBus modBus, IEventBus forgeBus) {
        forgeBus.register(GeolyzerHandler.class);
        forgeBus.register(ModVanilla.class);
    }

    @SubscribeEvent
    public static void onApplyDamageRate(RobotUsedToolEvent.ApplyDamageRate e) {
        ItemStack before = e.toolBeforeUse;
        ItemStack after = e.toolAfterUse;
        if (after.isDamageableItem()) {
            int damage = after.getDamageValue() - before.getDamageValue();
            if (damage > 0) {
                after.setDamageValue(after.getDamageValue() - (int) e.toRestore(damage));
            }
        }
        IEnergyStorage energyBefore = energy(before);
        IEnergyStorage energyAfter = energy(after);
        if (energyBefore != null && energyAfter != null) {
            int used = energyBefore.getEnergyStored() - energyAfter.getEnergyStored();
            if (used > 0) {
                energyAfter.receiveEnergy((int) e.toRestore(used), false);
            }
        }
    }

    static @Nullable IEnergyStorage energy(ItemStack stack) {
        return stack.getCapability(ForgeCapabilities.ENERGY).resolve()
                .filter(storage -> storage.getMaxEnergyStored() > 0).orElse(null);
    }
}
