package io.pengudev.opencomputers.common.apidoc;

import io.pengudev.opencomputers.api.machine.Callback;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A component method, from its {@link Callback}: its doc string, {@code function(args):returns -- description},
 * parsed into parameters.
 *
 * @param name        what Lua calls it
 * @param arguments   the arguments as written, e.g. {@code side:number[, value:number]}
 * @param returns     the results as written, e.g. {@code number, string}, or empty
 * @param description what it does
 * @param direct      whether it returns at once, instead of waiting for the next tick
 * @param limit       how often it may be called directly per tick, or {@link Integer#MAX_VALUE}
 * @param variants    the variants of the component having it, empty when all do
 */
public record MethodDoc(String name, String arguments, String returns, String description, List<Param> params,
                        boolean direct, int limit, List<String> variants) {

    private static final Pattern DOC = Pattern
            .compile("(?s)^function\\((.*)\\)\\s*(?::\\s*(.*?))?\\s*(?: -- |; )(.*)$");

    /**
     * A parameter.
     *
     * @param type     its type, e.g. {@code number or table}, or empty if not given
     * @param optional whether it may be left out
     * @param fallback what it is when left out, if the doc says, else empty
     * @param varargs  whether any number may be given
     */
    public record Param(String name, String type, boolean optional, String fallback, boolean varargs) {}

    public static MethodDoc of(String name, Callback callback) {
        return parse(name, callback.doc(), callback.direct(), callback.limit()).orElseGet(
                () -> new MethodDoc(name, "", "", callback.doc().trim(), List.of(), callback.direct(), callback.limit(),
                        List.of()));
    }

    public MethodDoc withVariants(List<String> variants) {
        return new MethodDoc(name, arguments, returns, description, params, direct, limit, List.copyOf(variants));
    }

    /** The doc parsed, or empty if it isn't {@code function(args):returns -- description}. */
    public static Optional<MethodDoc> parse(String name, String doc, boolean direct, int limit) {
        Matcher matcher = DOC.matcher(doc.trim());
        if (!matcher.matches() || matcher.group(3).isBlank()) {
            return Optional.empty();
        }
        String arguments = matcher.group(1).trim();
        String returns = matcher.group(2) == null ? "" : matcher.group(2).trim();
        return Optional.of(new MethodDoc(name, arguments, returns, matcher.group(3).trim(), params(arguments),
                direct, limit, List.of()));
    }

    /** {@code name(arguments):returns}, as the docs write it. */
    public String signature() {
        return name + "(" + arguments + ")" + (returns.isEmpty() ? "" : ":" + returns);
    }

    /**
     * The parameters of an argument list such as {@code side:number[, face:number=side[, sneaky:boolean]]}: those in
     * brackets are optional, {@code =} gives a default, {@code ...} any number.
     */
    static List<Param> params(String arguments) {
        List<Param> params = new ArrayList<>();
        StringBuilder token = new StringBuilder();
        int depth = 0;
        @Nullable
        Boolean optional = null;
        for (int i = 0; i <= arguments.length(); i++) {
            char c = i < arguments.length() ? arguments.charAt(i) : ',';
            if (c == '[') {
                depth++;
            } else if (c == ']') {
                depth = Math.max(0, depth - 1);
            } else if (c == ',') {
                String text = token.toString().trim();
                if (!text.isEmpty()) {
                    params.add(param(text, optional != null && optional));
                }
                token.setLength(0);
                optional = null;
            } else {
                if (optional == null && !Character.isWhitespace(c)) {
                    optional = depth > 0;
                }
                token.append(c);
            }
        }
        return params;
    }

    private static Param param(String text, boolean optional) {
        boolean varargs = text.endsWith("...");
        if (varargs) {
            text = text.substring(0, text.length() - 3).trim();
        }
        String fallback = "";
        int equals = text.indexOf('=');
        if (equals >= 0) {
            fallback = text.substring(equals + 1).trim();
            text = text.substring(0, equals).trim();
        }
        int colon = text.indexOf(':');
        String name = colon < 0 ? text : text.substring(0, colon).trim();
        String type = colon < 0 ? "" : text.substring(colon + 1).trim();
        return new Param(name, type, optional || !fallback.isEmpty(), fallback, varargs);
    }
}
