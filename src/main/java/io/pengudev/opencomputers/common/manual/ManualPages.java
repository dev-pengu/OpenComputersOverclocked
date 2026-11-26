package io.pengudev.opencomputers.common.manual;

import io.pengudev.opencomputers.api.manual.ManualPage;
import io.pengudev.opencomputers.api.manual.ManualText;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.registries.ForgeRegistries;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.tterrag.registrate.util.entry.RegistryEntry;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.stream.Stream;

/** Turns manual pages into Patchouli's JSON, with their text replaced by lang keys. */
final class ManualPages {

    private ManualPages() {}

    /** The page as Patchouli reads it, its text replaced by lang keys starting with the given prefix. */
    static JsonObject toJson(ManualPage page, String key, ManualOutput output) {
        if (page instanceof ManualPage.Text text) {
            JsonObject json = page("text", text.anchor());
            translated(json, "title", text.title(), key, output);
            translated(json, "text", text.text(), key, output);
            return json;
        } else if (page instanceof ManualPage.Spotlight spotlight) {
            JsonObject json = page("spotlight", spotlight.anchor());
            json.addProperty("item", itemId(spotlight.item()));
            if (spotlight.linkRecipe()) {
                json.addProperty("link_recipe", true);
            }
            translated(json, "title", spotlight.title(), key, output);
            translated(json, "text", spotlight.text(), key, output);
            return json;
        } else if (page instanceof ManualPage.Crafting crafting) {
            JsonObject json = page("crafting", crafting.anchor());
            json.addProperty("recipe", crafting.recipe().toString());
            if (crafting.recipe2() != null) {
                json.addProperty("recipe2", crafting.recipe2().toString());
            }
            translated(json, "title", crafting.title(), key, output);
            translated(json, "text", crafting.text(), key, output);
            return json;
        } else if (page instanceof ManualPage.Image image) {
            JsonObject json = page("image", image.anchor());
            JsonArray images = new JsonArray();
            image.images().forEach(location -> images.add(location.toString()));
            json.add("images", images);
            if (image.border()) {
                json.addProperty("border", true);
            }
            translated(json, "title", image.title(), key, output);
            translated(json, "text", image.text(), key, output);
            return json;
        } else if (page instanceof ManualPage.Link link) {
            JsonObject json = page("link", link.anchor());
            json.addProperty("url", link.url());
            translated(json, "link_text", link.linkText(), key, output);
            translated(json, "title", link.title(), key, output);
            translated(json, "text", link.text(), key, output);
            return json;
        } else if (page instanceof ManualPage.Relations relations) {
            JsonObject json = page("relations", relations.anchor());
            JsonArray entries = new JsonArray();
            relations.entries().forEach(entry -> entries.add(output.entryId(entry)));
            json.add("entries", entries);
            translated(json, "title", relations.title(), key, output);
            translated(json, "text", relations.text(), key, output);
            return json;
        } else if (page instanceof ManualPage.Empty empty) {
            JsonObject json = page("empty", null);
            if (!empty.drawFiller()) {
                json.addProperty("draw_filler", false);
            }
            return json;
        }
        throw new IllegalArgumentException("Unknown page type: " + page);
    }

    /** All of the page's text, for checking its links; related entries count as links. */
    static Stream<String> texts(ManualPage page) {
        if (page instanceof ManualPage.Text text) {
            return nonNull(text.text(), text.title());
        } else if (page instanceof ManualPage.Spotlight spotlight) {
            return nonNull(spotlight.text(), spotlight.title());
        } else if (page instanceof ManualPage.Crafting crafting) {
            return nonNull(crafting.text(), crafting.title());
        } else if (page instanceof ManualPage.Image image) {
            return nonNull(image.text(), image.title());
        } else if (page instanceof ManualPage.Link link) {
            return nonNull(link.text(), link.title(), link.linkText());
        } else if (page instanceof ManualPage.Relations relations) {
            return Stream.concat(nonNull(relations.text(), relations.title()),
                    relations.entries().stream().map(entry -> ManualText.link(entry, "")));
        }
        return Stream.empty();
    }

    /** Items the page shows, which lead to it from the item. */
    static Stream<ItemLike> items(ManualPage page) {
        return page instanceof ManualPage.Spotlight spotlight ? Stream.of(spotlight.item()) : Stream.empty();
    }

    /**
     * An item's id. Registry entries give theirs without resolving the item; anything else is resolved, which is
     * fine since the manual's files are only made once registration is over (see {@link ManualResources}).
     */
    static String itemId(ItemLike item) {
        if (item instanceof RegistryEntry<?> entry) {
            return entry.getId().toString();
        }
        Item resolved = item.asItem();
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(resolved);
        if (id == null) {
            throw new IllegalStateException("Unregistered item in manual: " + resolved);
        }
        return id.toString();
    }

    private static JsonObject page(String type, @Nullable String anchor) {
        JsonObject json = new JsonObject();
        json.addProperty("type", "patchouli:" + type);
        if (anchor != null) {
            json.addProperty("anchor", anchor);
        }
        return json;
    }

    private static void translated(JsonObject json, String property, @Nullable String text, String key,
                                   ManualOutput output) {
        if (text != null) {
            json.addProperty(property, output.translate(key + "." + property, text));
        }
    }

    private static Stream<String> nonNull(@Nullable String... texts) {
        return Stream.of(texts).filter(Objects::nonNull);
    }
}
