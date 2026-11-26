package io.pengudev.opencomputers.datagen;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.registry.OCRecipes;
import io.pengudev.opencomputers.common.registry.OCRegistration;
import io.pengudev.opencomputers.datagen.handlers.LangHandler;
import io.pengudev.opencomputers.datagen.handlers.TagsHandler;

import net.minecraft.data.recipes.SpecialRecipeBuilder;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

import com.tterrag.registrate.providers.ProviderType;

public class OCDatagen {

    public static void init() {
        OCRegistration.REGISTRATE.addDataGenerator(ProviderType.ITEM_TAGS, TagsHandler::initItem);
        OCRegistration.REGISTRATE.addDataGenerator(ProviderType.BLOCK_TAGS, TagsHandler::initBlock);
        OCRegistration.REGISTRATE.addDataGenerator(ProviderType.LANG, LangHandler::init);
        OCRegistration.REGISTRATE.addDataGenerator(ProviderType.LOOT,
                prov -> prov.addLootAction(LootContextParamSets.CHEST, LootDiskData::lootTables));
        FMLJavaModLoadingContext.get().getModEventBus().addListener(LootDiskData::gatherData);
        OCRegistration.REGISTRATE.addDataGenerator(ProviderType.RECIPE, prov -> {
            SpecialRecipeBuilder
                    .special(OCRecipes.NAVIGATION_UPGRADE_MAP.get())
                    .save(prov, Constants.resource("navigation_upgrade_map").toString());
            SpecialRecipeBuilder
                    .special(OCRecipes.EEPROM_SWAP.get())
                    .save(prov, Constants.resource("eeprom_swap").toString());
            SpecialRecipeBuilder
                    .special(OCRecipes.EEPROM_COPY.get())
                    .save(prov, Constants.resource("eeprom_copy").toString());
            SpecialRecipeBuilder
                    .special(OCRecipes.LOOT_DISK_CYCLING.get())
                    .save(prov, Constants.resource("loot_disk_cycling").toString());
        });
    }
}
