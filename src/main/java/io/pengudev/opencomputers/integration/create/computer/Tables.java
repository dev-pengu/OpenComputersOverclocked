package io.pengudev.opencomputers.integration.create.computer;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Lua tables passed to Create's methods, which expect them like ComputerCraft passes them. */
final class Tables {

    private Tables() {}

    /**
     * A table as CC would pass it: strings as strings (OC may pass bytes), and whole number keys as integers
     * (OC may pass doubles or longs), so list entries are found by their index.
     */
    static Map<Object, Object> normalize(Map<?, ?> table) {
        Map<Object, Object> result = new HashMap<>();
        for (Map.Entry<?, ?> entry : table.entrySet()) {
            Object key = normalizeValue(entry.getKey());
            if (key instanceof Number number && number.doubleValue() == Math.rint(number.doubleValue()) &&
                    Math.abs(number.doubleValue()) <= Integer.MAX_VALUE) {
                key = number.intValue();
            }
            result.put(key, normalizeValue(entry.getValue()));
        }
        return result;
    }

    static Object normalizeValue(Object value) {
        if (value instanceof byte[] bytes) {
            return new String(bytes, StandardCharsets.UTF_8);
        }
        if (value instanceof Map<?, ?> map) {
            return normalize(map);
        }
        return value;
    }

    /** The values of a table with the keys 1 to n, or null if it has other keys. */
    static List<Object> asList(Map<?, ?> table) {
        List<Object> list = new ArrayList<>(table.size());
        for (int i = 1; i <= table.size(); i++) {
            if (!table.containsKey(i)) {
                return null;
            }
            list.add(table.get(i));
        }
        return list;
    }

    /** A list as a table with the keys 1 to n. */
    static Map<Integer, Object> list(Collection<?> values) {
        Map<Integer, Object> table = new LinkedHashMap<>();
        int i = 0;
        for (Object value : values) {
            table.put(++i, value);
        }
        return table;
    }
}
