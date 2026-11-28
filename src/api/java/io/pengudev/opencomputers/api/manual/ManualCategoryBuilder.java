package io.pengudev.opencomputers.api.manual;

import net.minecraft.world.level.ItemLike;

import org.jetbrains.annotations.ApiStatus;

import java.util.function.Consumer;

/** Builds a manual category: a named group of entries on the landing page, or in a parent category. */
@ApiStatus.NonExtendable
public interface ManualCategoryBuilder {

    ManualCategoryBuilder description(String description);

    ManualCategoryBuilder icon(ItemLike icon);

    /** Allows a patchouli config flag expression to determine whether a category should exist */
    ManualCategoryBuilder flag(String flagExpression);

    /** Marks the category as a secret and will not display until it has been discovered */
    ManualCategoryBuilder secret();

    /** Where it's listed, lowest first; defaults to the order categories are added in. */
    ManualCategoryBuilder sortnum(int sortnum);

    /** Makes it a subcategory of another category, by its id. */
    ManualCategoryBuilder parent(String parent);

    /** Adds an entry, with an id unique within the category. */
    ManualCategoryBuilder entry(String id, String name, Consumer<ManualEntryBuilder> entry);
}
