package io.pengudev.opencomputers.datagen;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.loot.AddTableLootModifier;
import io.pengudev.opencomputers.common.loot.LootDisk;
import io.pengudev.opencomputers.common.loot.SetLootDiskFunction;
import io.pengudev.opencomputers.common.registry.OCItems;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.data.PackOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.AnyOfCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraftforge.common.data.DatapackBuiltinEntriesProvider;
import net.minecraftforge.common.data.GlobalLootModifierProvider;
import net.minecraftforge.common.loot.LootTableIdCondition;
import net.minecraftforge.data.event.GatherDataEvent;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

/**
 * The mod's own loot disks: their registry entries, names, and the loot table and modifier that put
 * them in the chests, a dungeon, desert pyramid, jungle temple or stronghold library chest. Their
 * files are zipped from {@code src/main/lootdisks} by the build.
 */
public final class LootDiskData {

    /** The chance that one of those chests has a loot disk. */
    private static final float CHANCE = 0.25f;

    public static final ResourceLocation TABLE = Constants.resource("chests/loot_disks");

    private static final List<ResourceLocation> CHESTS = List.of(
            new ResourceLocation("chests/simple_dungeon"),
            new ResourceLocation("chests/desert_pyramid"),
            new ResourceLocation("chests/jungle_temple"),
            new ResourceLocation("chests/stronghold_library"));

    private record Disk(String id, String name, DyeColor color, int weight) {

        String nameKey() {
            return "item." + Constants.MOD_ID + ".floppy_disk." + id;
        }
    }

    private static final List<Disk> DISKS = List.of(
            // General purpose.
            new Disk("network", "Network (Network Stack)", DyeColor.LIME, 1),
            new Disk("plan9k", "Plan9k (Operating System)", DyeColor.RED, 1),
            new Disk("irc", "OpenIRC (IRC Client)", DyeColor.LIGHT_BLUE, 1),
            new Disk("openloader", "OpenLoader (Boot Loader)", DyeColor.MAGENTA, 1),
            new Disk("openos", "OpenOS (Operating System)", DyeColor.GREEN, 0),
            new Disk("oppm", "OPPM (Package Manager)", DyeColor.CYAN, 0),
            // Robot utilities.
            new Disk("builder", "Builder", DyeColor.YELLOW, 1),
            new Disk("dig", "Digger", DyeColor.BROWN, 2),
            new Disk("maze", "Mazer", DyeColor.ORANGE, 1),
            // Drivers for components.
            new Disk("data", "Data Card Software", DyeColor.PINK, 0),
            new Disk("generator", "Generator Upgrade Software", DyeColor.PURPLE, 0));

    private LootDiskData() {}

    public static void names(BiConsumer<String, String> lang) {
        DISKS.forEach(disk -> lang.accept(disk.nameKey(), disk.name()));
    }

    public static void lootTables(BiConsumer<ResourceLocation, LootTable.Builder> tables) {
        LootPool.Builder pool = LootPool.lootPool().setRolls(ConstantValue.exactly(1));
        for (Disk disk : DISKS) {
            if (disk.weight() > 0) {
                pool.add(LootItem.lootTableItem(OCItems.FLOPPY_DISK.get())
                        .setWeight(disk.weight())
                        .apply(SetLootDiskFunction.setLootDisk(Constants.resource(disk.id()))));
            }
        }
        tables.accept(TABLE, LootTable.lootTable().withPool(pool));
    }

    public static void gatherData(GatherDataEvent e) {
        PackOutput output = e.getGenerator().getPackOutput();
        CompletableFuture<HolderLookup.Provider> lookup = e.getLookupProvider();
        e.getGenerator().addProvider(e.includeServer(), new DatapackBuiltinEntriesProvider(output, lookup,
                new RegistrySetBuilder().add(LootDisk.REGISTRY, context -> DISKS.forEach(disk -> context.register(
                        ResourceKey.create(LootDisk.REGISTRY, Constants.resource(disk.id())),
                        new LootDisk(Component.translatableWithFallback(disk.nameKey(), disk.name()), disk.color(),
                                Optional.empty())))),
                Set.of(Constants.MOD_ID)));
        e.getGenerator().addProvider(e.includeServer(), new GlobalLootModifierProvider(output, Constants.MOD_ID) {

            @Override
            protected void start() {
                AnyOfCondition.Builder chests = AnyOfCondition.anyOf();
                CHESTS.forEach(chest -> chests.or(LootTableIdCondition.builder(chest)));
                add("loot_disks", new AddTableLootModifier(new LootItemCondition[] {
                        chests.build(), LootItemRandomChanceCondition.randomChance(CHANCE).build() }, TABLE));
            }
        });
    }
}
