package io.pengudev.opencomputers.api.module;

import io.pengudev.opencomputers.api.manual.ManualContentBuilder;
import io.pengudev.opencomputers.api.manual.ManualLocation;
import io.pengudev.opencomputers.api.manual.ManualLocationProvider;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Optional;
import java.util.function.Consumer;

/**
 * API Module for interacting with the manual, a Patchouli book. Patchouli is an optional dependency: without it, the
 * manual isn't {@linkplain #isAvailable() available} and opening it does nothing. Looking up pages works either way.
 * <p>
 * Everything here works on both sides. Opening on the server sends the book to the player's client; opening on the
 * client works for the local player only.
 */
public interface ManualAPI {

    /** The id of Open Computers' manual, a Patchouli book. */
    ResourceLocation book();

    /** Whether manuals can be opened, i.e. Patchouli is installed. */
    boolean isAvailable();

    /** Opens Open Computers' manual for the player, where they left it. */
    void open(Player player);

    /** Opens the location's book for the player, at the location. */
    void open(Player player, ManualLocation location);

    /**
     * Opens the page documenting the item for the player, if there is one.
     *
     * @return whether there is one, see {@link #locate(ItemStack)}
     */
    boolean openFor(Player player, ItemStack stack);

    /**
     * Opens the page documenting the block at the position for the player, if there is one.
     *
     * @return whether there is one, see {@link #locate(Level, BlockPos)}
     */
    boolean openFor(Player player, Level level, BlockPos pos);

    /**
     * The page documenting the item: the first a registered provider finds, in the order they were added, else the
     * page of Open Computers' manual showing it.
     */
    Optional<ManualLocation> locate(ItemStack stack);

    /**
     * The page documenting the block at the position: the first a registered provider finds for the block, else the
     * page for the item it's picked as, see {@link #locate(ItemStack)}.
     */
    Optional<ManualLocation> locate(Level level, BlockPos pos);

    /** Adds a provider of locations for items and blocks. Thread safe; add them during mod loading. */
    void addLocationProvider(ManualLocationProvider provider);

    /**
     * Adds content to Open Computers' manual: categories, and entries in existing categories. Add it from your mod's
     * constructor or {@code FMLCommonSetupEvent} (not its {@code enqueueWork}): the manual is built right after common
     * setup, and adding content after that throws. Problems with the content, such as links to entries that don't
     * exist, stop the game loading, listing them all.
     * 
     * <pre>{@code
     * OpenComputersAPI.get().manual().addContent(content -> content
     *         .extendCategory("upgrades", upgrades -> upgrades
     *                 .entry("my_addon_widget", "Widget", entry -> entry
     *                         .spotlight(MyItems.WIDGET::get, "Does widget things."))));
     * }</pre>
     * 
     * Items are only resolved once registration is over, so before then give them lazily, as {@code ItemLike}s such
     * as {@code MyItems.WIDGET::get} for a {@code RegistryObject}.
     */
    void addContent(Consumer<ManualContentBuilder> content);
}
