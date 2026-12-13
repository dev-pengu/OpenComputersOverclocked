package io.pengudev.opencomputers.integration.gregtech;

import io.pengudev.opencomputers.api.event.RobotUsedToolEvent;
import io.pengudev.opencomputers.common.manual.MachineRecipes;
import io.pengudev.opencomputers.integration.ContentIntegration;
import io.pengudev.opencomputers.server.driver.DriverRegistry;

import com.gregtechceu.gtceu.api.capability.GTCapabilityHelper;
import com.gregtechceu.gtceu.api.capability.IElectricItem;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * GregTech CEu Modern integration: adapters next to its machines read their energy, recipe progress and large
 * turbines and turn them on or off, item tables show electric items' charge and data sticks' research, and robots'
 * electric tools use less EU, at the robots' tool damage rate. The manual shows its assembler recipes.
 * Its recipe set is {@code RecipeSet.GREGTECH}. Only loaded with GregTech present.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ModGregTech implements ContentIntegration<ModGregTech> {

    private static ModGregTech INSTANCE;

    public static ModGregTech instance() {
        if (INSTANCE == null) {
            INSTANCE = new ModGregTech();
        }
        return INSTANCE;
    }

    @Override
    public void registerDrivers(DriverRegistry drivers) {
        GregTechComponentDocs.register();
        MachineRecipes.add(GregTechMachineRecipes::view);
        drivers.add(new DriverEnergyContainer());
        drivers.add(new DriverEnergyInfo());
        drivers.add(new DriverWorkable());
        drivers.add(new DriverControllable());
        drivers.add(new DriverTurbine());
        drivers.add(new ConverterElectricItem());
        drivers.add(new ConverterDataStick());
    }

    @Override
    public void registerEvents(IEventBus modBus, IEventBus forgeBus) {
        forgeBus.register(ModGregTech.class);
    }

    @SubscribeEvent
    public static void onApplyDamageRate(RobotUsedToolEvent.ApplyDamageRate e) {
        IElectricItem before = GTCapabilityHelper.getElectricItem(e.toolBeforeUse);
        IElectricItem after = GTCapabilityHelper.getElectricItem(e.toolAfterUse);
        if (before == null || after == null) {
            return;
        }
        long used = before.getCharge() - after.getCharge();
        if (used > 0) {
            after.charge(e.toRestore(used), Integer.MAX_VALUE, true, false);
        }
    }
}
