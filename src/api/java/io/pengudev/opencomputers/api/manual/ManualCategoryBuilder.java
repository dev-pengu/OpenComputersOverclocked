package io.pengudev.opencomputers.api.manual;

import net.minecraft.world.level.ItemLike;

import org.jetbrains.annotations.ApiStatus;

import java.util.function.Consumer;

/** Builds a manual category: a named group of entries in the Data Pad's guide, or in a parent category. */
@ApiStatus.NonExtendable
public interface ManualCategoryBuilder {

    ManualCategoryBuilder description(String description);

    ManualCategoryBuilder icon(ItemLike icon);

    /** A flag expression: the category only shows while it's true, see {@link ManualEntryBuilder#flag}. */
    ManualCategoryBuilder flag(String flagExpression);

    /** Where it's listed, lowest first; defaults to the order categories are added in. */
    ManualCategoryBuilder sortnum(int sortnum);

    /** Makes it a subcategory of another category, by its id. */
    ManualCategoryBuilder parent(String parent);

    /** Adds an entry, with an id unique within the category. */
    ManualCategoryBuilder entry(String id, String name, Consumer<ManualEntryBuilder> entry);
}
