package io.pengudev.opencomputers.datagen;

import io.pengudev.opencomputers.common.registry.OCRegistration;
import io.pengudev.opencomputers.datagen.handlers.LangHandler;
import io.pengudev.opencomputers.datagen.handlers.TagsHandler;

import com.tterrag.registrate.providers.ProviderType;

public class OCDatagen {

    public static void init() {
        OCRegistration.REGISTRATE.addDataGenerator(ProviderType.ITEM_TAGS, TagsHandler::initItem);
        OCRegistration.REGISTRATE.addDataGenerator(ProviderType.BLOCK_TAGS, TagsHandler::initBlock);
        OCRegistration.REGISTRATE.addDataGenerator(ProviderType.LANG, LangHandler::init);
        OCRegistration.REGISTRATE.addDataGenerator(ProviderType.RECIPE,
                prov -> net.minecraft.data.recipes.SpecialRecipeBuilder
                        .special(io.pengudev.opencomputers.common.registry.OCRecipes.NAVIGATION_UPGRADE_MAP.get())
                        .save(prov, io.pengudev.opencomputers.Constants.resource("navigation_upgrade_map").toString()));
    }
}
