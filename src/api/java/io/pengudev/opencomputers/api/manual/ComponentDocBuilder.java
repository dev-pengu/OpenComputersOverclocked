package io.pengudev.opencomputers.api.manual;

import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

/**
 * Builds a component's page in the Data Pad's API reference. Its methods come from the {@code @Callback}s of the
 * classes providing it, which must follow the format {@code function(args):returns -- description} (arguments in
 * brackets are optional, {@code name:type=default} gives a default, {@code name...} takes any number). Everything
 * else is written here, in English with {@link ManualText} markup; {@code $(l:api:<name>)} links to another
 * component's page.
 *
 * @see io.pengudev.opencomputers.api.module.ManualAPI#addComponentDoc
 */
@ApiStatus.NonExtendable
public interface ComponentDocBuilder {

    /** What the component is and does, in a sentence or two. Required. */
    ComponentDocBuilder summary(String summary);

    /**
     * How to get it, besides the items providing it, which are found from the drivers and listed on their own: e.g.
     * {@code "Place an $(l:extensions/adapter)adapter$(/l) next to a widget."}
     */
    ComponentDocBuilder obtain(String obtain);

    /** The environment class providing it, the one whose callbacks are its methods. */
    ComponentDocBuilder from(Class<?> environment);

    /**
     * One of several environment classes providing it, e.g. tiers. Methods only some of them have say which, by
     * these labels.
     */
    ComponentDocBuilder from(String label, Class<?> environment);

    /** A value (userdata) its methods return, whose own callbacks are listed under it. */
    ComponentDocBuilder value(String name, String summary, Class<?> type);

    /**
     * A signal it sends.
     *
     * @param arguments what {@code event.pull} returns after the name, e.g. {@code "address, x, y[, player]"}
     */
    ComponentDocBuilder signal(String name, String arguments, String description);

    /**
     * An error a method raises: it stops the program unless called with {@code pcall}. Bad arguments (missing, of
     * the wrong type) raise errors for every method and needn't be listed. A callback raises one by throwing an
     * {@code IllegalArgumentException} with the message.
     *
     * @param method the method, or null for all of them
     * @param when   what causes it, e.g. {@code "the data is longer than getSize()"}
     */
    ComponentDocBuilder raises(@Nullable String method, String message, String when);

    /**
     * A failure a method reports by returning {@code nil, message} instead of its results. A callback reports one
     * by returning {@code null, message}, or by throwing any other exception with the message.
     *
     * @param method the method, or null for all of them
     * @param when   what causes it, e.g. {@code "the EEPROM is read only"}
     */
    ComponentDocBuilder fails(@Nullable String method, String message, String when);

    /**
     * A failure a method reports by returning something other than {@code nil} before the message, e.g.
     * {@code false, message} or {@code 0, message}.
     *
     * @param method the method, or null for all of them
     * @param result the Lua value returned before the message, e.g. {@code "false"}
     * @param when   what causes it
     */
    ComponentDocBuilder failsWith(@Nullable String method, String result, String message, String when);

    /** Guide entries about it, {@code "<category>/<entry>"}, linked from its page. */
    ComponentDocBuilder guide(String... entries);

    /** A short Lua program using it, shown as code. */
    ComponentDocBuilder example(String example);
}
