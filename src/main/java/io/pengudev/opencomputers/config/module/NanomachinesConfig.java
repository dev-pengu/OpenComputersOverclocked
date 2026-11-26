package io.pengudev.opencomputers.config.module;

import io.pengudev.opencomputers.Constants;

import dev.toma.configuration.config.Config;
import dev.toma.configuration.config.Configurable;

/**
 * Nanomachines. Most values are relative, as they scale with the number of behaviors nanomachines can control, which
 * depends on the mods installed. Nanomachines are a three layer network: one behavior node per behavior (potion
 * effects and a few others), connector nodes that mix things up, and the input nodes, which are what's switched on
 * and off. Connectors get signals from inputs, behaviors from inputs and connectors. Reconfiguring wires them up at
 * random. Some behaviors get stronger the more of their inputs are active.
 */
@Config(
        id = Constants.MOD_ID + "_nanomachines",
        group = Constants.MOD_ID,
        filename = Constants.MOD_ID + "/nanomachines")
public class NanomachinesConfig {

    @Configurable
    @Configurable.Comment({
            "The number of inputs, relative to the number of behaviors: with 10 behaviors, 0.5 makes for 5 inputs."
    })
    @Configurable.DecimalRange(min = 0, max = 10)
    public double triggerQuota = 0.4;

    @Configurable
    @Configurable.Comment("The number of connectors, relative to the number of behaviors (see triggerQuota).")
    @Configurable.DecimalRange(min = 0, max = 10)
    public double connectorQuota = 0.2;

    @Configurable
    @Configurable.Comment("The most inputs each behavior and connector node may have.")
    @Configurable.Range(min = 1, max = 64)
    public int maxInputs = 2;

    @Configurable
    @Configurable.Comment("The most outputs each input and connector node may have.")
    @Configurable.Range(min = 1, max = 64)
    public int maxOutputs = 2;

    @Configurable
    @Configurable.Comment("How many inputs may be active at once before they start to hurt the player.")
    @Configurable.Range(min = 0, max = 1024)
    public int safeInputsActive = 2;

    @Configurable
    @Configurable.Comment({
            "The most inputs that may be active at once, so nobody can switch on all of someone else's and kill them",
            "in seconds."
    })
    @Configurable.Range(min = 0, max = 1024)
    public int maxInputsActive = 4;

    @Configurable
    @Configurable.Comment({
            "The seconds it takes nanomachines to process a command and respond. They ignore other commands in the",
            "meantime."
    })
    @Configurable.DecimalRange(min = 0, max = 60)
    public double commandDelay = 1;

    @Configurable
    @Configurable.Comment({
            "The distance in blocks from which nanomachines take commands, and the strength of their responses, which",
            "blocks in between weaken. The original's \"commandRange: 2\" amounted to 4, which this matches."
    })
    @Configurable.DecimalRange(min = 0, max = 64)
    public double commandDistance = 4;

    @Configurable
    @Configurable.Comment("The range of the item magnet behavior, per active input.")
    @Configurable.DecimalRange(min = 0, max = 64)
    public double magnetRange = 8;

    @Configurable
    @Configurable.Comment("The radius in blocks of the disintegration behavior, per active input.")
    @Configurable.Range(min = 0, max = 16)
    public int disintegrationRange = 1;

    @Configurable
    @Configurable.Comment({
            "The effects nanomachines can give, by their ids, e.g. \"minecraft:speed\". Effects from other mods can",
            "be added too. Changes apply to nanomachines configured afterwards."
    })
    public String[] potionWhitelist = {
            "minecraft:speed", "minecraft:haste", "minecraft:strength", "minecraft:jump_boost",
            "minecraft:resistance", "minecraft:fire_resistance", "minecraft:water_breathing",
            "minecraft:night_vision", "minecraft:absorption",
            "minecraft:blindness", "minecraft:nausea", "minecraft:mining_fatigue", "minecraft:instant_damage",
            "minecraft:hunger", "minecraft:slowness", "minecraft:poison", "minecraft:weakness", "minecraft:wither" };

    @Configurable
    @Configurable.Comment("The damage the hungry behavior deals when the nanomachines run out of energy.")
    @Configurable.DecimalRange(min = 0, max = 1000)
    public double hungryDamage = 5;

    @Configurable
    @Configurable.Comment("The energy the hungry behavior restores when it deals its damage.")
    @Configurable.DecimalRange(min = 0, max = 1000000)
    public double hungryEnergyRestored = 50;

    @Configurable
    @Configurable.Comment("The energy nanomachines store. Nobody knows where they keep it.")
    @Configurable.DecimalRange(min = 0, max = 100000000)
    public double buffer = 100000;

    @Configurable
    @Configurable.Comment("The energy used per tick per active input, plus half of that while none are active.")
    @Configurable.DecimalRange(min = 0, max = 1000)
    public double inputCost = 0.5;

    @Configurable
    @Configurable.Comment("The energy it takes to reconfigure nanomachines.")
    @Configurable.DecimalRange(min = 0, max = 100000000)
    public double reconfigureCost = 5000;

    @Configurable
    @Configurable.Comment({
            "Where the nanomachines' energy indicator is on screen. Negative values put it left of the health bar,",
            "values from 0 to 1 are relative to the screen size, larger ones are pixels. Client side."
    })
    public double[] hudPosition = { -1, -1 };

    @Configurable
    @Configurable.Comment({
            "Whether nanomachines show particles around players: ones showing how charged they are, and those of",
            "the particle behaviors. Client side."
    })
    public boolean particles = true;
}
