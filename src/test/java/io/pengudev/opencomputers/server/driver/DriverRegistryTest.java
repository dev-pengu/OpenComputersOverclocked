package io.pengudev.opencomputers.server.driver;

import io.pengudev.opencomputers.api.driver.Converter;
import io.pengudev.opencomputers.api.prefab.AbstractValue;

import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class DriverRegistryTest {

    private final DriverRegistry registry = new DriverRegistry();

    record Point(int x, int y) {}

    @Test
    void simpleValuesPassThrough() {
        AbstractValue value = new AbstractValue();
        byte[] bytes = { 1, 2 };
        int[] ints = { 3 };
        Object[] result = registry.convert(new Object[] { true, (byte) 1, 'c', (short) 2, 3, 4L, 5f, 6.0, "s", bytes,
                ints, value, null });

        assertEquals(List.of(true, (byte) 1, 'c', (short) 2, 3, 4L, 5f, 6.0, "s"), Arrays.asList(result).subList(0, 9));
        assertSame(bytes, result[9]);
        assertSame(ints, result[10]);
        assertSame(value, result[11]);
        assertNull(result[12]);
        assertNull(registry.convert((Object[]) null));
    }

    @Test
    void otherNumbersBecomeDoubles() {
        assertEquals(1.5, registry.convert(new java.math.BigDecimal("1.5")));
    }

    @Test
    void collectionsAndArraysBecomeObjectArrays() {
        Object converted = registry.convert(List.of(1, List.of("a", "b"), new Object[] { 2.0 }));

        Object[] array = assertInstanceOf(Object[].class, converted);
        assertEquals(1, array[0]);
        assertArrayEquals(new Object[] { "a", "b" }, (Object[]) array[1]);
        assertArrayEquals(new Object[] { 2.0 }, (Object[]) array[2]);
    }

    @Test
    void mapsAreConvertedRecursively() {
        Map<String, Object> input = new LinkedHashMap<>();
        input.put("list", List.of(1, 2));
        input.put("nested", Map.of("k", Set.of("v")));

        Map<?, ?> result = assertInstanceOf(Map.class, registry.convert(input));

        assertArrayEquals(new Object[] { 1, 2 }, (Object[]) result.get("list"));
        Map<?, ?> nested = (Map<?, ?>) result.get("nested");
        assertArrayEquals(new Object[] { "v" }, (Object[]) nested.get("k"));
    }

    @Test
    void unknownValuesUseConvertersOrFallBackToString() {
        assertEquals("Point[x=1, y=2]", registry.convert(new Point(1, 2)));

        registry.add((Converter) value -> value instanceof Point p ?
                new HashMap<>(Map.of("x", p.x(), "y", p.y(), "tags", List.of("a"))) : null);
        Map<?, ?> converted = assertInstanceOf(Map.class, registry.convert(new Point(1, 2)));

        assertEquals(1, converted.get("x"));
        assertEquals(2, converted.get("y"));
        assertArrayEquals(new Object[] { "a" }, (Object[]) converted.get("tags"), "converter output is converted too");
    }

    @Test
    void flattenReplacesValueWithSingleEntry() {
        registry.add((Converter) value -> value instanceof Point p ? Map.of("oc:flatten", p.x() + p.y()) : null);

        assertEquals(3, registry.convert(new Point(1, 2)));
    }

    @Test
    void failingConvertersAreSkipped() {
        registry.add((Converter) value -> {
            throw new IllegalStateException("expected by test");
        });
        registry.add((Converter) value -> Map.of("ok", true));

        Map<?, ?> converted = assertInstanceOf(Map.class, registry.convert(new Point(0, 0)));
        assertEquals(true, converted.get("ok"));
    }

    @Test
    void cyclicMapsTerminate() {
        Map<String, Object> map = new HashMap<>();
        map.put("self", map);

        Map<?, ?> converted = assertInstanceOf(Map.class, registry.convert(map));

        assertSame(converted, converted.get("self"));
    }

    @Test
    void sharedValuesAreConvertedOnce() {
        List<Integer> shared = List.of(1);

        Object[] result = registry.convert(new Object[] { shared, shared });

        assertSame(result[0], result[1]);
    }

    @Test
    void registrationIsDeduplicatedAndLockable() {
        Converter converter = value -> null;
        registry.add(converter);
        registry.add(converter);
        registry.lock();

        assertThrows(IllegalStateException.class, () -> registry.add((Converter) value -> null));
    }

    @Test
    void driverLookupsHandleMissingStacks() {
        assertNull(registry.driverFor(null));
        assertNull(registry.driverFor(null, io.pengudev.opencomputers.api.network.EnvironmentHost.class));
        assertTrue(registry.itemDrivers().isEmpty());
    }

    @Test
    void cleanNameMakesValidIdentifiers() {
        assertEquals("some_block", CompoundBlockDriver.cleanName("Some Block"));
        assertEquals("_1chest", CompoundBlockDriver.cleanName("1chest"));
        assertEquals("mod_thing", CompoundBlockDriver.cleanName("mod:thing"));
        assertEquals("component", CompoundBlockDriver.cleanName(""));
    }
}
