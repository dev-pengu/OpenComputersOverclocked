package io.pengudev.opencomputers.common.manual;

import io.pengudev.opencomputers.Constants;

import net.minecraft.resources.ResourceLocation;

import com.google.gson.JsonObject;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A manual as Patchouli's files, made in memory: {@code book.json}, which is given to Patchouli directly, and the
 * categories and entries, which a resource pack serves (see {@link ManualResources}), with the lang entries for
 * their text.
 *
 * @param book         the {@code book.json}
 * @param assets       the categories and entries, by their place in a resource pack, e.g.
 *                     {@code <namespace>:patchouli_books/<book>/en_us/entries/<category>/<entry>.json}
 * @param translations the English text, by lang key
 */
public record ManualFiles(JsonObject book, Map<ResourceLocation, JsonObject> assets,
                          Map<String, String> translations) {

    public static ManualFiles of(ManualBook book) {
        Map<String, String> translations = new LinkedHashMap<>();
        ManualOutput output = new ManualOutput() {

            @Override
            public String translate(String key, String english) {
                String previous = translations.putIfAbsent(key, english);
                if (previous != null && !previous.equals(english)) {
                    throw new IllegalStateException("Manual lang key " + key + " used for different texts");
                }
                return key;
            }

            @Override
            public String entryId(String entry) {
                return book.entryId(entry).toString();
            }
        };

        String root = "patchouli_books/" + book.id().getPath() + "/en_us/";
        String namespace = book.id().getNamespace();
        Map<ResourceLocation, JsonObject> assets = new LinkedHashMap<>();
        for (ManualCategory category : book.categories()) {
            assets.put(Constants.resource(namespace, root + "categories/" + category.id() + ".json"),
                    category.categoryJson(output));
        }
        for (ManualEntry entry : book.entries()) {
            assets.put(Constants.resource(namespace, root + "entries/" + entry.category() + "/" + entry.path() +
                    ".json"), entry.entryJson(output, book.lookupsIn(entry)));
        }
        JsonObject bookJson = book.bookJson(output);
        return new ManualFiles(bookJson, Map.copyOf(assets), Map.copyOf(translations));
    }
}
