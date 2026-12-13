package io.pengudev.opencomputers.integration.create.computer;

import io.pengudev.opencomputers.Constants.ErrorMessage;

import net.createmod.catnip.data.Glob;

import com.simibubi.create.content.logistics.BigItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Create's item filters for stock requests (from its ComputerCraft integration, MIT licensed), matched against an
 * item's detailed table: values compare equal, numbers as doubles; {@code {_op = ">=", value = 10}} and the other
 * operators ({@code not}, {@code any}, {@code all}, {@code type}, comparisons, {@code glob}, {@code regex}); tables
 * match by {@code _mode}: {@code contains} (the default), {@code contained} or {@code exact}.
 */
final class ItemFilters {

    private ItemFilters() {}

    static int matches(BigItemStack stack, Map<?, ?> filter) {
        Map<String, Object> details = ItemDetails.detailed(stack);
        Map<Object, Object> copy = new HashMap<>(filter);
        if (copy.get("name") instanceof String name && !name.contains(":")) {
            copy.put("name", "minecraft:" + name);
        }
        return deepEquals(copy, details) ? stack.count : 0;
    }

    private static boolean deepEquals(Object filter, Object item) {
        if (Objects.equals(item, filter)) {
            return true;
        }
        if (filter instanceof Number f && item instanceof Number i) {
            return Double.compare(f.doubleValue(), i.doubleValue()) == 0;
        }
        if (filter instanceof Map<?, ?> map && map.get("_op") instanceof String op && map.get("value") != null) {
            return operator(op, map.get("value"), item);
        }
        Collection f = Collection.of(filter);
        Collection i = Collection.of(item);
        if (f == null || i == null) {
            return false;
        }
        if (i.list != null && f.list != null) {
            return matchList(f, i);
        }
        if (i.map != null && f.map != null) {
            return matchMap(f, i);
        }
        return false;
    }

    private static boolean operator(String op, Object value, Object item) {
        switch (op) {
            case "not" -> {
                return !deepEquals(value, item);
            }
            case "any", "all" -> {
                List<Object> values = value instanceof Map<?, ?> map ? Tables.asList(map) : null;
                if (values == null) {
                    throw new IllegalArgumentException(op + " operator requires a list of values");
                }
                boolean all = op.equals("all");
                for (Object candidate : values) {
                    if (deepEquals(candidate, item) != all) {
                        return !all;
                    }
                }
                return all;
            }
            case "type" -> {
                if (!(value instanceof String type)) {
                    throw new IllegalArgumentException("type operator requires a string value");
                }
                return switch (type) {
                    case "nil" -> item == null;
                    case "number" -> item instanceof Number;
                    case "string" -> item instanceof String;
                    case "boolean" -> item instanceof Boolean;
                    case "table", "map" -> item instanceof Map<?, ?>;
                    case "list" -> item instanceof List<?>;
                    case "object" -> false;
                    default -> throw new IllegalArgumentException("unknown type: " + type);
                };
            }
            default -> {}
        }
        if (item instanceof Number i && value instanceof Number v) {
            double a = i.doubleValue();
            double b = v.doubleValue();
            return switch (op) {
                case ">" -> a > b;
                case ">=" -> a >= b;
                case "<" -> a < b;
                case "<=" -> a <= b;
                case "==" -> a == b;
                case "~=" -> a != b;
                default -> throw new IllegalArgumentException(ErrorMessage.UNKNOWN_OPERATOR.formatted(op));
            };
        }
        if (item instanceof String i && value instanceof String v) {
            return switch (op) {
                case "glob" -> i.matches(Glob.toRegexPattern(v, ""));
                case "regex" -> i.matches(v);
                default -> throw new IllegalArgumentException(ErrorMessage.UNKNOWN_OPERATOR.formatted(op));
            };
        }
        throw new IllegalArgumentException("operator " + op + " not supported for type " +
                value.getClass().getSimpleName());
    }

    private static boolean matchList(Collection f, Collection i) {
        return switch (f.mode) {
            case EXACT -> {
                if (f.list.size() != i.list.size()) {
                    yield false;
                }
                for (int k = 0; k < f.list.size(); k++) {
                    if (!deepEquals(f.list.get(k), i.list.get(k))) {
                        yield false;
                    }
                }
                yield true;
            }
            case CONTAINS -> containsAll(f.list, i.list, false);
            case CONTAINED -> containsAll(i.list, f.list, true);
        };
    }

    private static boolean containsAll(List<Object> wanted, List<Object> candidates, boolean candidatesAreFilters) {
        List<Object> left = new ArrayList<>(candidates);
        outer:
        for (Object value : wanted) {
            for (Iterator<Object> it = left.iterator(); it.hasNext();) {
                Object candidate = it.next();
                if (candidatesAreFilters ? deepEquals(candidate, value) : deepEquals(value, candidate)) {
                    it.remove();
                    continue outer;
                }
            }
            return false;
        }
        return true;
    }

    private static boolean matchMap(Collection f, Collection i) {
        return switch (f.mode) {
            case EXACT -> {
                if (!f.map.keySet().equals(i.map.keySet())) {
                    yield false;
                }
                for (Map.Entry<?, ?> e : f.map.entrySet()) {
                    if (!deepEquals(e.getValue(), i.map.get(e.getKey()))) {
                        yield false;
                    }
                }
                yield true;
            }
            case CONTAINS -> {
                for (Map.Entry<?, ?> e : f.map.entrySet()) {
                    if (!i.map.containsKey(e.getKey()) || !deepEquals(e.getValue(), i.map.get(e.getKey()))) {
                        yield false;
                    }
                }
                yield true;
            }
            case CONTAINED -> {
                for (Map.Entry<?, ?> e : i.map.entrySet()) {
                    if (!f.map.containsKey(e.getKey()) || !deepEquals(f.map.get(e.getKey()), e.getValue())) {
                        yield false;
                    }
                }
                yield true;
            }
        };
    }

    private enum Mode {

        EXACT,
        CONTAINS,
        CONTAINED;

        static Mode parse(Object mode) {
            if (!(mode instanceof String name)) {
                return CONTAINS;
            }
            return switch (name.toLowerCase(Locale.ROOT)) {
                case "exact" -> EXACT;
                case "contains" -> CONTAINS;
                case "contained" -> CONTAINED;
                default -> throw new IllegalArgumentException(ErrorMessage.INVALID_MATCH_MODE.formatted(name));
            };
        }
    }

    private record Collection(Mode mode, List<Object> list, Map<?, ?> map) {

        static Collection of(Object value) {
            if (value instanceof Map<?, ?> table) {
                Map<Object, Object> copy = new HashMap<>(table);
                Mode mode = Mode.parse(copy.remove("_mode"));
                return new Collection(mode, copy.isEmpty() ? Collections.emptyList() : Tables.asList(copy), copy);
            }
            if (value instanceof List<?> list) {
                return new Collection(Mode.CONTAINS, new ArrayList<>(list), null);
            }
            return null;
        }
    }
}
