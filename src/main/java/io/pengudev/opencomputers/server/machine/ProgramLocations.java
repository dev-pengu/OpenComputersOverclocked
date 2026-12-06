package io.pengudev.opencomputers.server.machine;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;

/**
 * Known programs and the label of the (loot) disk they can be found on, so the shell can tell users where to find
 * a program they tried to run. Mappings can be global or specific to architectures.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ProgramLocations {

    private static final Map<String, Map<String, String>> ARCHITECTURE_LOCATIONS = new HashMap<>();
    private static final Map<String, String> GLOBAL_LOCATIONS = new HashMap<>();

    /**
     * @param architectures the names of the architectures the program is for; none for all architectures
     */
    public static synchronized void addMapping(String program, String label, String... architectures) {
        if (architectures == null || architectures.length == 0) {
            GLOBAL_LOCATIONS.put(program, label);
        } else {
            for (String architecture : architectures) {
                ARCHITECTURE_LOCATIONS.computeIfAbsent(architecture, key -> new HashMap<>()).put(program, label);
            }
        }
    }

    /** Program name to disk label, for the specified architecture. */
    public static synchronized Map<String, String> getMappings(String architecture) {
        Map<String, String> result = new HashMap<>(ARCHITECTURE_LOCATIONS.getOrDefault(architecture, Map.of()));
        result.putAll(GLOBAL_LOCATIONS);
        return result;
    }
}
