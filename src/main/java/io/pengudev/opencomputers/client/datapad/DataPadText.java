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
    API("API"),
    API_TITLE("Component API"),
    API_INTRO("Every block, card and upgrade a computer can use is a $(thing)component$(). In OpenOS, " +
            "$(code)component.<name>$() is the first of a kind, e.g. $(code)component.gpu$(); " +
            "$(code)component.list(\"<name>\")$() finds the addresses of all of them, and " +
            "$(code)component.proxy(address)$() gets a particular one.$(br2)Methods marked $(l)DIRECT$() " +
            "return at once; the others wait for the next game tick, a twentieth of a second. Parameters in " +
            "brackets may be left out.$(br2)Wrong arguments raise errors, which stop the program unless it calls " +
            "the method with $(code)pcall$(); methods that can't do what they're asked return $(code)nil$() and " +
            "the reason instead. Each method lists both kinds."),
    GROUPS("Groups"),
    COMPONENTS("Components"),
    GET_IT("Getting it"),
    GET_IT_TEXT("$(code)component.%s$() in OpenOS, or $(code)component.proxy(address)$() for a particular one " +
            "when there are several."),
    PROVIDED_BY("Provided by"),
    METHODS("Methods (%s)"),
    VALUES("Values"),
    SIGNALS("Signals"),
    SIGNALS_TEXT("Signals arrive through $(code)event.pull$(), which returns the signal's name, then these."),
    EXAMPLE("Example"),
    COPY("Copy"),
    COPIED("Copied"),
    DIRECT("direct"),
    DIRECT_LIMIT("direct, %s/tick"),
    OPTIONAL("optional"),
    DEFAULT("default %s"),
    RETURNS("returns"),
    ONLY("Only: %s"),
    ERRORS("Errors"),
    ERRORS_TEXT("Besides those of each method, every method may:"),
    RAISES("raises"),
    FAILS("returns"),
    SHOW_RECIPES("Show recipes"),
    VIEWER_HINT("R: recipes, U: uses"),
    VIEWER_NOTHING("The recipe viewer has nothing for this. It may still be loading."),
    BOOKMARKS("Bookmarks"),
    BOOKMARK("Bookmark (Ctrl+D)"),
    UNBOOKMARK("Remove bookmark (Ctrl+D)"),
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
