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
    REPORT("Report"),
    REPORT_TITLE("Report a bug"),
    REPORT_CATEGORY_CRASH("Crash"),
    REPORT_CATEGORY_BUG("Bug"),
    REPORT_CATEGORY_VISUAL("Visual"),
    REPORT_CATEGORY_SLOW("Perf"),
    REPORT_CATEGORY_OTHER("Other"),
    REPORT_FIELD_TITLE("Title"),
    REPORT_HINT_TITLE("A one-line summary"),
    REPORT_FIELD_HAPPENED("What happened?"),
    REPORT_HINT_HAPPENED("Describe it in detail: which machine, what you were doing, what you saw"),
    REPORT_HINT_HAPPENED_CRASH("What were you doing when the game crashed?"),
    REPORT_FIELD_EXPECTED("What did you expect to happen?"),
    REPORT_HINT_OPTIONAL("Optional"),
    REPORT_FIELD_STEPS("How to repeat it (steps)"),
    REPORT_HINT_STEPS("Optional: 1, 2, 3..."),
    REPORT_WHAT_IS_SENT("Additional data to send"),
    REPORT_INCLUDE_GAME("Game data (versions, mods and system)"),
    REPORT_INCLUDE_LOG("Last lines of the log, with no personal data"),
    REPORT_INCLUDE_CRASH("Last crash report, with no personal data"),
    REPORT_NO_CRASH("No crash report found"),
    REPORT_INCLUDE_PLAYER("My player name"),
    REPORT_EXPLAIN("It becomes a public issue on the mod's GitHub page, where anyone can read it. Nothing is " +
            "sent on its own: only what you see in the preview, and only when you press Send. Against spam, your " +
            "Minecraft account is checked with Mojang, as when joining a server; your name is only shown if you " +
            "tick it above."),
    REPORT_CONSENT("I have seen what gets sent and I want to send it"),
    REPORT_PREVIEW("Preview"),
    REPORT_EDIT("Edit"),
    REPORT_SEND("Send"),
    REPORT_PREVIEW_HEADER("Exactly what gets sent"),
    REPORT_CLEAR("Clear all"),
    REPORT_CLEAR_CONFIRM("Click again to clear"),
    REPORT_DISCORD("Open Discord"),
    REPORT_NO_DISCORD("No Discord server is set up yet."),
    REPORT_NEED_TITLE("Write a title (%s letters at least)"),
    REPORT_NEED_HAPPENED("Describe what happened"),
    REPORT_NOT_SET_UP("Sending reports isn't set up yet"),
    REPORT_SENDING("Sending..."),
    REPORT_WAIT("Wait %s s before sending another"),
    REPORT_NEED_PREVIEW("Preview the report before sending it"),
    REPORT_NEED_CONSENT("Tick the box once you've checked the preview"),
    REPORT_SENT("Sent. Thank you!"),
    REPORT_SENT_REFERENCE("Sent as issue %s. Thank you!"),
    REPORT_VIEW_ISSUE("View issue %s on GitHub"),
    REPORT_FAILED("Couldn't send: %s"),
    REPORT_TOO_MANY("Too many reports for now. Try again later."),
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
