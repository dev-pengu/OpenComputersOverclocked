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
    }
}
