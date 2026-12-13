package io.pengudev.opencomputers.datagen;

import io.pengudev.opencomputers.common.registry.OCRegistration;
import io.pengudev.opencomputers.datagen.handlers.LangHandler;
import io.pengudev.opencomputers.datagen.handlers.TagsHandler;

import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraftforge.eventbus.api.IEventBus;

import com.tterrag.registrate.providers.ProviderType;

public class OCDatagen {

    public static void init(IEventBus bus) {
        OCRegistration.REGISTRATE.addDataGenerator(ProviderType.ITEM_TAGS, TagsHandler::initItem);
        OCRegistration.REGISTRATE.addDataGenerator(ProviderType.BLOCK_TAGS, TagsHandler::initBlock);
        OCRegistration.REGISTRATE.addDataGenerator(ProviderType.LANG, LangHandler::init);
        OCRegistration.REGISTRATE.addDataGenerator(ProviderType.LOOT,
                prov -> prov.addLootAction(LootContextParamSets.CHEST, LootDiskData::lootTables));
        bus.addListener(DatapackData::gatherData);
    }
}
