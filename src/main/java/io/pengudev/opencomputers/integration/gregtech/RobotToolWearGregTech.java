package io.pengudev.opencomputers.integration.gregtech;

import io.pengudev.opencomputers.api.event.RobotUsedToolEvent;

import com.gregtechceu.gtceu.api.capability.GTCapabilityHelper;
import com.gregtechceu.gtceu.api.capability.IElectricItem;

import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * GregTech's electric tools wear at the robots' damage rate too: part of the EU they used is given back. (Their
 * durability, which they also lose now and then, is handled like any tool's.)
 */
public final class RobotToolWearGregTech {

    private RobotToolWearGregTech() {}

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
