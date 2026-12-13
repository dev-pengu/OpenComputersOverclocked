package io.pengudev.opencomputers.util;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.Map;
import java.util.TimeZone;
import java.util.function.Function;

/**
 * strftime-like formatting of game time for {@code os.date}. Always English: a locale would depend on the server's.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class GameTimeFormatter {

    private static final String[] WEEK_DAYS = { "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday",
            "Saturday" };
    private static final String[] SHORT_WEEK_DAYS = { "Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat" };
    private static final String[] MONTHS = { "January", "February", "March", "April", "May", "June", "July",
            "August", "September", "October", "November", "December" };
    private static final String[] SHORT_MONTHS = { "Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep",
            "Oct", "Nov", "Dec" };
    private static final String[] AM_PM = { "AM", "PM" };

    /**
     * @param weekDay 1 (Sunday) to 7
     * @param yearDay 1 to 366
     */
    public record DateTime(int year, int month, int day, int weekDay, int yearDay, int hour, int minute,
                           int second) {}

    // See http://www.cplusplus.com/reference/ctime/strftime/
    private static final Map<Character, Function<DateTime, String>> SPECIFIERS = Map.ofEntries(
            Map.entry('a', t -> SHORT_WEEK_DAYS[t.weekDay() - 1]),
            Map.entry('A', t -> WEEK_DAYS[t.weekDay() - 1]),
            Map.entry('b', t -> SHORT_MONTHS[t.month() - 1]),
            Map.entry('B', t -> MONTHS[t.month() - 1]),
            Map.entry('c', t -> format("%a %b %e %H:%M:%S %Y", t)),
            Map.entry('C', t -> "%02d".formatted(t.year() / 100)),
            Map.entry('d', t -> "%02d".formatted(t.day())),
            Map.entry('D', t -> format("%m/%d/%y", t)),
            Map.entry('e', t -> "%2d".formatted(t.day())),
            Map.entry('F', t -> format("%Y-%m-%d", t)),
            Map.entry('h', t -> format("%b", t)),
            Map.entry('H', t -> "%02d".formatted(t.hour())),
            Map.entry('I', t -> "%02d".formatted((t.hour() + 11) % 12 + 1)),
            Map.entry('j', t -> "%03d".formatted(t.yearDay())),
            Map.entry('m', t -> "%02d".formatted(t.month())),
            Map.entry('M', t -> "%02d".formatted(t.minute())),
            Map.entry('n', t -> "\n"),
            Map.entry('p', t -> AM_PM[t.hour() < 12 ? 0 : 1]),
            Map.entry('r', t -> format("%I:%M:%S %p", t)),
            Map.entry('R', t -> format("%H:%M", t)),
            Map.entry('S', t -> "%02d".formatted(t.second())),
            Map.entry('t', t -> "\t"),
            Map.entry('T', t -> format("%H:%M:%S", t)),
            Map.entry('w', t -> String.valueOf(t.weekDay() - 1)),
            Map.entry('x', t -> format("%D", t)),
            Map.entry('X', t -> format("%T", t)),
            Map.entry('y', t -> "%02d".formatted(t.year() % 100)),
            Map.entry('Y', t -> "%04d".formatted(t.year())),
            Map.entry('%', t -> "%"));

    /** Splits a timestamp in seconds (UTC) into its parts. */
    public static DateTime parse(double time) {
        GregorianCalendar calendar = new GregorianCalendar(TimeZone.getTimeZone("UTC"));
        calendar.setTimeInMillis((long) (time * 1000));
        return new DateTime(
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH) + 1,
                calendar.get(Calendar.DAY_OF_MONTH),
                calendar.get(Calendar.DAY_OF_WEEK),
                calendar.get(Calendar.DAY_OF_YEAR),
                calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE),
                calendar.get(Calendar.SECOND));
    }

    /** Formats the time; unknown specifiers are dropped. */
    public static String format(String format, DateTime time) {
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < format.length(); i++) {
            char c = format.charAt(i);
            if (c == '%' && i + 1 < format.length()) {
                Function<DateTime, String> specifier = SPECIFIERS.get(format.charAt(++i));
                if (specifier != null) {
                    result.append(specifier.apply(time));
                }
            } else {
                result.append(c);
            }
        }
        return result.toString();
    }

    /** The timestamp in seconds (UTC) of the date. */
    public static long mktime(int year, int month, int day, int hour, int minute, int second) {
        GregorianCalendar calendar = new GregorianCalendar(TimeZone.getTimeZone("UTC"));
        calendar.clear();
        calendar.set(year, month - 1, day, hour, minute, second);
        return calendar.getTimeInMillis() / 1000;
    }
}
