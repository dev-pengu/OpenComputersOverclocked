package io.pengudev.opencomputers.client.datapad.report;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * A bug report as it is sent: JSON, the same text the player is shown in the preview. Parts the player left out are
 * missing, not empty.
 * <p>
 * Format (version {@value #FORMAT}): {@code format}, {@code category} (crash, bug, visual, slow, other),
 * {@code title}, {@code happened}, optional {@code expected} and {@code steps}; then, if chosen, {@code game} (an
 * object of strings, plus {@code mods}, a list of {@code "<id> <version>"}), {@code log} and {@code crash} (lists of
 * lines), and {@code player}.
 */
public record BugReport(Category category, String title, String happened, String expected, String steps,
                        @Nullable Map<String, String> game, @Nullable List<String> mods, @Nullable List<String> log,
                        @Nullable List<String> crash, @Nullable String player) {

    public static final int FORMAT = 1;

    public static final int TITLE_MIN = 3;
    public static final int TITLE_MAX = 100;
    public static final int HAPPENED_MIN = 10;
    public static final int HAPPENED_MAX = 2000;
    public static final int DETAIL_MAX = 1000;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    public enum Category {

        CRASH,
        BUG,
        VISUAL,
        SLOW,
        OTHER;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public String toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("format", FORMAT);
        json.addProperty("category", category.id());
        json.addProperty("title", title.strip());
        json.addProperty("happened", happened.strip());
        if (!expected.isBlank()) {
            json.addProperty("expected", expected.strip());
        }
        if (!steps.isBlank()) {
            json.addProperty("steps", steps.strip());
        }
        if (game != null) {
            JsonObject data = new JsonObject();
            game.forEach(data::addProperty);
            if (mods != null) {
                data.add("mods", array(mods));
            }
            json.add("game", data);
        }
        if (log != null) {
            json.add("log", array(log));
        }
        if (crash != null) {
            json.add("crash", array(crash));
        }
        if (player != null) {
            json.addProperty("player", player);
        }
        return GSON.toJson(json);
    }

    private static JsonArray array(List<String> values) {
        JsonArray array = new JsonArray();
        values.forEach(array::add);
        return array;
    }
}
