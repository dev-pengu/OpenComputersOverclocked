package io.pengudev.opencomputers.integration.tconstruct;

import io.pengudev.opencomputers.api.event.RobotToolDurabilityEvent;
import io.pengudev.opencomputers.api.event.RobotUsedToolEvent;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.IntegrationConfig;
import io.pengudev.opencomputers.server.driver.DriverRegistry;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import slimeknights.tconstruct.library.tools.helper.ToolDamageUtil;
import slimeknights.tconstruct.library.tools.item.IModifiable;

/**
 * Tinkers' Construct integration: broken tools report no durability left to robots, and item tables show tools'
 * and tool parts' materials, modifiers and stats. Robots' Tinkers tools wear at the damage rate like any tool
 * (Tinkers' tools keep their damage through Forge's damage methods), optionally slower.
 */
public final class ModTinkersConstruct {

    private ModTinkersConstruct() {}

    public static void register(DriverRegistry drivers) {
        drivers.add(new ConverterTool());
        MinecraftForge.EVENT_BUS.register(ModTinkersConstruct.class);
    }

    @SubscribeEvent
    public static void onComputeDamageRate(RobotUsedToolEvent.ComputeDamageRate e) {
        if (e.toolBeforeUse.getItem() instanceof IModifiable) {
            e.setDamageRate(e.getDamageRate() *
                    ConfigModules.get(IntegrationConfig.class).tinkersDamageRateMultiplier);
        }
    }

    @SubscribeEvent
    public static void onToolDurability(RobotToolDurabilityEvent e) {
        if (e.tool.getItem() instanceof IModifiable && ToolDamageUtil.isBroken(e.tool)) {
            e.setDurability(0);
        }
    }
}
