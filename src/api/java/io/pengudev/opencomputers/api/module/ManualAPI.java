package io.pengudev.opencomputers.api.module;

import io.pengudev.opencomputers.api.manual.ComponentDocBuilder;
import io.pengudev.opencomputers.api.manual.ManualContentBuilder;
import io.pengudev.opencomputers.api.manual.ManualLocation;
import io.pengudev.opencomputers.api.manual.ManualLocationProvider;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * API Module for interacting with the manual and the component API reference, which the Data Pad shows.
 * <p>
 * Everything here works on both sides. Opening on the server opens the Data Pad on the player's client; opening on
 * the client works for the local player only.
 */
public interface ManualAPI {

    /** Opens the manual for the player, where they left it. */
    void open(Player player);

    /** Opens the manual for the player, at the location. */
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
     * page of the manual showing it.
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
     * Adds a flag for manual content's flag expressions (see
     * {@link io.pengudev.opencomputers.api.manual.ManualEntryBuilder#flag}), e.g. whether a config option of your
     * mod is on. It's checked whenever the manual is shown, on the client. Start its name with your mod id; add it
     * before adding content using it, which is checked for unknown flags.
     */
    void addFlag(String name, BooleanSupplier value);

    /**
     * Adds content to the manual: categories, and entries in existing categories. Add it from your mod's constructor
     * or {@code FMLCommonSetupEvent} (not its {@code enqueueWork}): the manual is built right after common setup, and
     * adding content after that throws. Problems with the content, such as links to entries that don't exist, stop
     * the game loading, listing them all.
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

    /**
     * Adds a group to the Data Pad's API reference, for an addon's components: listed after Open Computers' own
     * groups ({@link io.pengudev.opencomputers.api.manual.ComponentGroups}), in the order added. Start its id with
     * your mod id. Add it during mod loading, like {@link #addComponentDoc}.
     *
     * @param icon shown next to its name; give items lazily, e.g. {@code MyItems.WIDGET::get}
     */
    void addComponentGroup(String id, String name, ItemLike icon);

    /**
     * Adds a component's page to the Data Pad's API reference, in a group: one of
     * {@link io.pengudev.opencomputers.api.manual.ComponentGroups}, or one added with {@link #addComponentGroup}.
     * Add it from your mod's constructor or {@code FMLCommonSetupEvent} (not its {@code enqueueWork}); the reference
     * is checked right after common setup, and adding to it after that throws. Problems, such as a missing summary,
     * an unknown group or links to guide entries that don't exist, stop the game loading, listing them all.
     *
     * <pre>{@code
     * OpenComputersAPI.get().manual().addComponentDoc(ComponentGroups.BLOCKS, "widget", doc -> doc
     *         .from(WidgetBlockEntity.class)
     *         .summary("A widget: read and set how fast it spins.")
     *         .signal("widget_stopped", "address", "The widget stopped spinning.")
     *         .guide("my_addon/widget"));
     * }</pre>
     *
     * Several components may share a name if they're in different groups; links to the name lead to the first.
     *
     * @param name the component's name, as {@code component.<name>} has it
     */
    void addComponentDoc(String group, String name, Consumer<ComponentDocBuilder> doc);
}
