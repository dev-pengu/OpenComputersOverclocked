package io.pengudev.opencomputers.api.manual;

import org.jetbrains.annotations.ApiStatus;

import java.util.function.Consumer;

/**
 * Adds content to a manual: new categories, and entries in existing ones, e.g. Open Computers' {@code "cards"},
 * {@code "upgrades"} or {@code "extensions"}. Ids share the manual with everyone else's, so start new categories' ids
 * with your mod id.
 *
 * @see io.pengudev.opencomputers.api.module.ManualAPI#addContent
 */
@ApiStatus.NonExtendable
public interface ManualContentBuilder {

    /** Adds a category, with an id unique within the manual. */
    ManualContentBuilder category(String id, String name, Consumer<ManualCategoryBuilder> category);

    /**
     * Adds to a category added elsewhere, e.g. entries in one of Open Computers' categories. Its name, description
     * and icon stay as they are unless set here.
     */
    ManualContentBuilder extendCategory(String id, Consumer<ManualCategoryBuilder> category);
}
