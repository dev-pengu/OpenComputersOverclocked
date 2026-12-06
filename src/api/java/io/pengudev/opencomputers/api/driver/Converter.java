package io.pengudev.opencomputers.api.driver;

import java.util.Map;

/**
 * A converter is a callback that can be used to transparently convert Java types to something that can be pushed to a
 * machine's architecture
 */
@FunctionalInterface
public interface Converter {

    /**
     * Converts a type to a Map. the keys and values in the resulting map will be converted in turn. If after those
     * conversions the map still contains unsupported values, they will not be retained.
     * @param value the value to convert
     * @return the converted map
     */
    Map<Object, Object> convert(Object value);
}
