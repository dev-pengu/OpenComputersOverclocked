package io.pengudev.opencomputers.client.datapad.report;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Takes personal data out of log lines before they go in a bug report: the player's name and id, the computer's user
 * name and home folder, addresses, e-mails and anything that looks like a token or password. Chat lines are left out
 * altogether, since they're other people's words.
 */
public final class ReportScrubber {

    /** The longest a line may be; the rest is cut off. */
    static final int MAX_LINE = 400;

    private static final Pattern EMAIL = Pattern.compile("[\\w.+-]+@[\\w-]+(?:\\.[\\w-]+)+");
    private static final Pattern IPV4 = Pattern.compile(
            "(?<![\\w.])(?:(?:25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)\\.){3}(?:25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)" +
                    "(?::\\d{1,5})?(?![\\w.])");
    // Four groups at least, so times such as 12:34:56 stay.
    private static final Pattern IPV6 = Pattern.compile(
            "(?<![\\w:])(?:[0-9a-fA-F]{1,4}:){3,7}[0-9a-fA-F]{1,4}(?![\\w:])|" +
                    "(?<![\\w:])(?:[0-9a-fA-F]{1,4}:){1,6}:(?:[0-9a-fA-F]{1,4}(?::[0-9a-fA-F]{1,4}){0,5})?(?![\\w:])");
    private static final Pattern SECRET = Pattern.compile(
            "(?i)(access_?token|auth|bearer|password|passwd|secret|session(?:id)?|token|xuid|clientid)" +
                    "([\"']?\\s*[:=]\\s*[\"']?|\\s+)([^\\s\"',;}\\]]+)");
    private static final Pattern URL_QUERY = Pattern.compile("(https?://[^\\s?#\"']+)\\?[^\\s\"']*");
    private static final Pattern CHAT = Pattern.compile("\\[CHAT]|\\[System] \\[CHAT]");

    /** What counts as personal on this computer, replaced by the label in brackets. */
    public record Secret(String value, String label) {}

    private final List<Secret> secrets;

    /** Secrets shorter than 3 characters are ignored: they would take common words with them. */
    public ReportScrubber(Collection<Secret> secrets) {
        List<Secret> kept = new ArrayList<>();
        for (Secret secret : secrets) {
            if (secret.value() != null && secret.value().length() >= 3) {
                kept.add(secret);
            }
        }
        // Longest first, so a home folder goes before the user name inside it.
        kept.sort(Comparator.comparingInt((Secret secret) -> secret.value().length()).reversed());
        this.secrets = List.copyOf(kept);
    }

    /** The last lines of the text, scrubbed, chat left out, at most {@code max} lines. */
    public List<String> lastLines(List<String> lines, int max) {
        List<String> kept = new ArrayList<>();
        for (int i = lines.size() - 1; i >= 0 && kept.size() < max; i--) {
            String line = lines.get(i);
            if (!CHAT.matcher(line).find()) {
                kept.add(scrub(line));
            }
        }
        java.util.Collections.reverse(kept);
        return kept;
    }

    /** The line without personal data, cut to {@link #MAX_LINE}. */
    public String scrub(String line) {
        String result = line.length() > MAX_LINE ? line.substring(0, MAX_LINE) + "..." : line;
        for (Secret secret : secrets) {
            result = replaceIgnoringCase(result, secret.value(), "<" + secret.label() + ">");
            // Paths are written with either slash.
            String other = secret.value().indexOf('\\') >= 0 ? secret.value().replace('\\', '/') :
                    secret.value().replace('/', '\\');
            if (!other.equals(secret.value())) {
                result = replaceIgnoringCase(result, other, "<" + secret.label() + ">");
            }
        }
        result = SECRET.matcher(result).replaceAll("$1$2<hidden>");
        result = URL_QUERY.matcher(result).replaceAll("$1?<hidden>");
        result = EMAIL.matcher(result).replaceAll("<email>");
        result = IPV4.matcher(result).replaceAll("<address>");
        result = IPV6.matcher(result).replaceAll("<address>");
        return result;
    }

    /**
     * Replaces whole occurrences: a name isn't taken out of the middle of a word, e.g. "Bob" stays in "Bobsleigh".
     */
    private static String replaceIgnoringCase(String text, String value, String replacement) {
        Pattern pattern = Pattern.compile("(?<![\\p{L}\\p{N}_])" + Pattern.quote(value) + "(?![\\p{L}\\p{N}_])",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? matcher.replaceAll(Matcher.quoteReplacement(replacement)) : text;
    }

    /** A player's id with and without dashes, both to be hidden. */
    public static List<Secret> uuid(String uuid, String label) {
        String plain = uuid.replace("-", "").toLowerCase(Locale.ROOT);
        return List.of(new Secret(uuid, label), new Secret(plain, label));
    }
}
