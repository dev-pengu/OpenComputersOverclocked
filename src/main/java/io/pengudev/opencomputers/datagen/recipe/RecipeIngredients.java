package io.pengudev.opencomputers.datagen.recipe;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.crafting.PartialNBTIngredient;

final class RecipeIngredients {

    static final TagKey<Item> IRON = Tags.Items.INGOTS_IRON;
    static final TagKey<Item> GOLD = Tags.Items.INGOTS_GOLD;
    static final TagKey<Item> DIAMOND = Tags.Items.GEMS_DIAMOND;
    static final TagKey<Item> EMERALD = Tags.Items.GEMS_EMERALD;
    static final TagKey<Item> LAPIS = Tags.Items.GEMS_LAPIS;
    static final TagKey<Item> QUARTZ = Tags.Items.GEMS_QUARTZ;
    static final TagKey<Item> IRON_NUGGET = Tags.Items.NUGGETS_IRON;
    static final TagKey<Item> GOLD_NUGGET = Tags.Items.NUGGETS_GOLD;
    static final TagKey<Item> REDSTONE = Tags.Items.DUSTS_REDSTONE;
    static final TagKey<Item> REDSTONE_BLOCK = Tags.Items.STORAGE_BLOCKS_REDSTONE;
    static final TagKey<Item> LAPIS_BLOCK = Tags.Items.STORAGE_BLOCKS_LAPIS;
    static final TagKey<Item> DIAMOND_BLOCK = Tags.Items.STORAGE_BLOCKS_DIAMOND;
    static final TagKey<Item> GLOWSTONE_DUST = Tags.Items.DUSTS_GLOWSTONE;
    static final TagKey<Item> OBSIDIAN = Tags.Items.OBSIDIAN;
    static final TagKey<Item> GLASS = Tags.Items.GLASS;
    static final TagKey<Item> GLASS_PANE = Tags.Items.GLASS_PANES;
    static final TagKey<Item> CHEST = Tags.Items.CHESTS_WOODEN;
    static final TagKey<Item> STICK = Tags.Items.RODS_WOODEN;
    static final TagKey<Item> BLAZE_ROD = Tags.Items.RODS_BLAZE;
    static final TagKey<Item> STRING = Tags.Items.STRING;
    static final TagKey<Item> ENDER_PEARL = Tags.Items.ENDER_PEARLS;
    static final TagKey<Item> END_STONE = Tags.Items.END_STONES;
    static final TagKey<Item> PLANKS = ItemTags.PLANKS;
    static final TagKey<Item> BUTTON = ItemTags.BUTTONS;

    static final Ingredient PISTON = Ingredient.of(Items.PISTON, Items.STICKY_PISTON);

    private RecipeIngredients() {}

    static Ingredient waterBottle() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Potion", "minecraft:water");
        return PartialNBTIngredient.of(Items.POTION, tag);
    }
}
