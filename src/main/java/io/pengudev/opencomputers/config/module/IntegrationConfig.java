package io.pengudev.opencomputers.config.module;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.integration.ModIntegration;

import dev.toma.configuration.config.Config;
import dev.toma.configuration.config.Configurable;

@Config(
        id = Constants.MOD_ID + "_integration",
        group = Constants.MOD_ID,
        filename = Constants.MOD_ID + "/integration")
public class IntegrationConfig {

    @Configurable
    @Configurable.Comment({
            "The name of the fake player used by OpenComputers, e.g. for the debug card's commands, and for",
            "permission checks of other mods."
    })
    public String fakePlayerName = "[OpenComputers]";

    @Configurable
    @Configurable.Comment("The UUID of the fake player used by OpenComputers.")
    public String fakePlayerUuid = "7e506b5d-2ccb-4ac4-a249-5624925b0c67";

    @Configurable
    @Configurable.Comment({
            "Whether to enable the inventory driver. This driver allows interacting with inventories adjacent to",
            "adapters in a way similar to what the inventory controller upgrade allows when built into a robot or",
            "placed inside an adapter. It is therefore considered to be somewhat cheaty by some, and disabled by",
            "default. If you don't care about that, feel free to enable this driver."
    })
    public boolean enableInventoryDriver = false;

    @Configurable
    @Configurable.Comment({
            "Whether to enable the tank driver. This driver is like the inventory driver, just for fluid tanks, and",
            "is disabled by default with the same reasoning as the inventory driver - using a tank controller",
            "upgrade in an adapter has pretty much the same effect."
    })
    public boolean enableTankDriver = false;

    @Configurable
    @Configurable.Comment({
            "Whether to enable the command block driver. Enabling this allows computers to set and execute commands",
            "via command blocks next to adapter blocks. The commands are run using OC's general fake player."
    })
    public boolean enableCommandBlockDriver = false;

    @Configurable
    @Configurable.Comment({
            "Allow getting table representations of item stacks, e.g. with the getStackInSlot method of the",
            "inventory driver and the inventory controller upgrade. Also applies to fluids in tanks."
    })
    public boolean allowItemStackInspection = true;

    @Configurable
    @Configurable.Comment({
            "Whether to include the NBT tags of item stacks in their table representations, in compressed format",
            "(GZIP'ed). Given a sophisticated enough Lua script it is possible to decode this data, and get access to",
            "things that should be considered implementation detail / private (mods may keep \"secret\" data in",
            "such NBT tags). The recommended method is to use the database component instead."
    })
    public boolean allowItemStackNBTTags = false;

    @Configurable
    @Configurable.Comment("Pass along the numeric IDs and tags of items and fluids in their table representations.")
    public boolean insertIdsInConverters = false;

    public com.mojang.authlib.GameProfile fakePlayerProfile() {
        java.util.UUID uuid;
        try {
            uuid = java.util.UUID.fromString(fakePlayerUuid);
        } catch (IllegalArgumentException e) {
            uuid = java.util.UUID.fromString("7e506b5d-2ccb-4ac4-a249-5624925b0c67");
        }
        return new com.mojang.authlib.GameProfile(uuid, fakePlayerName);
    }

    // ----------------------------------------------------------------------- //
    // Integrations that can be turned off even when the other mod is installed. The others (recipe viewers, probes,
    // the manual through Patchouli, Powah's charging) are always on when their mod is.

    @Configurable
    @Configurable.Comment("Integrate with CC: Tweaked: peripherals through adapters, CC disks, relays as modems.")
    public boolean enableComputerCraft = true;

    @Configurable
    @Configurable.Comment({
            "Blocks (by id) whose ComputerCraft peripherals adapters should NOT make available. Add blocks here",
            "that cause crashes or deadlocks when used from OpenComputers (and report them, please!)."
    })
    public String[] peripheralBlacklist = { "minecraft:command_block" };

    @Configurable
    @Configurable.Comment({
            "Whether adapters make ComputerCraft's generic peripherals available: the ones CC offers for any block",
            "with an inventory, tank or energy storage. Off by default, as they'd work around the inventory and",
            "tank drivers being disabled above."
    })
    public boolean allowGenericPeripherals = false;

    @Configurable
    @Configurable.Comment({
            "Integrate with More Red: its bundled and colored cables connect to computers, racks, microcontrollers",
            "and redstone I/O blocks, for bundled redstone through tier two redstone cards and redstone I/O blocks."
    })
    public boolean enableMoreRed = true;

    @Configurable
    @Configurable.Comment({
            "Integrate with Wireless Redstone (by Razzokk): tier two redstone cards transmit and receive on its",
            "frequencies."
    })
    public boolean enableWirelessRedstone = true;

    @Configurable
    @Configurable.Comment("Integrate with Create: tier two redstone cards are redstone links.")
    public boolean enableCreate = true;

    @Configurable
    @Configurable.Comment({
            "Integrate with Applied Energistics 2: adapters next to controllers, interfaces, pattern providers and",
            "import/export buses access their network and config."
    })
    public boolean enableAppliedEnergistics = true;

    @Configurable
    @Configurable.Comment({
            "With the AE2 integration on, use AE2's facades in place of OpenComputers' on cables: OpenComputers'",
            "facade recipe and creative tab are off, and facades come off cables as AE2 facades. Turn this off to",
            "have both; AE2 facades go on cables either way, and come off as what they were put on as."
    })
    public boolean useAE2Facades = true;

    @Configurable
    @Configurable.Comment("Integrate with ExtendedAE (with the AE2 integration on): its tag and mod buses' filters.")
    public boolean enableExtendedAE = true;

    @Configurable
    @Configurable.Comment({
            "Integrate with GregTech CEu Modern: adapters next to its machines read their energy, progress and",
            "turbines and turn them on or off, item tables show electric items' charge and data sticks' research,",
            "and the GREGTECH recipe set (see the gameplay config) can be used."
    })
    public boolean enableGregTech = true;

    @Configurable
    @Configurable.Comment({
            "Integrate with Forestry: adapters next to bee housings and analyzers read their bees and breeding",
            "data, and item tables show bees', trees' and butterflies' genomes and circuit boards' circuits."
    })
    public boolean enableForestry = true;

    @Configurable
    @Configurable.Comment("Integrate with EnderStorage: adapters next to ender chests and tanks read and set their frequency.")
    public boolean enableEnderStorage = true;

    @Configurable
    @Configurable.Comment({
            "Integrate with Ad Astra: world sensor cards read its planets' gravity and oxygen, and can be crafted",
            "with a TI-69."
    })
    public boolean enableAdAstra = true;

    @Configurable
    @Configurable.Comment({
            "Integrate with Mekanism: adapters next to its machines, multiblock ports and transmitters get the",
            "computer methods Mekanism gives ComputerCraft, and item tables show chemical stacks."
    })
    public boolean enableMekanism = true;

    @Configurable
    @Configurable.Comment("Integrate with AgriCraft: item tables of seeds and the geolyzer's analysis of crops show their stats.")
    public boolean enableAgriCraft = true;

    @Configurable
    @Configurable.Comment("Integrate with CoFH Core (the Thermal series): adapters read and set redstone control and read security.")
    public boolean enableCoFH = true;

    @Configurable
    @Configurable.Comment({
            "Integrate with Tinkers' Construct: broken tools report no durability left to robots, and item tables",
            "show tools' materials, modifiers and stats."
    })
    public boolean enableTinkersConstruct = true;

    @Configurable
    @Configurable.Comment({
            "How much slower Tinkers' Construct tools wear in robots than other tools, in [0, 1]: multiplies the",
            "robots' item damage rate for them. 1 like other tools, 0 never."
    })
    @Configurable.DecimalRange(min = 0, max = 1)
    public double tinkersDamageRateMultiplier = 1;

    @Configurable
    @Configurable.Comment({
            "Integrate with Blood Magic: adapters read blood altars and master ritual stones, and item tables show",
            "blood orbs and their owner's soul network."
    })
    public boolean enableBloodMagic = true;

    @Configurable
    @Configurable.Comment({
            "Integrate with Project Red: its bundled cables connect to computers, racks, microcontrollers and",
            "redstone I/O blocks, for bundled redstone through tier two redstone cards and redstone I/O blocks, and",
            "its screwdriver works as a wrench on this mod's blocks."
    })
    public boolean enableProjectRed = true;

    @Configurable
    @Configurable.Comment({
            "Integrate with Railcraft Reborn: adapters read steam boilers, steam turbines and world spikes, and its",
            "crowbars work as wrenches on this mod's blocks."
    })
    public boolean enableRailcraft = true;

    @Configurable
    @Configurable.Comment({
            "Integrate with TIS-3D: its serial port modules talk to adapters, which computers read and write as a",
            "serial_port component. Needs a restart."
    })
    public boolean enableTIS3D = true;

    /** Whether the integration with the mod (by id) is turned on. Integrations without an option always are. */
    public boolean isEnabled(ModIntegration integration) {
        return switch (integration) {
            case COMPUTERCRAFT -> enableComputerCraft;
            case MORERED -> enableMoreRed;
            case WIRELESSREDSTONE -> enableWirelessRedstone;
            case CREATE -> enableCreate;
            case AE2 -> enableAppliedEnergistics;
            case EXTENDEDAE -> enableExtendedAE && enableAppliedEnergistics;
            case GTCEU -> enableGregTech;
            case FORESTRY -> enableForestry;
            case ENDERSTORAGE -> enableEnderStorage;
            case ADASTRA -> enableAdAstra;
            case MEKANISM -> enableMekanism;
            case AGRICRAFT -> enableAgriCraft;
            case COFH -> enableCoFH;
            case TCONSTRUCT -> enableTinkersConstruct;
            case BLOODMAGIC -> enableBloodMagic;
            case PROJECTRED -> enableProjectRed;
            case RAILCRAFT -> enableRailcraft;
            case TIS3D -> enableTIS3D;
            default -> true;
        };
    }
}
