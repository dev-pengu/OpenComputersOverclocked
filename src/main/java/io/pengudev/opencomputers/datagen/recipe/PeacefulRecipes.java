package io.pengudev.opencomputers.datagen.recipe;

import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.common.registry.OCRecipes;

import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.Tags;

import java.util.function.Consumer;

import static io.pengudev.opencomputers.datagen.recipe.OpenComputersRecipeProvider.as;
import static io.pengudev.opencomputers.datagen.recipe.OpenComputersRecipeProvider.shaped;
import static io.pengudev.opencomputers.datagen.recipe.RecipeIngredients.*;

final class PeacefulRecipes {

    private PeacefulRecipes() {}

    static void register(Consumer<FinishedRecipe> consumer) {
        shaped(OCItems.REDSTONE_CARD_1, 1, OCItems.CARD_BASE)
                .define('R', REDSTONE_BLOCK)
                .define('M', OCItems.MICROCHIP_1)
                .define('D', DIAMOND)
                .define('C', OCItems.CARD_BASE)
                .pattern("RMD")
                .pattern(" C ")
                .save(consumer);
        shaped(OCItems.WIRELESS_NETWORK_CARD_1, 1, OCItems.CARD_BASE)
                .define('D', DIAMOND)
                .define('M', OCItems.MICROCHIP_1)
                .define('C', OCItems.CARD_BASE)
                .pattern("DM")
                .pattern(" C")
                .save(consumer);
        shaped(OCItems.LINKED_CARD, 2, OCItems.NETWORK_CARD)
                .define('D', DIAMOND)
                .define('L', OCItems.NETWORK_CARD)
                .define('W', OCItems.INTERWEB)
                .define('M', OCItems.MICROCHIP_2)
                .pattern("D D")
                .pattern("LWL")
                .pattern("M M")
                .save(as(consumer, OCRecipes.LINKED_CARD.get()));
        shaped(OCItems.ANGEL_UPGRADE, 1, OCItems.MICROCHIP_0)
                .define('I', IRON)
                .define('D', DIAMOND)
                .define('M', OCItems.MICROCHIP_0)
                .define('S', Items.STICKY_PISTON)
                .pattern("IDI")
                .pattern("MSM")
                .pattern("IDI")
                .save(consumer);
        shaped(OCItems.CHUNKLOADER_UPGRADE, 1, OCItems.MICROCHIP_2)
                .define('G', GOLD)
                .define('X', GLASS)
                .define('M', OCItems.MICROCHIP_2)
                .define('D', DIAMOND)
                .define('O', OBSIDIAN)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("GXG")
                .pattern("MDM")
                .pattern("OPO")
                .save(consumer);
        // Sticky pistons need slime.
        shaped(OCItems.SIGN_UPGRADE, 1, OCItems.MICROCHIP_0)
                .define('I', IRON)
                .define('D', Tags.Items.DYES_BLACK)
                .define('M', OCItems.MICROCHIP_0)
                .define('T', STICK)
                .define('S', PISTON)
                .pattern("IDI")
                .pattern("MTM")
                .pattern("ISI")
                .save(consumer);
        // Dispensers need a bow, so string.
        shaped(OCItems.TANK_UPGRADE, 1, OCItems.MICROCHIP_0)
                .define('W', PLANKS)
                .define('B', Items.IRON_BARS)
                .define('D', Items.DROPPER)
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
                .define('D', Items.DROPPER)
                .define('M', OCItems.MICROCHIP_1)
                .define('S', PISTON)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("GBG")
                .pattern("DMS")
                .pattern("GPG")
                .save(consumer);
        shaped(OCItems.INK_CARTRIDGE_EMPTY, 1, OCItems.PRINTED_CIRCUIT_BOARD)
                .define('I', IRON_NUGGET)
                .define('D', Items.DROPPER)
                .define('T', OCItems.TRANSISTOR)
                .define('B', Items.BUCKET)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("IDI")
                .pattern("TBT")
                .pattern("IPI")
                .save(consumer);
        shaped(OCItems.INTERWEB, 1, DIAMOND)
                .define('R', REDSTONE)
                .define('W', Items.CYAN_WOOL)
                .define('D', DIAMOND)
                .pattern("RWR")
                .pattern("WDW")
                .pattern("RWR")
                .save(consumer);
        shaped(OCBlocks.GEOLYZER, 1, OCItems.MICROCHIP_1)
                .define('G', GOLD)
                .define('C', Items.COMPASS)
                .define('D', DIAMOND)
                .define('M', OCItems.MICROCHIP_1)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .pattern("GCG")
                .pattern("DMD")
                .pattern("GPG")
                .save(consumer);
        shaped(OCBlocks.HOLOGRAM_1, 1, OCItems.MICROCHIP_2)
                .define('M', OCItems.MICROCHIP_2)
                .define('G', GLASS)
                .define('P', OCItems.PRINTED_CIRCUIT_BOARD)
                .define('D', DIAMOND_BLOCK)
                .define('O', OBSIDIAN)
                .define('X', GLOWSTONE_DUST)
                .pattern("MGM")
                .pattern("PDP")
                .pattern("OXO")
                .save(consumer);
    }
}
