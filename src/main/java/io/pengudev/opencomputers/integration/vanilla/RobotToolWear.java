package io.pengudev.opencomputers.integration.vanilla;

import io.pengudev.opencomputers.api.event.RobotUsedToolEvent;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import org.jetbrains.annotations.Nullable;

/**
 * Robots' tools wear at the robots' damage rate: gives back part of the durability they lost and, for tools running
 * on Forge Energy, part of the energy they used.
 */
public final class RobotToolWear {

    private RobotToolWear() {}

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
