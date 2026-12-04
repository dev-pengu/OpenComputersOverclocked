package io.pengudev.opencomputers.common.recipe;

import io.pengudev.opencomputers.Constants;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class CustomTags {

    public static final TagKey<Block> RELOCATION_NOT_SUPPORTED = createBlockTag("relocation_not_supported");

    public static <T> TagKey<T> optionalTag(Registry<T> registry, ResourceLocation id) {
        return TagKey.create(registry.key(), id);
    }

    public static <T> TagKey<T> optionalTag(ResourceKey<? extends Registry<T>> registryKey, ResourceLocation id) {
        return TagKey.create(registryKey, id);
    }

    /**
     * Generates tag under Forge namespace
     *
     * @param vanilla Whether to use vanilla namespace instead of Forge
     * @return optional tag #forge:path or #minecraft:path
     */
    public static <T> TagKey<T> createTag(Registry<T> registry, String path, boolean vanilla) {
        if (vanilla) return optionalTag(registry, Constants.resource("minecraft", path));
        return optionalTag(registry, Constants.resource("forge", path));
    }

    /**
     * Generates tag under Forge namespace
     *
     * @param vanilla Whether to use vanilla namespace instead of Forge
     * @return optional tag #forge:path or #minecraft:path
     */
    public static <T> TagKey<T> createTag(ResourceKey<? extends Registry<T>> registryKey, String path,
                                          boolean vanilla) {
        if (vanilla) return optionalTag(registryKey, Constants.resource("minecraft", path));
        return optionalTag(registryKey, Constants.resource("forge", path));
    }

    /**
     * Generates tag under OCR namespace
     *
     * @return #open_computers_rebooted:path
     */
    public static <T> TagKey<T> createModTag(Registry<T> registry, String path) {
        return optionalTag(registry, Constants.resource(path));
    }

    /**
     * Generates tag under OCR namespace
     *
     * @return #open_computers_rebooted:path
     */
    public static <T> TagKey<T> createModTag(ResourceKey<? extends Registry<T>> registryKey, String path) {
        return TagKey.create(registryKey, Constants.resource(path));
    }

    /**
     * Generates block tag under Forge namespace
     *
     * @return Block tag #forge:path
     */
    public static TagKey<Block> createBlockTag(String path) {
        return createTag(BuiltInRegistries.BLOCK, path, false);
    }

    /**
     * Generates block tag under Forge namespace
     *
     * @param vanilla Whether to use vanilla namespace instead of Forge
     * @return Block tag #forge:path or #minecraft:path
     */
    public static TagKey<Block> createBlockTag(String path, boolean vanilla) {
        return createTag(BuiltInRegistries.BLOCK, path, vanilla);
    }

    public static TagKey<Block> createModBlockTag(String path) {
        return createModTag(BuiltInRegistries.BLOCK, path);
    }

    /**
     * Generates tag under Forge namespace
     *
     * @return Tag #forge:path
     */
    public static TagKey<Item> createItemTag(String path) {
        return createTag(BuiltInRegistries.ITEM, path, false);
    }

    /**
     * Generates tag under Forge namespace
     *
     * @param vanilla Whether to use vanilla namespace instead of Forge
     * @return Tag #forge:path or #minecraft:path
     */
    public static TagKey<Item> createItemTag(String path, boolean vanilla) {
        return createTag(BuiltInRegistries.ITEM, path, vanilla);
    }

    /**
     * Generates item tag under OCR namespace
     *
     * @return Item tag #open_computers_rebooted:path
     */
    public static TagKey<Item> createModItemTag(String path) {
        return createModTag(BuiltInRegistries.ITEM, path);
    }

    /**
     * Generates fluid tag under Forge namespace
     *
     * @return Fluid tag #forge:path
     */
    public static TagKey<Fluid> createFluidTag(String path) {
        return createTag(BuiltInRegistries.FLUID, path, false);
    }

    /**
     * Generates fluid tag under OCR namespace
     *
     * @return Fluid tag #open_computers_rebooted:path
     */
    public static TagKey<Fluid> createModFluidTag(String path) {
        return createModTag(BuiltInRegistries.FLUID, path);
    }
}
