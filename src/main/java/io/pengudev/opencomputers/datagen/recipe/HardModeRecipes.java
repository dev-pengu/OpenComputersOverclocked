package io.pengudev.opencomputers.datagen.recipe;

import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.common.registry.OCRecipes;

import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.common.Tags;

import java.util.function.Consumer;

import static io.pengudev.opencomputers.datagen.recipe.OpenComputersRecipeProvider.as;
import static io.pengudev.opencomputers.datagen.recipe.OpenComputersRecipeProvider.has;
import static io.pengudev.opencomputers.datagen.recipe.OpenComputersRecipeProvider.shaped;
import static io.pengudev.opencomputers.datagen.recipe.OpenComputersRecipeProvider.shapeless;
import static io.pengudev.opencomputers.datagen.recipe.RecipeIngredients.*;

final class HardModeRecipes {

    private HardModeRecipes() {}

    static void register(Consumer<FinishedRecipe> consumer) {
        materials(consumer);
        components(consumer);
        cards(consumer);
        upgrades(consumer);
        blocks(consumer);
    }

    private static void materials(Consumer<FinishedRecipe> consumer) {
        shapeless(OCItems.RAW_CIRCUIT_BOARD, 1, OCItems.CUTTING_WIRE)
                .requires(OCItems.CUTTING_WIRE)
                .requires(Items.CLAY)
                .requires(Tags.Items.DYES_GREEN)
                .save(consumer);
        SimpleCookingRecipeBuilder.smelting(Ingredient.of(OCItems.RAW_CIRCUIT_BOARD), RecipeCategory.MISC,
                OCItems.CIRCUIT_BOARD, 0.1f, 200)
                .unlockedBy("has_raw_circuit_board", has(OCItems.RAW_CIRCUIT_BOARD))
                .save(consumer);
        shapeless(OCItems.PRINTED_CIRCUIT_BOARD, 1, OCItems.CIRCUIT_BOARD)
                .requires(OCItems.CIRCUIT_BOARD)
                .requires(GOLD_NUGGET)
                .requires(OCItems.ACID)
                .save(consumer);
        shaped(OCItems.CARD_BASE, 1, OCItems.PRINTED_CIRCUIT_BOARD)
                .define('I', IRON_NUGGET)
                .define('M', OCItems.MICROCHIP_0)
                .define('T', OCItems.TRANSISTOR)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .define('G', GOLD_NUGGET)
                .pattern("IMT")
                .pattern("IPP")
                .pattern("IGG")
                .save(consumer);
        shaped(OCItems.TRANSISTOR, 1, Items.REDSTONE)
                .define('I', IRON_NUGGET)
                .define('G', GOLD_NUGGET)
                .define('P', Items.PAPER)
                .define('R', REDSTONE)
                .pattern("III")
                .pattern("GPG")
                .pattern(" R ")
                .save(consumer);
        shaped(OCItems.MICROCHIP_0, 1, OCItems.TRANSISTOR)
                .define('I', IRON_NUGGET)
                .define('T', OCItems.TRANSISTOR)
                .define('G', GOLD_NUGGET)
                .pattern("I I")
                .pattern("TGT")
                .pattern("I I")
                .save(consumer);
        shaped(OCItems.MICROCHIP_1, 1, OCItems.MICROCHIP_0)
                .define('G', GOLD_NUGGET)
                .define('L', LAPIS)
                .define('M', OCItems.MICROCHIP_0)
                .define('Q', QUARTZ)
                .pattern("GLG")
                .pattern("MQM")
                .pattern("GLG")
                .save(consumer);
        shaped(OCItems.MICROCHIP_2, 1, OCItems.MICROCHIP_1)
                .define('G', GLOWSTONE_DUST)
                .define('C', Items.COMPARATOR)
                .define('M', OCItems.MICROCHIP_1)
                .define('D', DIAMOND)
                .pattern("GCG")
                .pattern("MDM")
                .pattern("GCG")
                .save(consumer);
        shaped(OCItems.ALU, 1, OCItems.TRANSISTOR)
                .define('D', Items.REPEATER)
                .define('R', Items.REDSTONE_TORCH)
                .define('T', OCItems.TRANSISTOR)
                .define('I', IRON_NUGGET)
                .define('X', REDSTONE)
                .pattern("DRD")
                .pattern("TTT")
                .pattern("IXI")
                .save(consumer);
        shaped(OCItems.CONTROL_UNIT, 1, OCItems.TRANSISTOR)
                .define('G', GOLD_NUGGET)
                .define('R', Items.REDSTONE_TORCH)
                .define('T', OCItems.TRANSISTOR)
                .define('C', Items.CLOCK)
                .define('X', REDSTONE)
                .pattern("GRG")
                .pattern("TCT")
                .pattern("GXG")
                .save(consumer);
        shaped(OCItems.INTERWEB, 1, ENDER_PEARL)
                .define('S', STRING)
                .define('E', ENDER_PEARL)
                .pattern("SES")
                .pattern("ESE")
                .pattern("SES")
                .save(consumer);
    }

    private static void components(Consumer<FinishedRecipe> consumer) {
        shaped(OCItems.CPU1, 1, OCItems.CPU0)
                .define('G', GOLD_NUGGET)
                .define('R', OCItems.MEMORY_2)
                .define('M', OCItems.MICROCHIP_1)
                .define('C', OCItems.CPU0)
                .pattern("GRG")
                .pattern("MCM")
                .pattern("GRG")
                .save(consumer);
        shaped(OCItems.CPU2, 1, OCItems.CPU1)
                .define('D', DIAMOND)
                .define('R', OCItems.MEMORY_4)
                .define('M', OCItems.MICROCHIP_2)
                .define('C', OCItems.CPU1)
                .pattern("DRD")
                .pattern("MCM")
                .pattern("DRD")
                .save(consumer);
        shaped(OCItems.APU1, 1, OCItems.CPU2)
                .define('D', DIAMOND)
                .define('M', OCItems.MICROCHIP_1)
                .define('C', OCItems.CPU2)
                .define('B', OCItems.COMPONENT_BUS_1)
                .define('G', OCItems.GRAPHICS_CARD_1)
                .pattern("DMD")
                .pattern("CBG")
                .pattern("DMD")
                .save(consumer);
        componentBus(consumer, OCItems.COMPONENT_BUS_1, Ingredient.of(GOLD_NUGGET), OCItems.MEMORY_2,
                OCItems.MICROCHIP_1, OCItems.COMPONENT_BUS_0);
        componentBus(consumer, OCItems.COMPONENT_BUS_2, Ingredient.of(DIAMOND), OCItems.MEMORY_4,
                OCItems.MICROCHIP_2, OCItems.COMPONENT_BUS_1);

        shaped(OCItems.MEMORY_0, 1, OCItems.MICROCHIP_0)
                .define('M', OCItems.MICROCHIP_0)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("MMM")
                .pattern("PPP")
                .save(consumer);
        memory(consumer, OCItems.MEMORY_1, OCItems.MICROCHIP_0, OCItems.MEMORY_0);
        memory(consumer, OCItems.MEMORY_2, OCItems.MICROCHIP_1, OCItems.MEMORY_1);
        memory(consumer, OCItems.MEMORY_3, OCItems.MICROCHIP_1, OCItems.MEMORY_2);
        memory(consumer, OCItems.MEMORY_4, OCItems.MICROCHIP_2, OCItems.MEMORY_3);
        memory(consumer, OCItems.MEMORY_5, OCItems.MICROCHIP_2, OCItems.MEMORY_4);

        shaped(OCItems.FLOPPY_DISK, 1, OCItems.DISK)
                .define('I', IRON_NUGGET)
                .define('L', Items.LEVER)
                .define('C', OCItems.CIRCUIT_BOARD)
                .define('D', OCItems.DISK)
                .define('P', Items.PAPER)
                .pattern("ILI")
                .pattern("CDC")
                .pattern("IPI")
                .save(consumer);
        shaped(OCItems.HARD_DISK_DRIVE_1, 1, OCItems.HARD_DISK_DRIVE_0)
                .define('G', GOLD)
                .define('H', OCItems.HARD_DISK_DRIVE_0)
                .define('M', OCItems.MICROCHIP_1)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("GHG")
                .pattern("MPM")
                .pattern("GHG")
                .save(consumer);
        shaped(OCItems.HARD_DISK_DRIVE_2, 1, OCItems.HARD_DISK_DRIVE_1)
                .define('M', OCItems.MICROCHIP_2)
                .define('H', OCItems.HARD_DISK_DRIVE_1)
                .define('R', OCItems.MEMORY_0)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("MHM")
                .pattern("RPR")
                .pattern("MHM")
                .save(consumer);

        server(consumer, OCItems.SERVER_0, OCItems.MICROCHIP_0, OCItems.MEMORY_3, OCItems.MICROCHIP_1, OCBlocks.CASE_0);
        server(consumer, OCItems.SERVER_1, OCItems.MICROCHIP_1, OCItems.MEMORY_4, OCItems.MICROCHIP_2, OCBlocks.CASE_1);
        server(consumer, OCItems.SERVER_2, OCItems.MICROCHIP_2, OCItems.MEMORY_5, OCItems.MICROCHIP_2, OCBlocks.CASE_2);
        shaped(OCItems.ANALYZER, 1, OCItems.TRANSISTOR)
                .define('R', Items.REDSTONE_TORCH)
                .define('T', OCItems.TRANSISTOR)
                .define('M', OCItems.MICROCHIP_0)
                .define('G', GOLD_NUGGET)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern(" R ")
                .pattern("TMG")
                .pattern("TPG")
                .save(consumer);
    }

    /** Memory: three chips over two of the tier below. */
    private static void memory(Consumer<FinishedRecipe> consumer, ItemLike result, ItemLike chip, ItemLike below) {
        shaped(result, 1, below)
                .define('M', chip)
                .define('R', below)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("MMM")
                .pattern("RPR")
                .save(consumer);
    }

    private static void componentBus(Consumer<FinishedRecipe> consumer, ItemLike result, Ingredient edge,
                                     ItemLike memory, ItemLike chip, ItemLike below) {
        shaped(result, 1, below)
                .define('E', edge)
                .define('R', memory)
                .define('M', chip)
                .define('B', below)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("ERE")
                .pattern("MB ")
                .pattern("EPE")
                .save(consumer);
    }

    /** A server: a computer case of the same tier, with memory and chips, on three circuit boards. */
    private static void server(Consumer<FinishedRecipe> consumer, ItemLike result, ItemLike topChip, ItemLike memory,
                               ItemLike sideChip, ItemLike computerCase) {
        shaped(result, 1, computerCase)
                .define('T', topChip)
                .define('R', memory)
                .define('S', sideChip)
                .define('C', computerCase)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("TRT")
                .pattern("SCS")
                .pattern("PPP")
                .save(consumer);
    }

    private static void cards(Consumer<FinishedRecipe> consumer) {
        shaped(OCItems.DATA_CARD_1, 1, OCItems.DATA_CARD_0)
                .define('G', GOLD_NUGGET)
                .define('C', OCItems.CPU0)
                .define('M', OCItems.MICROCHIP_2)
                .define('D', OCItems.DATA_CARD_0)
                .pattern("GCM")
                .pattern(" D ")
                .save(consumer);
        shaped(OCItems.DATA_CARD_2, 1, OCItems.DATA_CARD_1)
                .define('X', DIAMOND)
                .define('C', OCItems.CPU1)
                .define('R', OCItems.MEMORY_4)
                .define('D', OCItems.DATA_CARD_1)
                .pattern("XCR")
                .pattern(" D ")
                .save(consumer);
        shaped(OCItems.GRAPHICS_CARD_1, 1, OCItems.GRAPHICS_CARD_0)
                .define('M', OCItems.MICROCHIP_1)
                .define('R', OCItems.MEMORY_2)
                .define('G', OCItems.GRAPHICS_CARD_0)
                .pattern("MMR")
                .pattern(" G ")
                .save(consumer);
        shaped(OCItems.GRAPHICS_CARD_2, 1, OCItems.GRAPHICS_CARD_1)
                .define('M', OCItems.MICROCHIP_2)
                .define('R', OCItems.MEMORY_4)
                .define('G', OCItems.GRAPHICS_CARD_1)
                .pattern("MMR")
                .pattern(" G ")
                .save(consumer);
        shaped(OCItems.INTERNET_CARD, 1, OCItems.WIRELESS_NETWORK_CARD_1)
                .define('W', OCItems.INTERWEB)
                .define('M', OCItems.MICROCHIP_2)
                .define('R', Items.REDSTONE_TORCH)
                .define('C', OCItems.WIRELESS_NETWORK_CARD_1)
                .define('O', OBSIDIAN)
                .pattern("WMR")
                .pattern(" CO")
                .save(consumer);
        shaped(OCItems.REDSTONE_CARD_1, 1, OCItems.REDSTONE_CARD_0)
                .define('R', REDSTONE_BLOCK)
                .define('M', OCItems.MICROCHIP_1)
                .define('E', ENDER_PEARL)
                .define('C', OCItems.REDSTONE_CARD_0)
                .pattern("RME")
                .pattern(" C ")
                .save(consumer);
        shaped(OCItems.WIRELESS_NETWORK_CARD_0, 1, OCItems.NETWORK_CARD)
                .define('R', Items.REDSTONE_TORCH)
                .define('M', OCItems.MICROCHIP_0)
                .define('C', OCItems.NETWORK_CARD)
                .pattern("RMR")
                .pattern(" C ")
                .save(consumer);
        shaped(OCItems.WIRELESS_NETWORK_CARD_1, 1, OCItems.NETWORK_CARD)
                .define('E', ENDER_PEARL)
                .define('M', OCItems.MICROCHIP_1)
                .define('C', OCItems.NETWORK_CARD)
                .pattern("EM")
                .pattern(" C")
                .save(consumer);
        shaped(OCItems.LINKED_CARD, 2, OCItems.WIRELESS_NETWORK_CARD_1)
                .define('E', Items.ENDER_EYE)
                .define('W', OCItems.WIRELESS_NETWORK_CARD_1)
                .define('I', OCItems.INTERWEB)
                .define('M', OCItems.MICROCHIP_2)
                .pattern("E E")
                .pattern("WIW")
                .pattern("M M")
                .save(as(consumer, OCRecipes.LINKED_CARD.get()));
    }

    private static void upgrades(Consumer<FinishedRecipe> consumer) {
        battery(consumer, OCItems.BATTERY_UPGRADE_0, Ingredient.of(IRON), Ingredient.of(GOLD_NUGGET),
                Ingredient.of(OCBlocks.CAPACITOR), Ingredient.of(GOLD_NUGGET));
        battery(consumer, OCItems.BATTERY_UPGRADE_1, Ingredient.of(GOLD), Ingredient.of(OCBlocks.CAPACITOR),
                Ingredient.of(GOLD_NUGGET), Ingredient.of(OCBlocks.CAPACITOR));
        battery(consumer, OCItems.BATTERY_UPGRADE_2, Ingredient.of(DIAMOND), Ingredient.of(OCBlocks.CAPACITOR),
                Ingredient.of(OCBlocks.CAPACITOR), Ingredient.of(OCBlocks.CAPACITOR));
        shaped(OCItems.CRAFTING_UPGRADE, 1, OCItems.MICROCHIP_0)
                .define('I', IRON)
                .define('S', PISTON)
                .define('M', OCItems.MICROCHIP_0)
                .define('C', Items.CRAFTING_TABLE)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("ISI")
                .pattern("MCM")
                .pattern("IPI")
                .save(consumer);
        shaped(OCItems.EXPERIENCE_UPGRADE, 1, OCItems.ANALYZER)
                .define('G', GOLD)
                .define('A', OCItems.ANALYZER)
                .define('M', OCItems.MICROCHIP_2)
                .define('E', EMERALD)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("GAG")
                .pattern("MEM")
                .pattern("GPG")
                .save(consumer);
        shaped(OCItems.GENERATOR_UPGRADE, 1, OCItems.MICROCHIP_0)
                .define('I', IRON)
                .define('M', OCItems.MICROCHIP_0)
                .define('S', PISTON)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("I I")
                .pattern("MSM")
                .pattern("PIP")
                .save(consumer);
        shaped(OCItems.INVENTORY_UPGRADE, 1, OCItems.MICROCHIP_0)
                .define('I', IRON)
                .define('H', Items.HOPPER)
                .define('D', Items.DISPENSER)
                .define('C', CHEST)
                .define('S', PISTON)
                .define('M', OCItems.MICROCHIP_0)
                .pattern("IHI")
                .pattern("DCS")
                .pattern("IMI")
                .save(consumer);
        shaped(OCItems.INVENTORY_CONTROLLER_UPGRADE, 1, OCItems.INVENTORY_UPGRADE)
                .define('G', GOLD)
                .define('M', OCItems.MICROCHIP_1)
                .define('D', Items.DISPENSER)
                .define('U', OCItems.INVENTORY_UPGRADE)
                .define('S', PISTON)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("GMG")
                .pattern("DUS")
                .pattern("GPG")
                .save(consumer);
        shaped(OCItems.NAVIGATION_UPGRADE, 1, Items.FILLED_MAP)
                .define('G', GOLD)
                .define('C', Items.COMPASS)
                .define('M', OCItems.MICROCHIP_2)
                .define('F', Items.FILLED_MAP)
                .define('W', waterBottle())
                .pattern("GCG")
                .pattern("MFM")
                .pattern("GWG")
                .save(as(consumer, OCRecipes.NAVIGATION_UPGRADE.get()));
        shaped(OCItems.SOLAR_GENERATOR_UPGRADE, 1, OCItems.GENERATOR_UPGRADE)
                .define('G', GLASS)
                .define('M', OCItems.MICROCHIP_2)
                .define('U', OCItems.GENERATOR_UPGRADE)
                .pattern("GGG")
                .pattern("MUM")
                .save(consumer);
        shaped(OCItems.TRADING_UPGRADE, 1, OCItems.MICROCHIP_1)
                .define('M', OCItems.MICROCHIP_1)
                .define('C', CHEST)
                .define('E', EMERALD)
                .define('D', Items.DROPPER)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .define('S', PISTON)
                .pattern("MCM")
                .pattern("EME")
                .pattern("DPS")
                .save(consumer);
    }

    /** A battery upgrade: metal around the middle, transistors at the sides. */
    private static void battery(Consumer<FinishedRecipe> consumer, ItemLike result, Ingredient metal, Ingredient edge,
                                Ingredient middle, Ingredient bottom) {
        shaped(result, 1, OCBlocks.CAPACITOR)
                .define('I', metal)
                .define('E', edge)
                .define('T', OCItems.TRANSISTOR)
                .define('M', middle)
                .define('B', bottom)
                .pattern("IEI")
                .pattern("TMT")
                .pattern("IBI")
                .save(consumer);
    }

    private static void blocks(Consumer<FinishedRecipe> consumer) {
        shaped(OCBlocks.CASE_1, 1, OCBlocks.CASE_0)
                .define('G', GOLD)
                .define('M', OCItems.MICROCHIP_1)
                .define('C', OCBlocks.CASE_0)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("GMG")
                .pattern("MCM")
                .pattern("GPG")
                .save(consumer);
        shaped(OCBlocks.CASE_2, 1, OCBlocks.CASE_1)
                .define('D', DIAMOND)
                .define('M', OCItems.MICROCHIP_2)
                .define('C', OCBlocks.CASE_1)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("DMD")
                .pattern("MCM")
                .pattern("DPD")
                .save(consumer);
        shaped(OCBlocks.GEOLYZER, 1, OCItems.ANALYZER)
                .define('G', GOLD)
                .define('A', OCItems.ANALYZER)
                .define('E', Items.ENDER_EYE)
                .define('M', OCItems.MICROCHIP_1)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("GAG")
                .pattern("EME")
                .pattern("GPG")
                .save(consumer);
        shaped(OCBlocks.HOLOGRAM_0, 1, OCItems.MICROCHIP_1)
                .define('M', OCItems.MICROCHIP_1)
                .define('G', GLASS_PANE)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .define('D', DIAMOND)
                .define('O', OBSIDIAN)
                .define('X', GLOWSTONE_DUST)
                .pattern("MGM")
                .pattern("PDP")
                .pattern("OXO")
                .save(consumer);
        shaped(OCBlocks.HOLOGRAM_1, 1, OCItems.MICROCHIP_2)
                .define('M', OCItems.MICROCHIP_2)
                .define('G', GLASS)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .define('D', DIAMOND_BLOCK)
                .define('O', OBSIDIAN)
                .define('X', Items.BLAZE_POWDER)
                .pattern("MGM")
                .pattern("PDP")
                .pattern("OXO")
                .save(consumer);
        shaped(OCBlocks.RACK, 1, OCItems.WIRELESS_NETWORK_CARD_1)
                .define('M', OCItems.MICROCHIP_2)
                .define('W', OCItems.WIRELESS_NETWORK_CARD_1)
                .define('B', Items.IRON_BARS)
                .define('C', CHEST)
                .define('R', OCBlocks.RELAY)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .define('X', OCBlocks.POWER_DISTRIBUTOR)
                .pattern("MWM")
                .pattern("BCB")
                .pattern("RPX")
                .save(consumer);
        shaped(OCBlocks.SCREEN_0, 1, OCItems.TRANSISTOR)
                .define('I', IRON)
                .define('G', GLASS)
                .define('R', REDSTONE)
                .define('T', OCItems.TRANSISTOR)
                .pattern("IIG")
                .pattern("RTG")
                .pattern("IIG")
                .save(consumer);
        shaped(OCBlocks.SCREEN_1, 1, OCBlocks.SCREEN_0)
                .define('G', GOLD)
                .define('R', Tags.Items.DYES_RED)
                .define('M', OCItems.MICROCHIP_1)
                .define('X', Tags.Items.DYES_GREEN)
                .define('S', OCBlocks.SCREEN_0)
                .define('B', Tags.Items.DYES_BLUE)
                .pattern("GRG")
                .pattern("MXS")
                .pattern("GBG")
                .save(consumer);
        shaped(OCBlocks.SCREEN_2, 1, OCBlocks.SCREEN_1)
                .define('O', OBSIDIAN)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .define('M', OCItems.MICROCHIP_2)
                .define('B', BLAZE_ROD)
                .define('Q', QUARTZ)
                .define('S', OCBlocks.SCREEN_1)
                .pattern("OPM")
                .pattern("BQS")
                .pattern("OPM")
                .save(consumer);
    }
}
