package io.pengudev.opencomputers.datagen.recipe;

import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.common.registry.OCRecipes;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.api.data.chemical.material.MarkerMaterials;
import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.GTRecipeSerializer;
import com.gregtechceu.gtceu.common.data.GTBlocks;
import com.gregtechceu.gtceu.common.data.GTItems;
import com.gregtechceu.gtceu.common.data.GTMachines;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.gregtechceu.gtceu.data.recipe.CustomTags;
import com.gregtechceu.gtceu.data.recipe.builder.GTRecipeBuilder;

import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.common.Tags;
import net.minecraftforge.registries.ForgeRegistries;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.function.Consumer;

import static io.pengudev.opencomputers.datagen.recipe.OpenComputersRecipeProvider.as;
import static io.pengudev.opencomputers.datagen.recipe.OpenComputersRecipeProvider.shaped;
import static io.pengudev.opencomputers.datagen.recipe.RecipeIngredients.*;

/**
 * The GregTech recipe set: on top of hard mode, with GregTech CEu Modern's parts, crafting tools and assembler.
 */
final class GregTechRecipes {

    private static final TagKey<Item> SCREWDRIVER = CustomTags.CRAFTING_SCREWDRIVERS;
    private static final TagKey<Item> WRENCH = CustomTags.CRAFTING_WRENCHES;
    private static final TagKey<Item> WIRE_CUTTER = CustomTags.CRAFTING_WIRE_CUTTERS;

    private GregTechRecipes() {}

    static void register(Consumer<FinishedRecipe> consumer) {
        materials(consumer);
        components(consumer);
        cards(consumer);
        upgrades(consumer);
        blocks(consumer);
        tools(consumer);
    }

    private static TagKey<Item> tag(TagPrefix prefix, Material material) {
        return Objects.requireNonNull(ChemicalHelper.getTag(prefix, material), () -> prefix + " " + material);
    }

    private static TagKey<Item> screw(Material material) {
        return tag(TagPrefix.screw, material);
    }

    private static TagKey<Item> plate(Material material) {
        return tag(TagPrefix.plate, material);
    }

    private static ItemLike machine(com.gregtechceu.gtceu.api.machine.MachineDefinition[] tiers, int tier) {
        return tiers[tier].getItem();
    }

    // ----------------------------------------------------------------------- //

    private static void tools(Consumer<FinishedRecipe> consumer) {
        saveRecipe(consumer, baseAssemblerRecipe(OCItems.POCKET_GENERATOR, 1, GTValues.VA[GTValues.HV], 500)
                .inputItems(Items.BLAST_FURNACE)
                .inputItems(TagPrefix.plate, GTMaterials.BlackSteel, 4)
                .inputItems(TagPrefix.screw, GTMaterials.Titanium, 2)
                .inputItems(OCItems.MICROCHIP_1, 2)
                .inputItems(OCItems.TRANSISTOR, 4)
                .inputFluids(GTMaterials.SolderingAlloy.getFluid(144)));
    }

    private static void materials(Consumer<FinishedRecipe> consumer) {
        saveRecipe(consumer, baseAssemblerRecipe(OCItems.TRANSISTOR, 6, GTValues.VH[GTValues.LV], 500)
                .inputItems(TagPrefix.dust, GTMaterials.Redstone, 1)
                .inputItems(TagPrefix.rod, GTMaterials.Iron, 3));
        saveRecipe(consumer, baseAssemblerRecipe(OCItems.MICROCHIP_0, 4, 25, 480)
                .inputItems(CustomTags.LV_CIRCUITS, 1)
                .inputItems(OCItems.TRANSISTOR, 4));
        saveRecipe(consumer, baseAssemblerRecipe(OCItems.MICROCHIP_1, 4, 25, 640)
                .inputItems(CustomTags.HV_CIRCUITS, 1)
                .inputItems(OCItems.TRANSISTOR, 8));
        saveRecipe(consumer, baseAssemblerRecipe(OCItems.MICROCHIP_2, 4, 25, 800)
                .inputItems(CustomTags.EV_CIRCUITS, 1)
                .inputItems(OCItems.TRANSISTOR, 16));
        saveRecipe(consumer, baseAssemblerRecipe(OCItems.ALU, 1, 24, 500)
                .inputItems(Items.COMPARATOR, 3)
                .inputItems(OCItems.MICROCHIP_0, 1));
        saveRecipe(consumer, baseAssemblerRecipe(OCItems.CONTROL_UNIT, 3, GTValues.VA[GTValues.LV], 750)
                .inputItems(CustomTags.IV_CIRCUITS, 1)
                .inputItems(OCItems.TRANSISTOR, 6));

        shaped(OCItems.PRINTED_CIRCUIT_BOARD, 1, OCItems.CIRCUIT_BOARD)
                .define('G', tag(TagPrefix.dustTiny, GTMaterials.Gold))
                .define('A', GTMaterials.SulfuricAcid.getBucket())
                .define('B', OCItems.CIRCUIT_BOARD)
                .pattern("GA")
                .pattern("BG")
                .save(consumer);
        shaped(OCItems.CARD_BASE, 1, OCItems.PRINTED_CIRCUIT_BOARD)
                .define('R', tag(TagPrefix.rod, GTMaterials.Iron))
                .define('M', OCItems.MICROCHIP_1)
                .define('T', OCItems.TRANSISTOR)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .define('S', SCREWDRIVER)
                .define('G', GOLD_NUGGET)
                .pattern("RMT")
                .pattern("RPP")
                .pattern("SGG")
                .save(consumer);
        shaped(OCItems.CUTTING_WIRE, 1, STICK)
                .define('S', STICK)
                .define('T', tag(TagPrefix.ingot, GTMaterials.Tin))
                .define('W', WIRE_CUTTER)
                .pattern("STS")
                .pattern(" W ")
                .save(consumer);
        shaped(OCItems.DISK, 1, plate(GTMaterials.Aluminium))
                .define('P', plate(GTMaterials.Aluminium))
                .pattern(" P ")
                .pattern("P P")
                .pattern(" P ")
                .save(consumer);
    }

    private static void components(Consumer<FinishedRecipe> consumer) {
        TagKey<Item> aluminium = screw(GTMaterials.Aluminium);
        shaped(OCItems.CPU0, 1, OCItems.CONTROL_UNIT)
                .define('M', OCItems.MICROCHIP_1)
                .define('A', OCItems.ALU)
                .define('P', plate(GTMaterials.Aluminium))
                .define('C', OCItems.CONTROL_UNIT)
                .define('S', aluminium)
                .define('D', SCREWDRIVER)
                .pattern("MAM")
                .pattern("PCP")
                .pattern("SDS")
                .save(consumer);
        cpu(consumer, OCItems.CPU1, OCItems.MICROCHIP_1, plate(GTMaterials.StainlessSteel), OCItems.MEMORY_2,
                OCItems.CPU0);
        cpu(consumer, OCItems.CPU2, OCItems.MICROCHIP_2, plate(GTMaterials.Titanium), OCItems.MEMORY_4,
                OCItems.CPU1);

        saveRecipe(consumer, baseAssemblerRecipe(OCItems.MEMORY_0, 1, GTValues.VA[GTValues.LV], 250)
                .inputItems(OCItems.MICROCHIP_0, 3)
                .inputItems(OCItems.PRINTED_CIRCUIT_BOARD, 3));
        shaped(OCItems.MEMORY_1, 1, OCItems.MEMORY_0)
                .define('M', OCItems.MICROCHIP_0)
                .define('R', OCItems.MEMORY_0)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .define('W', WRENCH)
                .pattern("MMM")
                .pattern("RPR")
                .pattern(" W ")
                .save(consumer);
        memory(consumer, OCItems.MEMORY_2, OCItems.MICROCHIP_1, OCItems.MEMORY_1, CustomTags.IV_CIRCUITS);
        memory(consumer, OCItems.MEMORY_3, OCItems.MICROCHIP_1, OCItems.MEMORY_2, CustomTags.IV_CIRCUITS);
        memory(consumer, OCItems.MEMORY_4, OCItems.MICROCHIP_2, OCItems.MEMORY_3, CustomTags.ZPM_CIRCUITS);
        memory(consumer, OCItems.MEMORY_5, OCItems.MICROCHIP_2, OCItems.MEMORY_4, CustomTags.ZPM_CIRCUITS);

        shaped(OCItems.FLOPPY_DISK, 1, OCItems.DISK)
                .define('S', aluminium)
                .define('L', Items.LEVER)
                .define('P', plate(GTMaterials.Aluminium))
                .define('D', OCItems.DISK)
                .define('X', SCREWDRIVER)
                .pattern("SLS")
                .pattern("PDP")
                .pattern("SXS")
                .save(consumer);
        shaped(OCItems.HARD_DISK_DRIVE_0, 1, OCItems.DISK)
                .define('R', OCItems.MEMORY_0)
                .define('D', OCItems.DISK)
                .define('S', aluminium)
                .define('X', SCREWDRIVER)
                .define('M', OCItems.MICROCHIP_1)
                .pattern("RDR")
                .pattern("RDR")
                .pattern("SXM")
                .save(consumer);
        hardDiskDrive(consumer, OCItems.HARD_DISK_DRIVE_1, OCItems.HARD_DISK_DRIVE_0, OCItems.MICROCHIP_1,
                screw(GTMaterials.Titanium));
        hardDiskDrive(consumer, OCItems.HARD_DISK_DRIVE_2, OCItems.HARD_DISK_DRIVE_1, OCItems.MICROCHIP_2,
                screw(GTMaterials.TungstenSteel));

        server(consumer, OCItems.SERVER_0, OCItems.MICROCHIP_0, OCItems.MEMORY_3, OCItems.MICROCHIP_1, OCBlocks.CASE_0);
        server(consumer, OCItems.SERVER_1, OCItems.MICROCHIP_1, OCItems.MEMORY_4, OCItems.MICROCHIP_2, OCBlocks.CASE_1);
        server(consumer, OCItems.SERVER_2, OCItems.MICROCHIP_2, OCItems.MEMORY_5, OCItems.MICROCHIP_2, OCBlocks.CASE_2);
        shaped(OCItems.ANALYZER, 1, GTItems.PORTABLE_SCANNER)
                .define('T', OCItems.TRANSISTOR)
                .define('R', Items.REDSTONE_TORCH)
                .define('M', OCItems.MICROCHIP_1)
                .define('P', GTItems.PORTABLE_SCANNER)
                .define('S', aluminium)
                .define('X', SCREWDRIVER)
                .pattern("TRT")
                .pattern("MPM")
                .pattern("SXS")
                .save(consumer);
    }

    private static void cpu(Consumer<FinishedRecipe> consumer, ItemLike result, ItemLike chip, TagKey<Item> plate,
                            ItemLike memory, ItemLike below) {
        shaped(result, 1, below)
                .define('M', chip)
                .define('P', plate)
                .define('R', memory)
                .define('C', below)
                .define('X', SCREWDRIVER)
                .pattern("MPM")
                .pattern("RCR")
                .pattern("MXM")
                .save(consumer);
    }

    private static void memory(Consumer<FinishedRecipe> consumer, ItemLike result, ItemLike chip, ItemLike below,
                               TagKey<Item> circuit) {
        shaped(result, 1, below)
                .define('M', chip)
                .define('R', below)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .define('C', circuit)
                .define('W', WRENCH)
                .pattern("MMM")
                .pattern("RPR")
                .pattern("CWC")
                .save(consumer);
    }

    private static void hardDiskDrive(Consumer<FinishedRecipe> consumer, ItemLike result, ItemLike below,
                                      ItemLike chip, TagKey<Item> screw) {
        shaped(result, 1, below)
                .define('H', below)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .define('M', chip)
                .define('S', screw)
                .define('X', SCREWDRIVER)
                .pattern("HPH")
                .pattern("MSM")
                .pattern("SXS")
                .save(consumer);
    }

    private static void server(Consumer<FinishedRecipe> consumer, ItemLike result, ItemLike topChip, ItemLike memory,
                               ItemLike sideChip, ItemLike computerCase) {
        shaped(result, 1, computerCase)
                .define('T', topChip)
                .define('R', memory)
                .define('S', sideChip)
                .define('C', computerCase)
                .define('X', SCREWDRIVER)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .define('W', WRENCH)
                .pattern("TRT")
                .pattern("SCS")
                .pattern("XPW")
                .save(consumer);
    }

    private static void cards(Consumer<FinishedRecipe> consumer) {
        TagKey<Item> stainless = screw(GTMaterials.StainlessSteel);
        card(consumer, OCItems.REDSTONE_CARD_0, stainless, OCItems.MICROCHIP_1,
                Ingredient.of(Items.COMPARATOR), Ingredient.of(Items.REPEATER), OCItems.CARD_BASE);
        card(consumer, OCItems.NETWORK_CARD, stainless, OCItems.MICROCHIP_1,
                Ingredient.of(OCBlocks.CABLE), Ingredient.of(OCBlocks.CABLE), OCItems.CARD_BASE);
        card(consumer, OCItems.WIRELESS_NETWORK_CARD_0, screw(GTMaterials.Aluminium), OCItems.MICROCHIP_1,
                Ingredient.of(Items.REDSTONE_TORCH), Ingredient.of(Items.REDSTONE_TORCH), OCItems.NETWORK_CARD);
        card(consumer, OCItems.WIRELESS_NETWORK_CARD_1, screw(GTMaterials.Titanium), OCItems.MICROCHIP_2,
                Ingredient.of(ENDER_PEARL), Ingredient.of(ENDER_PEARL), OCItems.NETWORK_CARD);
    }

    private static void card(Consumer<FinishedRecipe> consumer, ItemLike result, TagKey<Item> screw, ItemLike chip,
                             Ingredient left, Ingredient right, ItemLike base) {
        shaped(result, 1, base)
                .define('S', screw)
                .define('M', chip)
                .define('L', left)
                .define('B', base)
                .define('R', right)
                .define('X', SCREWDRIVER)
                .pattern("SMS")
                .pattern("LBR")
                .pattern("SXS")
                .save(consumer);
    }

    private static void upgrades(Consumer<FinishedRecipe> consumer) {
        TagKey<Item> stainless = screw(GTMaterials.StainlessSteel);
        upgrade(consumer, OCItems.CRAFTING_UPGRADE, stainless, Ingredient.of(GTBlocks.MACHINE_CASING_LV));
        upgrade(consumer, OCItems.GENERATOR_UPGRADE, stainless,
                Ingredient.of(machine(GTMachines.COMBUSTION, GTValues.LV)));
        shaped(OCItems.NAVIGATION_UPGRADE, 1, Items.FILLED_MAP)
                .define('C', GTBlocks.MACHINE_CASING_MV)
                .define('O', Items.COMPASS)
                .define('S', stainless)
                .define('M', OCItems.MICROCHIP_2)
                .define('F', Items.FILLED_MAP)
                .define('W', waterBottle())
                .define('X', SCREWDRIVER)
                .pattern("COS")
                .pattern("MFM")
                .pattern("SWX")
                .save(as(consumer, OCRecipes.NAVIGATION_UPGRADE.get()));
        shaped(OCItems.SIGN_UPGRADE, 1, OCItems.MICROCHIP_0)
                .define('S', screw(GTMaterials.Aluminium))
                .define('D', Tags.Items.DYES_BLACK)
                .define('M', OCItems.MICROCHIP_0)
                .define('T', STICK)
                .define('X', SCREWDRIVER)
                .pattern("SDS")
                .pattern("MTM")
                .pattern("SXS")
                .save(consumer);
        shaped(OCItems.SOLAR_GENERATOR_UPGRADE, 1, GTItems.COVER_SOLAR_PANEL)
                .define('S', screw(GTMaterials.Titanium))
                .define('M', OCItems.MICROCHIP_2)
                .define('P', GTItems.COVER_SOLAR_PANEL)
                .define('X', SCREWDRIVER)
                .pattern("S S")
                .pattern("MPM")
                .pattern("SXS")
                .save(consumer);
    }

    private static void upgrade(Consumer<FinishedRecipe> consumer, ItemLike result, TagKey<Item> screw,
                                Ingredient part) {
        shaped(result, 1, OCItems.MICROCHIP_1)
                .define('S', screw)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .define('M', OCItems.MICROCHIP_1)
                .define('C', part)
                .define('X', SCREWDRIVER)
                .pattern("SPS")
                .pattern("MCM")
                .pattern("SXS")
                .save(consumer);
    }

    private static void blocks(Consumer<FinishedRecipe> consumer) {
        ItemLike lvCasing = GTBlocks.MACHINE_CASING_LV;
        ItemLike mvCasing = GTBlocks.MACHINE_CASING_MV;
        ItemLike hvCasing = GTBlocks.MACHINE_CASING_HV;
        TagKey<Item> aluminium = plate(GTMaterials.Aluminium);

        saveRecipe(consumer, baseAssemblerRecipe(OCBlocks.CABLE, 8, GTValues.VA[GTValues.LV], 64)
                .inputItems(TagPrefix.wireGtSingle, GTMaterials.Copper, 8)
                .inputItems(TagPrefix.dust, GTMaterials.Emerald, 1));
        saveRecipe(consumer, baseAssemblerRecipe(OCBlocks.KEYBOARD, 1, GTValues.VA[GTValues.MV], 200)
                .inputItems(OCItems.BUTTON_GROUP, 4)
                .inputItems(OCItems.NUM_PAD, 1)
                .inputItems(OCItems.ARROW_KEYS, 1)
                .inputItems(CustomTags.LV_CIRCUITS)
                .inputItems(TagPrefix.plate, GTMaterials.Aluminium, 2));
        shaped(OCBlocks.ADAPTER, 1, OCBlocks.CABLE)
                .define('C', OCBlocks.CABLE)
                .define('M', OCItems.MICROCHIP_0)
                .define('H', lvCasing)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .define('W', WRENCH)
                .pattern("CMC")
                .pattern(" H ")
                .pattern("PCW")
                .save(consumer);
        shaped(OCBlocks.CAPACITOR, 1, OCItems.TRANSISTOR)
                .define('B', CustomTags.MV_BATTERIES)
                .define('H', lvCasing)
                .define('T', OCItems.TRANSISTOR)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .define('W', WRENCH)
                .pattern(" B ")
                .pattern("HTH")
                .pattern("PWP")
                .save(consumer);
        shaped(OCBlocks.CHARGER, 1, OCBlocks.CAPACITOR)
                .define('S', plate(GTMaterials.StainlessSteel))
                .define('C', machine(GTMachines.CHARGER_4, GTValues.HV))
                .define('H', hvCasing)
                .define('M', OCItems.MICROCHIP_2)
                .define('W', WRENCH)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern(" S ")
                .pattern("CHC")
                .pattern("MWP")
                .save(consumer);
        computerCase(consumer, OCBlocks.CASE_0, screw(GTMaterials.Aluminium), GTItems.ELECTRIC_MOTOR_LV,
                Ingredient.of(lvCasing), OCItems.MICROCHIP_0);
        computerCase(consumer, OCBlocks.CASE_1, screw(GTMaterials.StainlessSteel), GTItems.ELECTRIC_MOTOR_MV,
                Ingredient.of(OCBlocks.CASE_0), OCItems.MICROCHIP_1);
        computerCase(consumer, OCBlocks.CASE_2, screw(GTMaterials.Titanium), GTItems.ELECTRIC_MOTOR_HV,
                Ingredient.of(OCBlocks.CASE_1), OCItems.MICROCHIP_2);
        shaped(OCBlocks.DISK_DRIVE, 1, OCItems.MICROCHIP_1)
                .define('M', OCItems.MICROCHIP_1)
                .define('P', GTItems.ELECTRIC_PISTON_LV)
                .define('H', lvCasing)
                .define('L', tag(TagPrefix.lens, MarkerMaterials.Color.White))
                .define('W', WRENCH)
                .pattern(" M ")
                .pattern("PHL")
                .pattern("MWM")
                .save(consumer);
        shaped(OCBlocks.POWER_ACCEPTOR, 1, OCItems.MICROCHIP_1)
                .define('M', OCItems.MICROCHIP_1)
                .define('A', aluminium)
                .define('T', machine(GTMachines.TRANSFORMER, GTValues.MV))
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .define('W', WRENCH)
                .pattern(" M ")
                .pattern("ATA")
                .pattern("PWP")
                .save(consumer);
        shaped(OCBlocks.POWER_DISTRIBUTOR, 1, OCItems.PRINTED_CIRCUIT_BOARD)
                .define('A', aluminium)
                .define('B', CustomTags.MV_BATTERIES)
                .define('H', mvCasing)
                .define('C', CustomTags.LuV_CIRCUITS)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .define('W', WRENCH)
                .pattern(" A ")
                .pattern("BHC")
                .pattern("PAW")
                .save(consumer);
        shaped(OCBlocks.RACK, 1, OCItems.WIRELESS_NETWORK_CARD_1)
                .define('X', SCREWDRIVER)
                .define('N', OCItems.WIRELESS_NETWORK_CARD_1)
                .define('W', WRENCH)
                .define('M', GTItems.ELECTRIC_MOTOR_HV)
                .define('C', CHEST)
                .define('R', OCBlocks.RELAY)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .define('D', OCBlocks.POWER_DISTRIBUTOR)
                .pattern("XNW")
                .pattern("MCM")
                .pattern("RPD")
                .save(consumer);
        shaped(OCBlocks.REDSTONE_IO, 1, OCItems.REDSTONE_CARD_0)
                .define('R', plate(GTMaterials.Redstone))
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .define('A', GTItems.COVER_ACTIVITY_DETECTOR)
                .define('H', mvCasing)
                .define('C', OCItems.REDSTONE_CARD_0)
                .define('M', OCItems.MICROCHIP_1)
                .pattern("RPR")
                .pattern("AHC")
                .pattern("MPM")
                .save(consumer);
        shaped(OCBlocks.RELAY, 1, OCItems.NETWORK_CARD)
                .define('N', OCItems.NETWORK_CARD)
                .define('C', OCBlocks.CABLE)
                .define('H', mvCasing)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .define('W', WRENCH)
                .pattern(" N ")
                .pattern("CHC")
                .pattern("PWP")
                .save(consumer);
        shaped(OCBlocks.SCREEN_0, 1, OCItems.TRANSISTOR)
                .define('A', aluminium)
                .define('W', WRENCH)
                .define('R', REDSTONE)
                .define('T', OCItems.TRANSISTOR)
                .define('G', GLASS_PANE)
                .define('X', SCREWDRIVER)
                .pattern("AAW")
                .pattern("RTG")
                .pattern("AAX")
                .save(consumer);
        shaped(OCBlocks.SCREEN_1, 1, OCBlocks.SCREEN_0)
                .define('P', plate(GTMaterials.StainlessSteel))
                .define('S', screw(GTMaterials.StainlessSteel))
                .define('W', WRENCH)
                .define('M', OCItems.MICROCHIP_1)
                .define('O', OCBlocks.SCREEN_0)
                .define('C', GTItems.COVER_SCREEN)
                .define('X', SCREWDRIVER)
                .pattern("PSW")
                .pattern("MOC")
                .pattern("PSX")
                .save(consumer);
        shaped(OCBlocks.SCREEN_2, 1, OCBlocks.SCREEN_1)
                .define('T', plate(GTMaterials.Titanium))
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .define('W', WRENCH)
                .define('M', OCItems.MICROCHIP_2)
                .define('O', OCBlocks.SCREEN_1)
                .define('X', SCREWDRIVER)
                .pattern("TPW")
                .pattern("MOM")
                .pattern("TPX")
                .save(consumer);
    }

    private static void computerCase(Consumer<FinishedRecipe> consumer, ItemLike result, TagKey<Item> screw,
                                     ItemLike motor, Ingredient middle, ItemLike chip) {
        shaped(result, 1, chip)
                .define('S', screw)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .define('W', WRENCH)
                .define('V', motor)
                .define('C', middle)
                .define('M', chip)
                .define('X', SCREWDRIVER)
                .pattern("SPW")
                .pattern("VCV")
                .pattern("SMX")
                .save(consumer);
    }

    private static ResourceLocation id(ItemLike itemLike) {
        return Objects.requireNonNull(ForgeRegistries.ITEMS.getKey(itemLike.asItem()));
    }

    private static GTRecipeBuilder baseAssemblerRecipe(ItemLike result, int count, long euPerTick,
                                                       int ticks) {
        ResourceLocation id = id(result);
        return GTRecipeBuilder.of(id, GTRecipeTypes.ASSEMBLER_RECIPES)
                .outputItems(new ItemStack(result, count))
                .EUt(euPerTick)
                .duration(ticks);
    }

    private static void saveRecipe(Consumer<FinishedRecipe> consumer, GTRecipeBuilder recipe) {
        consumer.accept(new MachineRecipe(recipe.id, recipe.buildRawRecipe()));
    }

    private record MachineRecipe(ResourceLocation id, GTRecipe recipe) implements FinishedRecipe {

        private static final RegistryAccess REGISTRIES = RegistryAccess
                .fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

        @Override
        public void serializeRecipeData(JsonObject json) {
            JsonObject serialized = GTRecipeSerializer.CODEC
                    .encodeStart(RegistryOps.create(JsonOps.INSTANCE, REGISTRIES), recipe)
                    .getOrThrow(false, error -> {
                        throw new IllegalStateException("Can't write recipe " + id + ": " + error);
                    }).getAsJsonObject();
            serialized.entrySet().forEach(entry -> json.add(entry.getKey(), entry.getValue()));
        }

        @Override
        public ResourceLocation getId() {
            return id;
        }

        @Override
        public RecipeSerializer<?> getType() {
            return GTRecipeSerializer.SERIALIZER;
        }

        @Override
        public @Nullable JsonObject serializeAdvancement() {
            return null;
        }

        @Override
        public @Nullable ResourceLocation getAdvancementId() {
            return null;
        }
    }
}
