package io.pengudev.opencomputers.client.datapad;

import io.pengudev.opencomputers.Constants;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** The Data Pad's own text, as opposed to the manual's. */
public enum DataPadText {

    TITLE("Data Pad"),
    GUIDE("Guide"),
    SEARCH("Search..."),
    CLEAR_SEARCH("Clear search"),
    NO_RESULTS("Nothing found."),
    RESULTS("%s results"),
    CATEGORIES("Categories"),
    SEE_ALSO("See also"),
    BACK("Back"),
    FORWARD("Forward"),
    OPEN_LINK("Open %s"),
    LOOKUP_KEY("Look up in Data Pad"),
    LOOKUP_HINT("Hold %s for the Data Pad"),
    KEY_CATEGORY("OpenComputers");

    public static final List<String[]> ENGLISH = Arrays.stream(values())
            .map(text -> new String[] { text.key(), text.english }).toList();

    private final String english;

    DataPadText(String english) {
        this.english = english;
    }

    public String key() {
        return "gui." + Constants.MOD_ID + ".data_pad." + name().toLowerCase(Locale.ROOT);
    }

    public MutableComponent text(Object... args) {
        return Component.translatable(key(), args);
    }
}
