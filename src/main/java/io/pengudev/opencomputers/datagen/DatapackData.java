package io.pengudev.opencomputers.datagen;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.loot.LootDisk;
import io.pengudev.opencomputers.datagen.recipe.CraftingRecipeProvider;
import io.pengudev.opencomputers.datagen.recipe.SmeltingRecipeProvider;

import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraftforge.common.data.DatapackBuiltinEntriesProvider;
import net.minecraftforge.data.event.GatherDataEvent;

import java.util.Set;

public final class DatapackData {

    private DatapackData() {}

    public static void gatherData(GatherDataEvent e) {
        PackOutput output = e.getGenerator().getPackOutput();
        DatapackBuiltinEntriesProvider entries = new DatapackBuiltinEntriesProvider(output, e.getLookupProvider(),
                new RegistrySetBuilder()
                        .add(LootDisk.REGISTRY, LootDiskData::bootstrap)
                        .add(Registries.DAMAGE_TYPE, NanomachinesData::bootstrap),
                Set.of(Constants.MOD_ID));
        e.getGenerator().addProvider(e.includeServer(), entries);
        e.getGenerator().addProvider(e.includeServer(),
                NanomachinesData.damageTags(output, entries.getRegistryProvider(), e.getExistingFileHelper()));
        e.getGenerator().addProvider(e.includeServer(), LootDiskData.lootModifiers(output));
        e.getGenerator().addProvider(e.includeServer(), new CraftingRecipeProvider(output));
        e.getGenerator().addProvider(e.includeServer(), new SmeltingRecipeProvider(output));
    }
}
