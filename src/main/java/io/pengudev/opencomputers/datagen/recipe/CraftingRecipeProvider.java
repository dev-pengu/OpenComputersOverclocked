package io.pengudev.opencomputers.datagen.recipe;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.block.ChameliumBlock;
import io.pengudev.opencomputers.common.loot.LootDisks;
import io.pengudev.opencomputers.common.recipe.RecipeSet;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.common.registry.OCRecipes;
import io.pengudev.opencomputers.integration.ModIntegration;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.recipes.SpecialRecipeBuilder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.crafting.ConditionalRecipe;
import net.minecraftforge.common.crafting.conditions.ModLoadedCondition;

import java.util.function.Consumer;

import javax.annotation.ParametersAreNonnullByDefault;

import static io.pengudev.opencomputers.datagen.recipe.RecipeIngredients.*;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class CraftingRecipeProvider extends OpenComputersRecipeProvider {

    public CraftingRecipeProvider(PackOutput packOutput) {
        super(packOutput);
    }

    @Override
    protected void buildRecipes(Consumer<FinishedRecipe> output) {
        RecipeSets sets = new RecipeSets();
        registerDefaultRecipes(sets.of(RecipeSet.DEFAULT));
        HardModeRecipes.register(sets.of(RecipeSet.HARD));
        PeacefulRecipes.register(sets.of(RecipeSet.PEACEFUL));
        if (!ModIntegration.GTCEU.isLoaded()) {
            throw new IllegalStateException("The GregTech recipe set needs GregTech CEu loaded in the datagen");
        }
        GregTechRecipes.register(sets.of(RecipeSet.GREGTECH));
        sets.write(output);
        registerAdAstraRecipes(output);
    }

    /** The world sensor card, made with Ad Astra's TI-69 */
    private void registerAdAstraRecipes(Consumer<FinishedRecipe> output) {
        if (!ModIntegration.ADASTRA.isLoaded()) {
            throw new IllegalStateException("The Ad Astra recipes need Ad Astra loaded in the datagen");
        }
        Item sensor = BuiltInRegistries.ITEM.get(new ResourceLocation(ModIntegration.ADASTRA.getModId(), "ti_69"));
        shaped(OCItems.WORLD_SENSOR_CARD, 1, OCItems.CARD_BASE)
                .define('S', sensor)
                .define('M', OCItems.MICROCHIP_1)
                .define('C', OCItems.CARD_BASE)
                .pattern("SM")
                .pattern(" C")
                .save(recipe -> ConditionalRecipe.builder()
                        .addCondition(new ModLoadedCondition(ModIntegration.ADASTRA.getModId()))
                        .addRecipe(recipe)
                        .generateAdvancement(recipe.getAdvancementId())
                        .build(output, recipe.getId()));
    }

    private void registerDefaultRecipes(Consumer<FinishedRecipe> consumer) {
        registerCraftingMaterials(consumer);
        registerComponentRecipes(consumer);
        registerCardRecipes(consumer);
        registerUpgradeRecipes(consumer);
        registerDeviceRecipes(consumer);
        registerToolRecipes(consumer);
        registerBlockRecipes(consumer);
        registerChameliumRecipes(consumer);
        registerSpecialRecipes(consumer);
        SimpleCookingRecipeBuilder.smelting(Ingredient.of(OCItems.RAW_CIRCUIT_BOARD), RecipeCategory.MISC,
                OCItems.PRINTED_CIRCUIT_BOARD, 0.1f, 200)
                .unlockedBy("has_raw_circuit_board", has(OCItems.RAW_CIRCUIT_BOARD))
                .save(consumer);
    }

    private void registerChameliumRecipes(Consumer<FinishedRecipe> consumer) {
        shaped(OCItems.CHAMELIUM, 16, Items.CHARCOAL)
                .define('G', Tags.Items.GRAVEL)
                .define('R', REDSTONE)
                .define('C', Items.CHARCOAL)
                .define('W', Items.WATER_BUCKET)
                .pattern("GRG")
                .pattern("RCR")
                .pattern("GWG")
                .save(consumer);
        // As in the original, a fresh block is black (its metadata 0).
        shaped(OCBlocks.CHAMELIUM_BLOCKS.get(DyeColor.BLACK), 1, OCItems.CHAMELIUM)
                .define('C', OCItems.CHAMELIUM)
                .pattern("CCC")
                .pattern("CCC")
                .pattern("CCC")
                .save(consumer);
        shapeless(OCItems.CHAMELIUM, 9, ChameliumBlock.ITEMS)
                .requires(ChameliumBlock.ITEMS)
                .save(consumer, Constants.resource("chamelium_from_block"));
        for (DyeColor color : DyeColor.values()) {
            shapeless(OCBlocks.CHAMELIUM_BLOCKS.get(color), 1, ChameliumBlock.ITEMS)
                    .requires(ChameliumBlock.ITEMS)
                    .requires(color.getTag())
                    .save(consumer, Constants.resource("dye_" + color.getSerializedName() + "_chamelium_block"));
        }
        shaped(OCItems.NANOMACHINES, 1, OCItems.ACID)
                .define('C', OCItems.CHAMELIUM)
                .define('W', OCItems.WIRELESS_NETWORK_CARD_1)
                .define('P', OCItems.CPU1)
                .define('A', OCItems.ACID)
                .define('R', OCItems.MEMORY_0)
                .define('X', OCBlocks.CAPACITOR)
                .pattern("CWC")
                .pattern("PAR")
                .pattern("CXC")
                .save(consumer);
        shaped(OCItems.MFU, 1, OCItems.LINKED_CARD)
                .define('C', OCItems.CHAMELIUM)
                .define('L', LAPIS)
                .define('K', OCItems.LINKED_CARD)
                .define('A', OCBlocks.ADAPTER)
                .pattern("CLC")
                .pattern("KAK")
                .pattern("CLC")
                .save(consumer);
    }

    private void registerCraftingMaterials(Consumer<FinishedRecipe> consumer) {
        shapeless(OCItems.RAW_CIRCUIT_BOARD, 8, Items.CLAY)
                .requires(GOLD)
                .requires(Items.CLAY)
                .requires(Tags.Items.DYES_GREEN)
                .save(consumer);
        shaped(OCItems.TRANSISTOR, 8, Items.REDSTONE)
                .define('I', IRON)
                .define('G', GOLD_NUGGET)
                .define('P', Items.PAPER)
                .define('R', REDSTONE)
                .pattern("III")
                .pattern("GPG")
                .pattern(" R ")
                .save(consumer);
        shaped(OCItems.INTERWEB, 1, ENDER_PEARL)
                .define('S', Tags.Items.STRING)
                .define('P', ENDER_PEARL)
                .pattern("SSS")
                .pattern("SPS")
                .pattern("SSS")
                .save(consumer);
        shaped(OCItems.DISK, 1, IRON_NUGGET)
                .define('I', IRON_NUGGET)
                .pattern(" I ")
                .pattern("I I")
                .pattern(" I ")
                .save(consumer);
        shaped(OCItems.CUTTING_WIRE, 1, IRON_NUGGET)
                .define('S', STICK)
                .define('I', IRON_NUGGET)
                .pattern("SIS")
                .save(consumer);
        shapeless(OCItems.DIAMOND_CHIP, 6, OCItems.CUTTING_WIRE)
                .requires(OCItems.CUTTING_WIRE)
                .requires(DIAMOND)
                .save(consumer);
        shaped(OCItems.ARROW_KEYS, 1, BUTTON)
                .define('B', BUTTON)
                .pattern(" B ")
                .pattern("BBB")
                .save(consumer);
        shaped(OCItems.BUTTON_GROUP, 1, BUTTON)
                .define('B', BUTTON)
                .pattern("BBB")
                .pattern("BBB")
                .save(consumer);
        shaped(OCItems.NUM_PAD, 1, BUTTON)
                .define('B', BUTTON)
                .pattern("BBB")
                .pattern("BBB")
                .pattern("BBB")
                .save(consumer);
        shaped(OCItems.MICROCHIP_0, 8, OCItems.TRANSISTOR)
                .define('I', IRON_NUGGET)
                .define('R', REDSTONE)
                .define('T', OCItems.TRANSISTOR)
                .pattern("III")
                .pattern("RTR")
                .pattern("III")
                .save(consumer);
        shaped(OCItems.MICROCHIP_1, 4, OCItems.TRANSISTOR)
                .define('G', GOLD_NUGGET)
                .define('R', REDSTONE)
                .define('T', OCItems.TRANSISTOR)
                .pattern("GGG")
                .pattern("RTR")
                .pattern("GGG")
                .save(consumer);
        shaped(OCItems.MICROCHIP_2, 2, OCItems.DIAMOND_CHIP)
                .define('D', OCItems.DIAMOND_CHIP)
                .define('R', REDSTONE)
                .define('T', OCItems.TRANSISTOR)
                .pattern("DDD")
                .pattern("RTR")
                .pattern("DDD")
                .save(consumer);
        shaped(OCItems.CARD_BASE, 1, OCItems.PRINTED_CIRCUIT_BOARD)
                .define('I', IRON_NUGGET)
                .define('G', GOLD_NUGGET)
                .define('B', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("I ")
                .pattern("IB")
                .pattern("IG")
                .save(consumer);
        shaped(OCItems.CONTROL_UNIT, 1, OCItems.TRANSISTOR)
                .define('G', GOLD_NUGGET)
                .define('R', REDSTONE)
                .define('T', OCItems.TRANSISTOR)
                .define('C', Items.CLOCK)
                .pattern("GRG")
                .pattern("TCT")
                .pattern("GTG")
                .save(consumer);
        shaped(OCItems.ALU, 1, OCItems.MICROCHIP_0)
                .define('M', OCItems.MICROCHIP_0)
                .define('R', REDSTONE)
                .define('T', OCItems.TRANSISTOR)
                .define('I', IRON_NUGGET)
                .pattern("IRI")
                .pattern("TMT")
                .pattern("ITI")
                .save(consumer);
        shapeless(OCItems.ACID, 1, Items.FERMENTED_SPIDER_EYE)
                .requires(Items.WATER_BUCKET)
                .requires(Items.SUGAR)
                .requires(Tags.Items.SLIMEBALLS)
                .requires(Items.FERMENTED_SPIDER_EYE)
                .requires(Tags.Items.BONES)
                .save(consumer);
        shaped(OCItems.INK_CARTRIDGE_EMPTY, 1, OCItems.PRINTED_CIRCUIT_BOARD)
                .define('I', IRON_NUGGET)
                .define('D', Items.DISPENSER)
                .define('T', OCItems.TRANSISTOR)
                .define('B', Items.BUCKET)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("IDI")
                .pattern("TBT")
                .pattern("IPI")
                .save(consumer);
        shaped(OCBlocks.PRINTER, 1, OCItems.MICROCHIP_2)
                .define('I', IRON)
                .define('H', Items.HOPPER)
                .define('P', PISTON)
                .define('M', OCItems.MICROCHIP_2)
                .define('B', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("IHI")
                .pattern("PMP")
                .pattern("IBI")
                .save(consumer);
        shaped(OCItems.TEXTURE_PICKER, 1, OCItems.ANALYZER)
                .define('K', Tags.Items.DYES_BLACK)
                .define('R', Tags.Items.DYES_RED)
                .define('G', Tags.Items.DYES_GREEN)
                .define('B', Tags.Items.DYES_BLUE)
                .define('A', OCItems.ANALYZER)
                .define('P', Tags.Items.DYES_PURPLE)
                .define('Y', Tags.Items.DYES_YELLOW)
                .define('M', Tags.Items.DYES_MAGENTA)
                .define('W', Tags.Items.DYES_WHITE)
                .pattern("KRG")
                .pattern("BAP")
                .pattern("YMW")
                .save(consumer);
        shapeless(OCItems.INK_CARTRIDGE, 1, OCItems.INK_CARTRIDGE_EMPTY)
                .requires(Tags.Items.DYES_CYAN)
                .requires(Tags.Items.DYES_MAGENTA)
                .requires(Tags.Items.DYES_YELLOW)
                .requires(Tags.Items.DYES_BLACK)
                .requires(OCItems.INK_CARTRIDGE_EMPTY)
                .save(consumer);
    }

    private void registerComponentRecipes(Consumer<FinishedRecipe> consumer) {
        // Processors.
        shaped(OCItems.CPU0, 1, OCItems.CONTROL_UNIT)
                .define('N', IRON_NUGGET)
                .define('R', REDSTONE)
                .define('M', OCItems.MICROCHIP_0)
                .define('C', OCItems.CONTROL_UNIT)
                .define('A', OCItems.ALU)
                .pattern("NRN")
                .pattern("MCM")
                .pattern("NAN")
                .save(consumer);
        shaped(OCItems.CPU1, 1, OCItems.CONTROL_UNIT)
                .define('N', GOLD_NUGGET)
                .define('R', REDSTONE)
                .define('M', OCItems.MICROCHIP_1)
                .define('C', OCItems.CONTROL_UNIT)
                .define('A', OCItems.ALU)
                .pattern("NRN")
                .pattern("MCM")
                .pattern("NAN")
                .save(consumer);
        shaped(OCItems.CPU2, 1, OCItems.CONTROL_UNIT)
                .define('N', OCItems.DIAMOND_CHIP)
                .define('R', REDSTONE)
                .define('M', OCItems.MICROCHIP_2)
                .define('C', OCItems.CONTROL_UNIT)
                .define('A', OCItems.ALU)
                .pattern("NRN")
                .pattern("MCM")
                .pattern("NAN")
                .save(consumer);
        shaped(OCItems.APU0, 1, OCItems.CPU1)
                .define('N', GOLD_NUGGET)
                .define('M', OCItems.MICROCHIP_0)
                .define('C', OCItems.CPU1)
                .define('B', OCItems.COMPONENT_BUS_0)
                .define('G', OCItems.GRAPHICS_CARD_0)
                .pattern("NMN")
                .pattern("CBG")
                .pattern("NMN")
                .save(consumer);
        shaped(OCItems.APU1, 1, OCItems.CPU2)
                .define('N', OCItems.DIAMOND_CHIP)
                .define('M', OCItems.MICROCHIP_1)
                .define('C', OCItems.CPU2)
                .define('B', OCItems.COMPONENT_BUS_1)
                .define('G', OCItems.GRAPHICS_CARD_1)
                .pattern("NMN")
                .pattern("CBG")
                .pattern("NMN")
                .save(consumer);

        // Component buses.
        shaped(OCItems.COMPONENT_BUS_0, 1, OCItems.CONTROL_UNIT)
                .define('N', IRON_NUGGET)
                .define('R', REDSTONE)
                .define('M', OCItems.MICROCHIP_0)
                .define('C', OCItems.CONTROL_UNIT)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("NRN")
                .pattern("MC ")
                .pattern("NPN")
                .save(consumer);
        shaped(OCItems.COMPONENT_BUS_1, 1, OCItems.CONTROL_UNIT)
                .define('N', GOLD_NUGGET)
                .define('R', REDSTONE)
                .define('M', OCItems.MICROCHIP_1)
                .define('C', OCItems.CONTROL_UNIT)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("NRN")
                .pattern("MC ")
                .pattern("NPN")
                .save(consumer);
        shaped(OCItems.COMPONENT_BUS_2, 1, OCItems.CONTROL_UNIT)
                .define('N', OCItems.DIAMOND_CHIP)
                .define('R', REDSTONE)
                .define('M', OCItems.MICROCHIP_2)
                .define('C', OCItems.CONTROL_UNIT)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("NRN")
                .pattern("MC ")
                .pattern("NPN")
                .save(consumer);

        // Memory.
        memory(consumer, OCItems.MEMORY_0, OCItems.MICROCHIP_0, null);
        memory(consumer, OCItems.MEMORY_1, OCItems.MICROCHIP_0, OCItems.MICROCHIP_1);
        memory(consumer, OCItems.MEMORY_2, OCItems.MICROCHIP_1, null);
        memory(consumer, OCItems.MEMORY_3, OCItems.MICROCHIP_1, OCItems.MICROCHIP_2);
        memory(consumer, OCItems.MEMORY_4, OCItems.MICROCHIP_2, null);
        shaped(OCItems.MEMORY_5, 1, OCItems.MICROCHIP_2)
                .define('M', OCItems.MICROCHIP_2)
                .define('C', OCItems.MICROCHIP_1)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("MMM")
                .pattern("CPC")
                .save(consumer);

        // Storage.
        shaped(OCItems.EEPROM, 1, OCItems.MICROCHIP_0)
                .define('G', GOLD_NUGGET)
                .define('T', OCItems.TRANSISTOR)
                .define('P', Items.PAPER)
                .define('M', OCItems.MICROCHIP_0)
                .define('R', Items.REDSTONE_TORCH)
                .pattern("GTG")
                .pattern("PMP")
                .pattern("GRG")
                .save(consumer);
        shaped(OCItems.FLOPPY_DISK, 1, OCItems.DISK)
                .define('I', IRON_NUGGET)
                .define('L', Items.LEVER)
                .define('P', Items.PAPER)
                .define('D', OCItems.DISK)
                .pattern("ILI")
                .pattern("PDP")
                .pattern("IPI")
                .save(consumer);
        hardDiskDrive(consumer, OCItems.HARD_DISK_DRIVE_0, OCItems.MICROCHIP_0, Ingredient.of(IRON));
        hardDiskDrive(consumer, OCItems.HARD_DISK_DRIVE_1, OCItems.MICROCHIP_1, Ingredient.of(GOLD));
        hardDiskDrive(consumer, OCItems.HARD_DISK_DRIVE_2, OCItems.MICROCHIP_2, Ingredient.of(DIAMOND));
    }

    private void memory(Consumer<FinishedRecipe> consumer, ItemLike result, ItemLike chip, ItemLike middle) {
        var builder = shaped(result, 1, chip)
                .define('M', chip)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD);
        if (middle == null) {
            builder.define('X', IRON_NUGGET);
        } else {
            builder.define('X', middle);
        }
        builder.pattern("MXM").pattern(" P ").save(consumer);
    }

    private void hardDiskDrive(Consumer<FinishedRecipe> consumer, ItemLike result, ItemLike chip, Ingredient metal) {
        shaped(result, 1, OCItems.DISK)
                .define('M', chip)
                .define('D', OCItems.DISK)
                .define('I', metal)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .define('S', PISTON)
                .pattern("MDI")
                .pattern("PDS")
                .pattern("MDI")
                .save(consumer);
    }

    private void registerCardRecipes(Consumer<FinishedRecipe> consumer) {
        shaped(OCItems.DATA_CARD_0, 1, OCItems.CARD_BASE)
                .define('N', IRON_NUGGET)
                .define('A', OCItems.ALU)
                .define('M', OCItems.MICROCHIP_1)
                .define('C', OCItems.CARD_BASE)
                .pattern("NAM")
                .pattern(" C ")
                .save(consumer);
        shaped(OCItems.DATA_CARD_1, 1, OCItems.CARD_BASE)
                .define('N', GOLD_NUGGET)
                .define('P', OCItems.CPU0)
                .define('M', OCItems.MICROCHIP_2)
                .define('C', OCItems.CARD_BASE)
                .pattern("NPM")
                .pattern(" C ")
                .save(consumer);
        shaped(OCItems.DATA_CARD_2, 1, OCItems.CARD_BASE)
                .define('D', OCItems.DIAMOND_CHIP)
                .define('P', OCItems.CPU1)
                .define('R', OCItems.MEMORY_4)
                .define('C', OCItems.CARD_BASE)
                .pattern("DPR")
                .pattern(" C ")
                .save(consumer);
        graphicsCard(consumer, OCItems.GRAPHICS_CARD_0, OCItems.MICROCHIP_0, OCItems.MEMORY_0);
        graphicsCard(consumer, OCItems.GRAPHICS_CARD_1, OCItems.MICROCHIP_1, OCItems.MEMORY_2);
        graphicsCard(consumer, OCItems.GRAPHICS_CARD_2, OCItems.MICROCHIP_2, OCItems.MEMORY_4);
        shaped(OCItems.INTERNET_CARD, 1, OCItems.CARD_BASE)
                .define('W', OCItems.INTERWEB)
                .define('M', OCItems.MICROCHIP_1)
                .define('R', Items.REDSTONE_TORCH)
                .define('C', OCItems.CARD_BASE)
                .define('O', OBSIDIAN)
                .pattern("WMR")
                .pattern(" CO")
                .save(consumer);
        shaped(OCItems.REDSTONE_CARD_0, 1, OCItems.CARD_BASE)
                .define('R', Items.REDSTONE_TORCH)
                .define('M', OCItems.MICROCHIP_0)
                .define('C', OCItems.CARD_BASE)
                .pattern("RM")
                .pattern(" C")
                .save(consumer);
        shaped(OCItems.REDSTONE_CARD_1, 1, OCItems.CARD_BASE)
                .define('R', REDSTONE_BLOCK)
                .define('M', OCItems.MICROCHIP_1)
                .define('E', ENDER_PEARL)
                .define('C', OCItems.CARD_BASE)
                .pattern("RME")
                .pattern(" C ")
                .save(consumer);
        shaped(OCItems.NETWORK_CARD, 1, OCItems.CARD_BASE)
                .define('X', OCBlocks.CABLE)
                .define('M', OCItems.MICROCHIP_0)
                .define('C', OCItems.CARD_BASE)
                .pattern("XM")
                .pattern(" C")
                .save(consumer);
        shaped(OCItems.WIRELESS_NETWORK_CARD_0, 1, OCItems.CARD_BASE)
                .define('R', Items.REDSTONE_TORCH)
                .define('M', OCItems.MICROCHIP_0)
                .define('C', OCItems.CARD_BASE)
                .pattern("RMR")
                .pattern(" C ")
                .save(consumer);
        shaped(OCItems.WIRELESS_NETWORK_CARD_1, 1, OCItems.CARD_BASE)
                .define('E', ENDER_PEARL)
                .define('M', OCItems.MICROCHIP_1)
                .define('C', OCItems.CARD_BASE)
                .pattern("EM")
                .pattern(" C")
                .save(consumer);
        // The two cards are linked to each other.
        shaped(OCItems.LINKED_CARD, 2, OCItems.NETWORK_CARD)
                .define('E', Items.ENDER_EYE)
                .define('L', OCItems.NETWORK_CARD)
                .define('W', OCItems.INTERWEB)
                .define('M', OCItems.MICROCHIP_2)
                .pattern("E E")
                .pattern("LWL")
                .pattern("M M")
                .save(as(consumer, OCRecipes.LINKED_CARD.get()));
    }

    private void graphicsCard(Consumer<FinishedRecipe> consumer, ItemLike result, ItemLike chip, ItemLike memory) {
        shaped(result, 1, OCItems.CARD_BASE)
                .define('M', chip)
                .define('A', OCItems.ALU)
                .define('R', memory)
                .define('C', OCItems.CARD_BASE)
                .pattern("MAR")
                .pattern(" C ")
                .save(consumer);
    }

    private void registerUpgradeRecipes(Consumer<FinishedRecipe> consumer) {
        shaped(OCItems.ANGEL_UPGRADE, 1, OCItems.MICROCHIP_0)
                .define('I', IRON)
                .define('E', ENDER_PEARL)
                .define('M', OCItems.MICROCHIP_0)
                .define('S', Items.STICKY_PISTON)
                .pattern("IEI")
                .pattern("MSM")
                .pattern("IEI")
                .save(consumer);
        shaped(OCItems.BATTERY_UPGRADE_0, 1, OCBlocks.CAPACITOR)
                .define('I', IRON_NUGGET)
                .define('G', GOLD_NUGGET)
                .define('B', Items.IRON_BARS)
                .define('C', OCBlocks.CAPACITOR)
                .pattern("IGI")
                .pattern("BCB")
                .pattern("IGI")
                .save(consumer);
        shaped(OCItems.BATTERY_UPGRADE_1, 1, OCBlocks.CAPACITOR)
                .define('I', IRON_NUGGET)
                .define('G', GOLD_NUGGET)
                .define('B', Items.IRON_BARS)
                .define('C', OCBlocks.CAPACITOR)
                .pattern("ICI")
                .pattern("BGB")
                .pattern("ICI")
                .save(consumer);
        shaped(OCItems.BATTERY_UPGRADE_2, 1, OCBlocks.CAPACITOR)
                .define('I', IRON_NUGGET)
                .define('D', OCItems.DIAMOND_CHIP)
                .define('C', OCBlocks.CAPACITOR)
                .pattern("ICI")
                .pattern("CDC")
                .pattern("ICI")
                .save(consumer);
        shaped(OCItems.CHUNKLOADER_UPGRADE, 1, OCItems.MICROCHIP_2)
                .define('G', GOLD)
                .define('X', GLASS)
                .define('M', OCItems.MICROCHIP_2)
                .define('E', Items.ENDER_EYE)
                .define('O', OBSIDIAN)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("GXG")
                .pattern("MEM")
                .pattern("OPO")
                .save(consumer);
        shaped(OCItems.CRAFTING_UPGRADE, 1, OCItems.MICROCHIP_0)
                .define('I', IRON)
                .define('M', OCItems.MICROCHIP_0)
                .define('C', Items.CRAFTING_TABLE)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("I I")
                .pattern("MCM")
                .pattern("IPI")
                .save(consumer);
        databaseUpgrade(consumer, OCItems.DATABASE_UPGRADE_0, OCItems.MICROCHIP_0, OCItems.HARD_DISK_DRIVE_0.get());
        databaseUpgrade(consumer, OCItems.DATABASE_UPGRADE_1, OCItems.MICROCHIP_1, OCItems.HARD_DISK_DRIVE_1.get());
        databaseUpgrade(consumer, OCItems.DATABASE_UPGRADE_2, OCItems.MICROCHIP_2, OCItems.HARD_DISK_DRIVE_2.get());
        shaped(OCItems.EXPERIENCE_UPGRADE, 1, OCItems.MICROCHIP_1)
                .define('G', GOLD)
                .define('M', OCItems.MICROCHIP_1)
                .define('E', EMERALD)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("G G")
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
                .pattern("IPI")
                .save(consumer);
        shaped(OCItems.HOVER_UPGRADE_0, 1, OCItems.MICROCHIP_0)
                .define('F', Tags.Items.FEATHERS)
                .define('M', OCItems.MICROCHIP_0)
                .define('N', IRON_NUGGET)
                .define('L', Tags.Items.LEATHER)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("FMF")
                .pattern("NLN")
                .pattern("FPF")
                .save(consumer);
        shaped(OCItems.HOVER_BOOTS, 1, OCItems.DRONE_CASE_0)
                .define('N', IRON_NUGGET)
                .define('H', OCItems.HOVER_UPGRADE_1)
                .define('L', Tags.Items.LEATHER)
                .define('D', OCItems.DRONE_CASE_0)
                .define('C', OCBlocks.CAPACITOR)
                .pattern("NHN")
                .pattern("LDL")
                .pattern("NCN")
                .save(consumer);
        shaped(OCItems.HOVER_UPGRADE_1, 1, OCItems.MICROCHIP_1)
                .define('E', END_STONE)
                .define('M', OCItems.MICROCHIP_1)
                .define('N', GOLD_NUGGET)
                .define('I', IRON)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("EME")
                .pattern("NIN")
                .pattern("EPE")
                .save(consumer);
        shaped(OCItems.INVENTORY_UPGRADE, 1, OCItems.MICROCHIP_0)
                .define('W', PLANKS)
                .define('H', Items.HOPPER)
                .define('D', Items.DROPPER)
                .define('C', CHEST)
                .define('S', PISTON)
                .define('M', OCItems.MICROCHIP_0)
                .pattern("WHW")
                .pattern("DCS")
                .pattern("WMW")
                .save(consumer);
        shaped(OCItems.INVENTORY_CONTROLLER_UPGRADE, 1, OCItems.ANALYZER)
                .define('G', GOLD)
                .define('A', OCItems.ANALYZER)
                .define('D', Items.DROPPER)
                .define('M', OCItems.MICROCHIP_1)
                .define('S', PISTON)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("GAG")
                .pattern("DMS")
                .pattern("GPG")
                .save(consumer);
        shaped(OCItems.LEASH_UPGRADE, 1, OCItems.CONTROL_UNIT)
                .define('I', IRON)
                .define('L', Items.LEAD)
                .define('C', OCItems.CONTROL_UNIT)
                .pattern("ILI")
                .pattern("LCL")
                .pattern("ILI")
                .save(consumer);
        // Bound to the map used to craft it.
        shaped(OCItems.NAVIGATION_UPGRADE, 1, Items.FILLED_MAP)
                .define('G', GOLD)
                .define('C', Items.COMPASS)
                .define('M', OCItems.MICROCHIP_1)
                .define('F', Items.FILLED_MAP)
                .define('W', waterBottle())
                .pattern("GCG")
                .pattern("MFM")
                .pattern("GWG")
                .save(as(consumer, OCRecipes.NAVIGATION_UPGRADE.get()));
        shaped(OCItems.PISTON_UPGRADE, 1, OCItems.MICROCHIP_0)
                .define('I', IRON)
                .define('S', PISTON)
                .define('T', STICK)
                .define('M', OCItems.MICROCHIP_0)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("ISI")
                .pattern("TMT")
                .pattern("IPI")
                .save(consumer);
        shaped(OCItems.SIGN_UPGRADE, 1, OCItems.MICROCHIP_0)
                .define('I', IRON)
                .define('D', Tags.Items.DYES_BLACK)
                .define('M', OCItems.MICROCHIP_0)
                .define('T', STICK)
                .define('S', Items.STICKY_PISTON)
                .pattern("IDI")
                .pattern("MTM")
                .pattern("ISI")
                .save(consumer);
        shaped(OCItems.SOLAR_GENERATOR_UPGRADE, 1, OCItems.MICROCHIP_2)
                .define('G', GLASS)
                .define('M', OCItems.MICROCHIP_2)
                .define('L', LAPIS_BLOCK)
                .define('I', IRON)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("GGG")
                .pattern("MLM")
                .pattern("IPI")
                .save(consumer);
        shaped(OCItems.TANK_UPGRADE, 1, OCItems.MICROCHIP_0)
                .define('W', PLANKS)
                .define('B', Items.IRON_BARS)
                .define('D', Items.DISPENSER)
                .define('C', Items.CAULDRON)
                .define('S', PISTON)
                .define('M', OCItems.MICROCHIP_0)
                .pattern("WBW")
                .pattern("DCS")
                .pattern("WMW")
                .save(consumer);
        shaped(OCItems.TANK_CONTROLLER_UPGRADE, 1, OCItems.MICROCHIP_1)
                .define('G', GOLD)
                .define('B', Items.GLASS_BOTTLE)
                .define('D', Items.DISPENSER)
                .define('M', OCItems.MICROCHIP_1)
                .define('S', PISTON)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("GBG")
                .pattern("DMS")
                .pattern("GPG")
                .save(consumer);
        shaped(OCItems.TRACTOR_BEAM_UPGRADE, 1, OCBlocks.CAPACITOR)
                .define('G', GOLD)
                .define('S', PISTON)
                .define('I', IRON)
                .define('C', OCBlocks.CAPACITOR)
                .define('M', OCItems.MICROCHIP_2)
                .pattern("GSG")
                .pattern("ICI")
                .pattern("GMG")
                .save(consumer);
        shaped(OCItems.TRADING_UPGRADE, 1, OCItems.MICROCHIP_1)
                .define('G', GOLD)
                .define('C', CHEST)
                .define('E', EMERALD)
                .define('M', OCItems.MICROCHIP_1)
                .define('D', Items.DROPPER)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .define('S', PISTON)
                .pattern("GCG")
                .pattern("EME")
                .pattern("DPS")
                .save(consumer);

        // Containers.
        container(consumer, OCItems.CARD_CONTAINER_0, IRON, OCItems.MICROCHIP_0, OCItems.CARD_BASE);
        container(consumer, OCItems.CARD_CONTAINER_1, IRON, OCItems.MICROCHIP_1, OCItems.CARD_BASE);
        container(consumer, OCItems.CARD_CONTAINER_2, GOLD, OCItems.MICROCHIP_1, OCItems.CARD_BASE);
        container(consumer, OCItems.UPGRADE_CONTAINER_0, IRON, OCItems.MICROCHIP_0, OCItems.PRINTED_CIRCUIT_BOARD);
        container(consumer, OCItems.UPGRADE_CONTAINER_1, IRON, OCItems.MICROCHIP_1, OCItems.PRINTED_CIRCUIT_BOARD);
        container(consumer, OCItems.UPGRADE_CONTAINER_2, GOLD, OCItems.MICROCHIP_1, OCItems.PRINTED_CIRCUIT_BOARD);
    }

    private void databaseUpgrade(Consumer<FinishedRecipe> consumer, ItemLike result, ItemLike chip, ItemLike hdd) {
        shaped(result, 1, OCItems.ANALYZER)
                .define('I', IRON)
                .define('A', OCItems.ANALYZER)
                .define('M', chip)
                .define('H', hdd)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("IAI")
                .pattern("MHM")
                .pattern("IPI")
                .save(consumer);
    }

    private void container(Consumer<FinishedRecipe> consumer, ItemLike result, TagKey<Item> metal, ItemLike chip,
                           ItemLike base) {
        shaped(result, 1, base)
                .define('I', metal)
                .define('M', chip)
                .define('S', PISTON)
                .define('C', CHEST)
                .define('B', base)
                .pattern("IMI")
                .pattern("SC ")
                .pattern("IBI")
                .save(consumer);
    }

    private void registerDeviceRecipes(Consumer<FinishedRecipe> consumer) {
        shaped(OCItems.DRONE_CASE_0, 1, OCItems.MICROCONTROLLER_CASE_0)
                .define('E', END_STONE)
                .define('C', Items.COMPASS)
                .define('M', OCItems.MICROCHIP_0)
                .define('X', OCItems.MICROCONTROLLER_CASE_0)
                .define('B', OCItems.COMPONENT_BUS_1)
                .pattern("ECE")
                .pattern("MXM")
                .pattern("EBE")
                .save(consumer);
        shaped(OCItems.DRONE_CASE_1, 1, OCItems.MICROCONTROLLER_CASE_1)
                .define('E', END_STONE)
                .define('C', Items.COMPASS)
                .define('M', OCItems.MICROCHIP_1)
                .define('X', OCItems.MICROCONTROLLER_CASE_1)
                .define('B', OCItems.COMPONENT_BUS_2)
                .pattern("ECE")
                .pattern("MXM")
                .pattern("EBE")
                .save(consumer);
        shaped(OCItems.MICROCONTROLLER_CASE_0, 1, OCItems.MICROCHIP_0)
                .define('N', IRON_NUGGET)
                .define('M', OCItems.MICROCHIP_0)
                .define('R', REDSTONE)
                .define('C', CHEST)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("NMN")
                .pattern("RCR")
                .pattern("NPN")
                .save(consumer);
        shaped(OCItems.MICROCONTROLLER_CASE_1, 1, OCItems.MICROCHIP_2)
                .define('N', GOLD_NUGGET)
                .define('M', OCItems.MICROCHIP_2)
                .define('R', REDSTONE_BLOCK)
                .define('C', CHEST)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("NMN")
                .pattern("RCR")
                .pattern("NPN")
                .save(consumer);
        shaped(OCItems.TABLET_CASE_0, 1, OCBlocks.SCREEN_1)
                .define('G', GOLD)
                .define('B', BUTTON)
                .define('C', OCItems.COMPONENT_BUS_0)
                .define('S', OCBlocks.SCREEN_1)
                .define('M', OCItems.MICROCHIP_2)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("GBG")
                .pattern("CSM")
                .pattern("GPG")
                .save(consumer);
        shaped(OCItems.TABLET_CASE_1, 1, OCBlocks.SCREEN_1)
                .define('X', OCItems.MICROCHIP_1)
                .define('B', BUTTON)
                .define('G', GOLD)
                .define('C', OCItems.COMPONENT_BUS_2)
                .define('S', OCBlocks.SCREEN_1)
                .define('M', OCItems.MICROCHIP_2)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("XBG")
                .pattern("CSM")
                .pattern("XPG")
                .save(consumer);
        shaped(OCItems.TERMINAL, 1, OCItems.SOLAR_GENERATOR_UPGRADE)
                .define('N', IRON_NUGGET)
                .define('U', OCItems.SOLAR_GENERATOR_UPGRADE)
                .define('M', OCItems.MICROCHIP_2)
                .define('S', OCBlocks.SCREEN_1)
                .define('W', OCItems.WIRELESS_NETWORK_CARD_1)
                .define('K', OCBlocks.KEYBOARD)
                .pattern("NUN")
                .pattern("MSW")
                .pattern("NKN")
                .save(consumer);

        // Rack mountables.
        shaped(OCItems.DISK_DRIVE_MOUNTABLE, 1, OCBlocks.DISK_DRIVE)
                .define('O', OBSIDIAN)
                .define('M', OCItems.MICROCHIP_0)
                .define('B', Items.IRON_BARS)
                .define('D', OCBlocks.DISK_DRIVE)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("OMO")
                .pattern("BDB")
                .pattern("OPO")
                .save(consumer);
        server(consumer, OCItems.SERVER_0, Ingredient.of(IRON), OCItems.MEMORY_1.get(), OCItems.MICROCHIP_0,
                OCItems.COMPONENT_BUS_0.get());
        server(consumer, OCItems.SERVER_1, Ingredient.of(GOLD), OCItems.MEMORY_3.get(), OCItems.MICROCHIP_1,
                OCItems.COMPONENT_BUS_1.get());
        server(consumer, OCItems.SERVER_2, Ingredient.of(DIAMOND), OCItems.MEMORY_5.get(), OCItems.MICROCHIP_2,
                OCItems.COMPONENT_BUS_2.get());
        shaped(OCItems.TERMINAL_SERVER, 1, OCItems.WIRELESS_NETWORK_CARD_1)
                .define('O', OBSIDIAN)
                .define('W', OCItems.WIRELESS_NETWORK_CARD_1)
                .define('M', OCItems.MICROCHIP_1)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("OWO")
                .pattern("WMW")
                .pattern("OPO")
                .save(consumer);
    }

    private void server(Consumer<FinishedRecipe> consumer, ItemLike result, Ingredient metal, ItemLike memory,
                        ItemLike chip, ItemLike bus) {
        shaped(result, 1, bus)
                .define('I', metal)
                .define('R', memory)
                .define('M', chip)
                .define('B', bus)
                .define('O', OBSIDIAN)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("IRI")
                .pattern("MBM")
                .pattern("OPO")
                .save(consumer);
    }

    private void registerToolRecipes(Consumer<FinishedRecipe> consumer) {
        shaped(OCItems.ANALYZER, 1, OCItems.TRANSISTOR)
                .define('R', Items.REDSTONE_TORCH)
                .define('T', OCItems.TRANSISTOR)
                .define('G', GOLD_NUGGET)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("R ")
                .pattern("TG")
                .pattern("PG")
                .save(consumer);
        shapeless(OCItems.DATA_PAD, 1, OCItems.MICROCHIP_0)
                .requires(Items.BOOK)
                .requires(Items.GLASS_PANE)
                .requires(OCItems.MICROCHIP_0)
                .save(consumer);
        shaped(OCItems.WRENCH, 1, OCItems.MICROCHIP_1)
                .define('I', IRON)
                .define('M', OCItems.MICROCHIP_1)
                .pattern("I I")
                .pattern(" M ")
                .pattern(" I ")
                .save(consumer);
        shaped(OCItems.POCKET_GENERATOR, 1, Items.FURNACE)
                .define('I', IRON)
                .define('M', OCItems.MICROCHIP_1)
                .define('F', Items.FURNACE)
                .define('T', OCItems.TRANSISTOR)
                .define('C', OCBlocks.CAPACITOR)
                .pattern("IMI")
                .pattern("TFT")
                .pattern("ICI")
                .save(consumer);
    }

    private void registerBlockRecipes(Consumer<FinishedRecipe> consumer) {
        computerCase(consumer, OCBlocks.CASE_0, Ingredient.of(IRON), OCItems.MICROCHIP_0);
        computerCase(consumer, OCBlocks.CASE_1, Ingredient.of(GOLD), OCItems.MICROCHIP_1);
        computerCase(consumer, OCBlocks.CASE_2, Ingredient.of(DIAMOND), OCItems.MICROCHIP_2);
        shaped(OCBlocks.RACK, 1, OCItems.WIRELESS_NETWORK_CARD_1)
                .define('D', DIAMOND)
                .define('W', OCItems.WIRELESS_NETWORK_CARD_1)
                .define('B', Items.IRON_BARS)
                .define('C', CHEST)
                .define('R', OCBlocks.RELAY)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .define('X', OCBlocks.POWER_DISTRIBUTOR)
                .pattern("DWD")
                .pattern("BCB")
                .pattern("RPX")
                .save(consumer);
        shaped(OCBlocks.HOLOGRAM_0, 1, OCItems.MICROCHIP_1)
                .define('M', OCItems.MICROCHIP_1)
                .define('G', GLASS_PANE)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .define('D', OCItems.DIAMOND_CHIP)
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
                .define('D', DIAMOND)
                .define('O', OBSIDIAN)
                .define('X', Items.BLAZE_POWDER)
                .pattern("MGM")
                .pattern("PDP")
                .pattern("OXO")
                .save(consumer);
        shaped(OCBlocks.KEYBOARD, 1, OCItems.BUTTON_GROUP)
                .define('B', OCItems.BUTTON_GROUP)
                .define('A', OCItems.ARROW_KEYS)
                .define('N', OCItems.NUM_PAD)
                .pattern("BBB")
                .pattern("BAN")
                .save(consumer);
        shaped(OCBlocks.SCREEN_0, 1, OCItems.MICROCHIP_0)
                .define('I', IRON)
                .define('R', REDSTONE)
                .define('M', OCItems.MICROCHIP_0)
                .define('G', GLASS)
                .pattern("IRI")
                .pattern("RMG")
                .pattern("IRI")
                .save(consumer);
        shaped(OCBlocks.SCREEN_1, 1, OCItems.MICROCHIP_1)
                .define('I', GOLD)
                .define('R', Tags.Items.DYES_RED)
                .define('G', Tags.Items.DYES_GREEN)
                .define('B', Tags.Items.DYES_BLUE)
                .define('M', OCItems.MICROCHIP_1)
                .define('X', GLASS)
                .pattern("IRI")
                .pattern("GMX")
                .pattern("IBI")
                .save(consumer);
        shaped(OCBlocks.SCREEN_2, 1, OCItems.MICROCHIP_2)
                .define('O', OBSIDIAN)
                .define('R', GLOWSTONE_DUST)
                .define('M', OCItems.MICROCHIP_2)
                .define('G', GLASS)
                .pattern("ORO")
                .pattern("RMG")
                .pattern("ORO")
                .save(consumer);
        shaped(OCBlocks.CAPACITOR, 1, OCItems.TRANSISTOR)
                .define('I', IRON)
                .define('G', GOLD_NUGGET)
                .define('T', OCItems.TRANSISTOR)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .define('R', Items.PAPER)
                .pattern("ITI")
                .pattern("GRG")
                .pattern("IPI")
                .save(consumer);
        shapeless(OCBlocks.CARPETED_CAPACITOR, 1, OCBlocks.CAPACITOR)
                .requires(OCBlocks.CAPACITOR)
                .requires(ItemTags.WOOL_CARPETS)
                .save(consumer);
        shaped(OCBlocks.NET_SPLITTER, 1, OCBlocks.CABLE)
                .define('I', IRON)
                .define('C', OCBlocks.CABLE)
                .define('S', PISTON)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("ICI")
                .pattern("CSC")
                .pattern("IPI")
                .save(consumer);
        shaped(OCBlocks.POWER_ACCEPTOR, 1, OCBlocks.CABLE)
                .define('I', IRON)
                .define('G', GOLD)
                .define('C', OCBlocks.CABLE)
                .define('M', OCItems.MICROCHIP_0)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("ICI")
                .pattern("GMG")
                .pattern("IPI")
                .save(consumer);
        shaped(OCBlocks.POWER_DISTRIBUTOR, 1, OCBlocks.CABLE)
                .define('I', IRON)
                .define('G', GOLD)
                .define('C', OCBlocks.CABLE)
                .define('M', OCItems.MICROCHIP_0)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("IGI")
                .pattern("CMC")
                .pattern("IPI")
                .save(consumer);
        shaped(OCBlocks.RELAY, 1, OCItems.NETWORK_CARD)
                .define('I', IRON)
                .define('C', OCBlocks.CABLE)
                .define('N', OCItems.NETWORK_CARD)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("ICI")
                .pattern("CNC")
                .pattern("IPI")
                .save(consumer);
        shaped(OCBlocks.ADAPTER, 1, OCBlocks.CABLE)
                .define('I', IRON)
                .define('C', OCBlocks.CABLE)
                .define('M', OCItems.MICROCHIP_0)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("ICI")
                .pattern("CMC")
                .pattern("IPI")
                .save(consumer);
        shaped(OCBlocks.CABLE, 4, Items.REDSTONE)
                .define('I', IRON_NUGGET)
                .define('R', REDSTONE)
                .pattern(" I ")
                .pattern("IRI")
                .pattern(" I ")
                .save(consumer);
        for (DyeColor color : DyeColor.values()) {
            cables(consumer, color, Ingredient.of(color.getTag()), "dye_" + color.getSerializedName() + "_cables");
        }
        cables(consumer, DyeColor.LIGHT_GRAY, Ingredient.of(Items.WATER_BUCKET), "wash_cables");
        shaped(OCBlocks.DISASSEMBLER, 1, OCItems.ANALYZER)
                .define('C', OCItems.CONTROL_UNIT)
                .define('G', GLASS_PANE)
                .define('A', OCItems.ANALYZER)
                .define('S', PISTON)
                .define('O', OBSIDIAN)
                .define('I', IRON)
                .define('L', Items.LAVA_BUCKET)
                .pattern("CGA")
                .pattern("S O")
                .pattern("ILI")
                .save(consumer);
        shaped(OCBlocks.DISK_DRIVE, 1, OCItems.MICROCHIP_0)
                .define('I', IRON)
                .define('M', OCItems.MICROCHIP_0)
                .define('S', PISTON)
                .define('T', STICK)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("IMI")
                .pattern("ST ")
                .pattern("IPI")
                .save(consumer);
        shaped(OCBlocks.RAID, 1, OCBlocks.DISK_DRIVE)
                .define('N', IRON_NUGGET)
                .define('C', OCItems.CPU2)
                .define('R', OCItems.MEMORY_0)
                .define('D', OCBlocks.DISK_DRIVE)
                .define('M', OCItems.MICROCHIP_1)
                .pattern("NCN")
                .pattern("RDR")
                .pattern("NMN")
                .save(consumer);
        shaped(OCBlocks.GEOLYZER, 1, OCItems.MICROCHIP_1)
                .define('G', GOLD)
                .define('C', Items.COMPASS)
                .define('E', Items.ENDER_EYE)
                .define('M', OCItems.MICROCHIP_1)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("GCG")
                .pattern("EME")
                .pattern("GPG")
                .save(consumer);
        shaped(OCBlocks.MOTION_SENSOR, 1, OCItems.CPU1)
                .define('G', GOLD)
                .define('D', Items.DAYLIGHT_DETECTOR)
                .define('C', OCItems.CPU1)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("GDG")
                .pattern("DCD")
                .pattern("GPG")
                .save(consumer);
        shaped(OCBlocks.REDSTONE_IO, 1, OCItems.REDSTONE_CARD_0)
                .define('I', IRON)
                .define('M', OCItems.MICROCHIP_2)
                .define('R', REDSTONE_BLOCK)
                .define('C', OCItems.REDSTONE_CARD_0)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("IMI")
                .pattern("RCR")
                .pattern("IPI")
                .save(consumer);
        shaped(OCBlocks.TRANSPOSER, 4, OCItems.INVENTORY_CONTROLLER_UPGRADE)
                .define('I', IRON)
                .define('V', OCItems.INVENTORY_CONTROLLER_UPGRADE)
                .define('H', Items.HOPPER)
                .define('B', Items.BUCKET)
                .define('T', OCItems.TANK_CONTROLLER_UPGRADE)
                .pattern("IVI")
                .pattern("HBH")
                .pattern("ITI")
                .save(consumer);
        shaped(OCBlocks.ASSEMBLER, 1, OCItems.MICROCHIP_1)
                .define('I', IRON)
                .define('C', Items.CRAFTING_TABLE)
                .define('S', PISTON)
                .define('M', OCItems.MICROCHIP_1)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("ICI")
                .pattern("SMS")
                .pattern("IPI")
                .save(consumer);
        shaped(OCBlocks.CHARGER, 1, OCBlocks.CAPACITOR)
                .define('I', IRON)
                .define('G', GOLD)
                .define('C', OCBlocks.CAPACITOR)
                .define('M', OCItems.MICROCHIP_1)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("IGI")
                .pattern("CMC")
                .pattern("IPI")
                .save(consumer);
        shaped(OCBlocks.WAYPOINT, 1, OCItems.INTERWEB)
                .define('I', IRON)
                .define('M', OCItems.MICROCHIP_0)
                .define('T', OCItems.TRANSISTOR)
                .define('W', OCItems.INTERWEB)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("IMI")
                .pattern("TWT")
                .pattern("IPI")
                .save(consumer);
    }

    private void computerCase(Consumer<FinishedRecipe> consumer, ItemLike result, Ingredient metal, ItemLike chip) {
        shaped(result, 1, chip)
                .define('I', metal)
                .define('M', chip)
                .define('B', Items.IRON_BARS)
                .define('C', CHEST)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("IMI")
                .pattern("BCB")
                .pattern("IPI")
                .save(consumer);
    }

    /** Recipes that do more than make an item: the Lua BIOS, loot disks, and those working on what's in the grid. */
    private void registerSpecialRecipes(Consumer<FinishedRecipe> consumer) {
        shapeless(OCItems.EEPROM, 1, OCItems.DATA_PAD)
                .requires(OCItems.EEPROM)
                .requires(OCItems.DATA_PAD)
                .save(as(consumer, OCRecipes.LUA_BIOS.get()), Constants.resource("lua_bios"));
        lootDisk(consumer, "openos", OCItems.DATA_PAD);
        lootDisk(consumer, "oppm", OCItems.INTERWEB);

        special(consumer, OCRecipes.NAVIGATION_UPGRADE_MAP.get(), "navigation_upgrade_map");
        special(consumer, OCRecipes.EEPROM_SWAP.get(), "eeprom_swap");
        special(consumer, OCRecipes.EEPROM_COPY.get(), "eeprom_copy");
        special(consumer, OCRecipes.LOOT_DISK_CYCLING.get(), "loot_disk_cycling");
        special(consumer, OCRecipes.FLOPPY_DYE.get(), "floppy_dye");
        special(consumer, OCRecipes.HOVER_BOOTS_DYE.get(), "hover_boots_dye");
        special(consumer, OCRecipes.PRINT_UPGRADE.get(), "print_upgrade");
        special(consumer, OCRecipes.FORMAT.get(), "format");
        special(consumer, OCRecipes.LINKED_CARD_PAIR.get(), "linked_card_pair");
        special(consumer, OCRecipes.FACADE.get(), "facade");
    }

    private void cables(Consumer<FinishedRecipe> consumer, DyeColor color, Ingredient center, String name) {
        CompoundTag tag = OCBlocks.CABLE.get().stack(color).getTag();
        shaped(OCBlocks.CABLE, 8, OCBlocks.CABLE)
                .define('C', OCBlocks.CABLE)
                .define('X', center)
                .pattern("CCC")
                .pattern("CXC")
                .pattern("CCC")
                .save(tag == null ? consumer : as(consumer, RecipeSerializer.SHAPED_RECIPE, tag),
                        Constants.resource(name));
    }

    private void lootDisk(Consumer<FinishedRecipe> consumer, String disk, ItemLike item) {
        CompoundTag tag = new CompoundTag();
        tag.putString(LootDisks.TAG_LOOT_FACTORY, Constants.resource(disk).toString());
        shapeless(OCItems.FLOPPY_DISK, 1, item)
                .requires(OCItems.FLOPPY_DISK)
                .requires(item)
                .save(as(consumer, OCRecipes.LOOT_DISK.get(), tag), Constants.resource("loot_disk_" + disk));
    }

    private void special(Consumer<FinishedRecipe> consumer, RecipeSerializer<? extends CraftingRecipe> serializer,
                         String name) {
        SpecialRecipeBuilder.special(serializer).save(consumer, Constants.resource(name).toString());
    }

    @Override
    public String getName() {
        return "OpenComputers: Overclocked crafting recipes";
    }
}
