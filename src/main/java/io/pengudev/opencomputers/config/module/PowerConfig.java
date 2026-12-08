package io.pengudev.opencomputers.config.module;

import io.pengudev.opencomputers.Constants;

import net.minecraft.world.entity.player.Player;

import dev.toma.configuration.config.Config;
import dev.toma.configuration.config.Configurable;

@Config(
        id = Constants.MOD_ID + "_power",
        group = Constants.MOD_ID,
        filename = Constants.MOD_ID + "/power")
public class PowerConfig {

    @Configurable
    @Configurable.Comment({
            "Whether to ignore any power requirements. Whenever something requires power to function, it will try to",
            "get the needed energy from the buffer of its connector node, and in case it fails it won't perform the",
            "action / trigger a shutdown / whatever. Setting this to true will simply make the check 'is there enough",
            "energy' succeed unconditionally. Buffers are still filled and emptied following the usual rules, there just",
            "is no failure case anymore. The converter will however not accept power from other mods."
    })
    public boolean ignorePower = false;

    public boolean freeEnergy(Player player) {
        return ignorePower || player.getAbilities().instabuild;
    }

    @Configurable
    @Configurable.Comment({
            "The number of ticks between applying passive energy costs, such as the one of running computers. Costs",
            "are scaled accordingly, so this only trades accuracy for performance."
    })
    @Configurable.DecimalRange(min = 1, max = 200)
    public double tickFrequency = 10;

    @Configurable
    @Configurable.Comment({
            "The amount of energy a computer can store, so it can be started without a capacitor."
    })
    @Configurable.DecimalRange(min = 0, max = Double.MAX_VALUE)
    public double computerBuffer = 500;

    @Configurable
    @Configurable.Comment({ "The amount of energy a computer consumes per tick while running." })
    @Configurable.DecimalRange(min = 0, max = Double.MAX_VALUE)
    public double computerCost = 0.5;

    @Configurable
    @Configurable.Comment({
            "The factor applied to the energy cost of computers while they are sleeping (waiting for a signal or a",
            "timeout)."
    })
    @Configurable.DecimalRange(min = 0, max = Double.MAX_VALUE)
    public double sleepCostFactor = 0.1;

    @Configurable
    @Configurable.Comment({
            "Energy it takes to read one kilobyte from a file system. Applied per byte internally; specified per",
            "kilobyte to be more intuitive."
    })
    @Configurable.DecimalRange(min = 0, max = Double.MAX_VALUE)
    public double hddReadCost = 0.1;

    @Configurable
    @Configurable.Comment({
            "Energy it takes to write one kilobyte to a file system. Applied per byte internally; specified per",
            "kilobyte to be more intuitive."
    })
    @Configurable.DecimalRange(min = 0, max = Double.MAX_VALUE)
    public double hddWriteCost = 0.25;

    @Configurable
    @Configurable.Comment({
            "Energy it costs to re-program an EEPROM. This is deliberately expensive, to discourage frequent",
            "re-writing of EEPROMs."
    })
    @Configurable.DecimalRange(min = 0, max = Double.MAX_VALUE)
    public double eepromWriteCost = 50;

    @Configurable
    @Configurable.Comment({
            "Energy it takes to change a whole tier 1 screen with the set command. Applied per character changed, so",
            "this implicitly defines the cost for higher tier screens."
    })
    @Configurable.DecimalRange(min = 0, max = Double.MAX_VALUE)
    public double gpuSetCost = 2.0;

    @Configurable
    @Configurable.Comment({
            "Energy it takes to change a whole tier 1 screen with the fill command. Applied per character changed."
    })
    @Configurable.DecimalRange(min = 0, max = Double.MAX_VALUE)
    public double gpuFillCost = 1.0;

    @Configurable
    @Configurable.Comment({
            "Energy it takes to clear a whole tier 1 screen, i.e. to fill it with spaces. Applied per character."
    })
    @Configurable.DecimalRange(min = 0, max = Double.MAX_VALUE)
    public double gpuClearCost = 0.1;

    @Configurable
    @Configurable.Comment({
            "Energy it takes to copy a whole tier 1 screen with the copy command. Applied per character copied."
    })
    @Configurable.DecimalRange(min = 0, max = Double.MAX_VALUE)
    public double gpuCopyCost = 0.25;

    @Configurable
    @Configurable.Comment({
            "Energy a tier 1 screen consumes per tick if every character is lit (not blank). Screens consume energy",
            "relative to how much of them is lit, and their maximum resolution, so higher tiers consume more. Each",
            "block of a multi-block screen consumes this. Screens without enough energy stop showing their text,",
            "but keep it, and show it again once they have energy."
    })
    @Configurable.DecimalRange(min = 0, max = Double.MAX_VALUE)
    public double screenCost = 0.05;

    @Configurable
    @Configurable.Comment({
            "Energy data card operations cost: a base cost per call, plus a cost per byte of data. Trivial operations",
            "are base64 and CRC-32; simple ones MD5 and AES; complex ones SHA-256, deflate/inflate and secure random",
            "data; asymmetric ones ECDH and ECDSA (whose per byte cost is the complex one, since they hash the data)."
    })
    @Configurable.DecimalRange(min = 0, max = Double.MAX_VALUE)
    public double dataCardTrivial = 0.2;

    @Configurable
    @Configurable.DecimalRange(min = 0, max = Double.MAX_VALUE)
    public double dataCardTrivialByte = 0.005;

    @Configurable
    @Configurable.DecimalRange(min = 0, max = Double.MAX_VALUE)
    public double dataCardSimple = 1.0;

    @Configurable
    @Configurable.DecimalRange(min = 0, max = Double.MAX_VALUE)
    public double dataCardSimpleByte = 0.01;

    @Configurable
    @Configurable.DecimalRange(min = 0, max = Double.MAX_VALUE)
    public double dataCardComplex = 6.0;

    @Configurable
    @Configurable.DecimalRange(min = 0, max = Double.MAX_VALUE)
    public double dataCardComplexByte = 0.1;

    @Configurable
    @Configurable.DecimalRange(min = 0, max = Double.MAX_VALUE)
    public double dataCardAsymmetric = 10.0;

    @Configurable
    @Configurable.Comment({
            "Energy it costs to send a wireless message with signal strength one, i.e. reaching one block, for tier 1",
            "and tier 2 wireless network cards, in that order. It scales linearly: a message reaching 400 blocks",
            "costs 400 times this."
    })
    @Configurable.FixedSize
    @Configurable.DecimalRange(min = 0, max = Double.MAX_VALUE)
    public double[] wirelessCostPerRange = { 0.05, 0.05 };

    @Configurable
    @Configurable.Comment("How much energy is consumed when the Geolyzer scans a block.")
    @Configurable.DecimalRange(min = 0, max = 10000)
    public double geolyzerScanCost = 10;

    @Configurable
    @Configurable.Comment("Energy required for one transposer operation (regardless of the number of items / fluid volume moved).")
    @Configurable.DecimalRange(min = 0, max = 10000)
    public double transposerCost = 1;

    @Configurable
    @Configurable.Comment({
            "The amount of energy a distributor, like each side of a rack, can store. This basically controls the",
            "bandwidth of power exchanged between the networks it connects."
    })
    @Configurable.DecimalRange(min = 0, max = 1000000)
    public double distributorBuffer = 500;

    @Configurable
    @Configurable.Comment("The amount of energy each side of a relay can store.")
    @Configurable.DecimalRange(min = 0, max = 1000000)
    public double accessPointBuffer = 600;

    @Configurable
    @Configurable.Comment("The amount of energy a single capacitor can store.")
    @Configurable.DecimalRange(min = 0, max = 1000000)
    public double capacitorBuffer = 1600;

    @Configurable
    @Configurable.Comment({
            "The amount of bonus energy a capacitor can store for each other capacitor it shares a face with. This",
            "bonus applies to both of the involved capacitors. It reaches a total of two blocks, where the bonus is",
            "halved for the second neighbor. So three capacitors in a row will give a total of 8.8k storage with",
            "default values: (1.6 + 0.8 + 0.4)k + (0.8 + 1.6 + 0.8)k + (0.4 + 0.8 + 1.6)k"
    })
    @Configurable.DecimalRange(min = 0, max = 1000000)
    public double capacitorAdjacencyBonus = 800;

    @Configurable
    @Configurable.Comment({
            "The energy a carpeted capacitor generates per second while two or more sheep stand on it. A single",
            "sheep generates nothing. A computer flashing its screen from white to black uses about 36 per second,",
            "so with the defaults that takes 12 carpeted capacitors with 2 sheep each."
    })
    @Configurable.DecimalRange(min = 0, max = 1000000)
    public double sheepPower = 3;

    @Configurable
    @Configurable.Comment({
            "The energy a carpeted capacitor generates per second while two or more cats stand on it. A",
            "single one generates nothing, and neither does one sheep and one cat."
    })
    @Configurable.DecimalRange(min = 0, max = 1000000)
    public double catPower = 6;

    @Configurable
    @Configurable.Comment({
            "The chance, per animal and second, that one of the animals generating energy on a carpeted capacitor",
            "takes a little damage. Each capacitor shocks at most one animal a minute."
    })
    @Configurable.DecimalRange(min = 0, max = 1)
    public double carpetDamageChance = 0.001;

    @Configurable
    @Configurable.Comment({
            "The amount of energy a power acceptor can store. This allows directly connecting an acceptor to a",
            "distributor, without having to have a capacitor on the side of the acceptor."
    })
    @Configurable.DecimalRange(min = 0, max = 1000000)
    public double powerAcceptorBuffer = 1000;

    @Configurable
    @Configurable.Comment("The energy per tick a power acceptor can take in at most, in OC energy.")
    @Configurable.DecimalRange(min = 0, max = 1000000)
    public double powerAcceptorRate = 500;

    @Configurable
    @Configurable.Comment("How much Forge Energy (RF) is one unit of OC energy, for power acceptors.")
    @Configurable.DecimalRange(min = 0.001, max = 1000000)
    public double rfPerEnergy = 10;

    @Configurable
    @Configurable.Comment("The amount of energy a microcontroller can store in its internal buffer.")
    @Configurable.DecimalRange(min = 0, max = 1000000)
    public double microcontrollerBuffer = 1000;

    @Configurable
    @Configurable.Comment("Amount of energy a microcontroller consumes per tick while running.")
    @Configurable.DecimalRange(min = 0, max = 1000)
    public double microcontrollerCost = 0.1;

    @Configurable
    @Configurable.Comment("The base energy cost for assembling a microcontroller.")
    @Configurable.DecimalRange(min = 0, max = 10000000)
    public double microcontrollerAssemblyBase = 10000;

    @Configurable
    @Configurable.Comment("The additional amount of energy required to assemble a microcontroller for each point of complexity.")
    @Configurable.DecimalRange(min = 0, max = 10000000)
    public double microcontrollerAssemblyComplexity = 10000;

    @Configurable
    @Configurable.Comment("The amount of energy a drone can store in its internal buffer.")
    @Configurable.DecimalRange(min = 0, max = 1000000)
    public double droneBuffer = 5000;

    @Configurable
    @Configurable.Comment("Amount of energy a drone consumes per tick while running.")
    @Configurable.DecimalRange(min = 0, max = 1000)
    public double droneCost = 0.4;

    @Configurable
    @Configurable.Comment("The base energy cost for assembling a drone.")
    @Configurable.DecimalRange(min = 0, max = 10000000)
    public double droneAssemblyBase = 25000;

    @Configurable
    @Configurable.Comment("The additional amount of energy required to assemble a drone for each point of complexity.")
    @Configurable.DecimalRange(min = 0, max = 10000000)
    public double droneAssemblyComplexity = 15000;

    @Configurable
    @Configurable.Comment("The amount a tablet can store in its internal buffer.")
    @Configurable.DecimalRange(min = 0, max = 1000000)
    public double tabletBuffer = 10000;

    @Configurable
    @Configurable.Comment("The base energy cost for assembling a tablet.")
    @Configurable.DecimalRange(min = 0, max = 10000000)
    public double tabletAssemblyBase = 20000;

    @Configurable
    @Configurable.Comment("The additional amount of energy required to assemble a tablet for each point of complexity.")
    @Configurable.DecimalRange(min = 0, max = 10000000)
    public double tabletAssemblyComplexity = 5000;

    @Configurable
    @Configurable.Comment({
            "The amount of energy a charger transfers into a tablet per tick, at full speed. The speed depends on",
            "the strongest redstone signal going into the charger: none means no charging, 15 full speed."
    })
    @Configurable.DecimalRange(min = 0, max = 1000000)
    public double chargerChargeRateTablet = 50;

    @Configurable
    @Configurable.Comment({
            "The amount of energy the assembler can apply per tick. This controls the speed at which devices are",
            "assembled, basically."
    })
    @Configurable.DecimalRange(min = 1, max = 1000000)
    public double assemblerTickAmount = 50;

    @Configurable
    @Configurable.Comment("The energy per tick a rack passes on to each of its mountables, like servers.")
    @Configurable.DecimalRange(min = 0, max = 1000000)
    public double serverRackRate = 50;

    @Configurable
    @Configurable.Comment("The amount of energy a battery upgrade can store, by its tier.")
    @Configurable.FixedSize
    @Configurable.DecimalRange(min = 0, max = Double.MAX_VALUE)
    public double[] batteryUpgradeBuffers = { 10000, 15000, 20000 };

    @Configurable
    @Configurable.Comment({
            "The energy a solar generator upgrade generates per tick while it sees the sun. Greatly reduced by",
            "default, to discourage fully autonomous devices."
    })
    @Configurable.DecimalRange(min = 0, max = 100000)
    public double solarGeneratorEfficiency = 0.2;

    @Configurable
    @Configurable.Comment("The energy a generator upgrade generates per tick while it burns fuel.")
    @Configurable.DecimalRange(min = 0, max = 100000)
    public double generatorEfficiency = 0.8;

    @Configurable
    @Configurable.Comment({
            "The RF the pocket generator stores. It burns furnace fuel for RF while in a player's inventory, keeps",
            "their nanomachines topped up and charges their other items. Wireless chargers from other mods can",
            "fill it too."
    })
    @Configurable.Range(min = 1, max = Integer.MAX_VALUE)
    public int pocketGeneratorCapacity = 100000;

    @Configurable
    @Configurable.Comment({
            "The RF the pocket generator makes per tick while burning fuel. Fuel burns as long as it would in a",
            "furnace, and only while the generator isn't full."
    })
    @Configurable.Range(min = 0, max = 1000000)
    public int pocketGeneratorGeneration = 40;

    @Configurable
    @Configurable.Comment({
            "The most RF per tick the pocket generator gives out, to nanomachines and items together, and that",
            "other mods may take from it."
    })
    @Configurable.Range(min = 0, max = Integer.MAX_VALUE)
    public int pocketGeneratorTransferRate = 2000;

    @Configurable
    @Configurable.Comment("The most RF per tick other mods may charge the pocket generator with, e.g. wireless chargers.")
    @Configurable.Range(min = 0, max = Integer.MAX_VALUE)
    public int pocketGeneratorReceiveRate = 2000;

    @Configurable
    @Configurable.Comment({
            "How often, in ticks, the pocket generator burns fuel and charges things, doing that many ticks' worth at",
            "once. Higher is cheaper on servers and the network."
    })
    @Configurable.Range(min = 1, max = 100)
    public int pocketGeneratorUpdateInterval = 10;

    @Configurable
    @Configurable.Comment("The amount of energy hover boots store.")
    @Configurable.DecimalRange(min = 1, max = 1000000)
    public double hoverBootsBuffer = 15000;

    @Configurable
    @Configurable.Comment({
            "The amount of energy consumed when jumping with the hover boots. Only applies when the jump boost is",
            "applied, i.e. when not sneaking."
    })
    @Configurable.DecimalRange(min = 0, max = 100000)
    public double hoverBootJump = 10;

    @Configurable
    @Configurable.Comment({
            "The amount of energy consumed when the hover boots absorb some fall velocity (i.e. when falling from",
            "something higher than three blocks)."
    })
    @Configurable.DecimalRange(min = 0, max = 100000)
    public double hoverBootAbsorb = 10;

    @Configurable
    @Configurable.Comment({
            "The amount of energy consumed every tickFrequency ticks while walking around with the hover boots, to",
            "pay for the step assist, which doesn't cost energy per use. Standing still or moving slowly is free."
    })
    @Configurable.DecimalRange(min = 0, max = 100000)
    public double hoverBootMove = 1;

    @Configurable
    @Configurable.Comment("The amount of energy pushing blocks with the piston upgrade costs.")
    @Configurable.DecimalRange(min = 0, max = 100000)
    public double pistonCost = 20;

    @Configurable
    @Configurable.Comment("The amount of energy the chunkloader upgrade draws per tick while it is active.")
    @Configurable.DecimalRange(min = 0, max = 100000)
    public double chunkloaderCost = 0.06;

    @Configurable
    @Configurable.Comment({
            "Energy consumed by an MFU per tick while connected, multiplied by the distance to the bound block."
    })
    @Configurable.DecimalRange(min = 0, max = 100000)
    public double mfuCost = 1;

    @Configurable
    @Configurable.Comment("The amount of energy a robot can store in its internal buffer.")
    @Configurable.DecimalRange(min = 0, max = 10000000)
    public double robotBuffer = 20000;

    @Configurable
    @Configurable.Comment("The amount of energy a robot consumes per tick while running.")
    @Configurable.DecimalRange(min = 0, max = 1000)
    public double robotCost = 0.25;

    @Configurable
    @Configurable.Comment("The amount of energy it takes a robot to turn.")
    @Configurable.DecimalRange(min = 0, max = 100000)
    public double robotTurnCost = 2.5;

    @Configurable
    @Configurable.Comment("The amount of energy it takes a robot to move a block.")
    @Configurable.DecimalRange(min = 0, max = 100000)
    public double robotMoveCost = 15;

    @Configurable
    @Configurable.Comment({
            "The conversion rate of exhaustion from using items to energy consumed. Exhaustion is what makes",
            "players hungry, e.g. when breaking blocks."
    })
    @Configurable.DecimalRange(min = 0, max = 100000)
    public double robotExhaustionCost = 10;

    @Configurable
    @Configurable.Comment("The base energy cost for assembling a robot.")
    @Configurable.DecimalRange(min = 0, max = 10000000)
    public double robotAssemblyBase = 50000;

    @Configurable
    @Configurable.Comment("The additional amount of energy required to assemble a robot for each point of complexity.")
    @Configurable.DecimalRange(min = 0, max = 10000000)
    public double robotAssemblyComplexity = 10000;

    @Configurable
    @Configurable.Comment({
            "The most energy a charger accepts from other mods' power (Forge Energy) per tick, converted at",
            "rfPerEnergy, like the original's chargers accepting power directly."
    })
    @Configurable.DecimalRange(min = 0, max = 1000000)
    public double chargerRate = 500;

    @Configurable
    @Configurable.Comment({
            "The most energy computer cases (tier 1, 2, 3) accept per tick from other mods' power (Forge Energy)",
            "fed into them directly, converted at rfPerEnergy. Microcontrollers use the tier 1 rate."
    })
    @Configurable.DecimalRange(min = 0, max = 1000000)
    public double caseRate0 = 5;

    @Configurable
    @Configurable.DecimalRange(min = 0, max = 1000000)
    public double caseRate1 = 10;

    @Configurable
    @Configurable.DecimalRange(min = 0, max = 1000000)
    public double caseRate2 = 20;

    @Configurable
    @Configurable.Comment("The most energy the assembler accepts per tick from other mods' power fed into it.")
    @Configurable.DecimalRange(min = 0, max = 1000000)
    public double assemblerRate = 100;

    @Configurable
    @Configurable.Comment("The most energy the disassembler accepts per tick from other mods' power fed into it.")
    @Configurable.DecimalRange(min = 0, max = 1000000)
    public double disassemblerRate = 50;

    @Configurable
    @Configurable.Comment({
            "The amount of energy the disassembler can apply per tick. This controls the speed at which items are",
            "disassembled, basically."
    })
    @Configurable.DecimalRange(min = 0.1, max = 1000000)
    public double disassemblerTickAmount = 2.5;

    @Configurable
    @Configurable.Comment({
            "The amount of energy it takes to extract one ingredient from an item that is being disassembled. For",
            "example, if an item that was crafted from three other items gets disassembled, a total of 6000 energy",
            "will be required by default. This is consumed over time, and each time this amount is reached *one*",
            "ingredient gets ejected (unless it breaks, see the disassemblerBreakChance setting)."
    })
    @Configurable.DecimalRange(min = 0, max = 1000000)
    public double disassemblerItemCost = 2000;

    @Configurable
    @Configurable.Comment("The most energy racks accept per tick from other mods' power fed into them.")
    @Configurable.DecimalRange(min = 0, max = 1000000)
    public double rackRate = 50;

    @Configurable
    @Configurable.Comment("The most energy relays accept per tick from other mods' power fed into them.")
    @Configurable.DecimalRange(min = 0, max = 1000000)
    public double relayRate = 10;

    /** The rate at which computer cases of the tier take power directly. Creative cases make their own. */
    public double caseRate(int tier) {
        return switch (tier) {
            case 0 -> caseRate0;
            case 1 -> caseRate1;
            case 2 -> caseRate2;
            default -> 0;
        };
    }

    @Configurable
    @Configurable.Comment({
            "The amount of energy a charger transfers into adjacent robots per tick, at full speed. The speed",
            "depends on the strongest redstone signal going into the charger."
    })
    @Configurable.DecimalRange(min = 0, max = 1000000)
    public double chargerChargeRate = 500;

    public double batteryUpgradeBuffer(int tier) {
        return batteryUpgradeBuffers[Math.max(0, Math.min(batteryUpgradeBuffers.length - 1, tier))];
    }

    /** The cost per block of range of the tier of wireless network card. */
    public double wirelessCostPerRange(int tier) {
        return wirelessCostPerRange[Math.max(0, Math.min(wirelessCostPerRange.length - 1, tier))];
    }
}
