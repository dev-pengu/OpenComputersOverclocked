package io.pengudev.opencomputers.server.machine;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ArgumentsImplTest {

    @Test
    void checksTypes() {
        ArgumentsImpl args = new ArgumentsImpl(true, 3, 2.5, "text", Map.of("k", "v"));

        assertTrue(args.checkBoolean(0));
        assertEquals(3, args.checkInteger(1));
        assertEquals(2.5, args.checkDouble(2));
        assertEquals("text", args.checkString(3));
        assertEquals("v", args.checkTable(4).get("k"));
        assertEquals(5, args.count());
    }

    @Test
    void typeErrorsDescribeTheArgument() {
        ArgumentsImpl args = new ArgumentsImpl("text", null);

        assertEquals("bad argument #1 (number expected, got string)",
                assertThrows(IllegalArgumentException.class, () -> args.checkDouble(0)).getMessage());
        assertEquals("bad argument #2 (boolean expected, got nil)",
                assertThrows(IllegalArgumentException.class, () -> args.checkBoolean(1)).getMessage());
        assertEquals("bad argument #3 (string expected, got no value)",
                assertThrows(IllegalArgumentException.class, () -> args.checkString(2)).getMessage());
        assertThrows(IndexOutOfBoundsException.class, () -> args.checkAny(-1));
    }

    @Test
    void integersAreTruncatedAndClamped() {
        ArgumentsImpl args = new ArgumentsImpl(2.9, Double.POSITIVE_INFINITY, -1e20, Long.MAX_VALUE, Double.NaN);

        assertEquals(2, args.checkInteger(0));
        assertEquals(Integer.MAX_VALUE, args.checkInteger(1), "math.huge clamps (e.g. file:read(math.huge))");
        assertEquals(Integer.MIN_VALUE, args.checkInteger(2));
        assertEquals(Integer.MAX_VALUE, args.checkInteger(3));
        assertEquals(Long.MAX_VALUE, args.checkLong(1));
        assertEquals("bad argument #5 (number has no integer representation)",
                assertThrows(IllegalArgumentException.class, () -> args.checkInteger(4)).getMessage());
        assertFalse(args.isInteger(4));
        assertTrue(args.isInteger(0));
    }

    @Test
    void stringsAndByteArraysAreInterchangeable() {
        byte[] bytes = "héllo".getBytes(StandardCharsets.UTF_8);
        ArgumentsImpl args = new ArgumentsImpl(bytes, "héllo");

        assertEquals("héllo", args.checkString(0));
        assertArrayEquals(bytes, args.checkByteArray(1));
        assertTrue(args.isString(0));
        assertTrue(args.isByteArray(1));
        assertEquals("héllo", args.toArray()[0], "toArray converts byte arrays to strings");
    }

    @Test
    void optionalsUseDefaultForMissingOrNil() {
        ArgumentsImpl args = new ArgumentsImpl(null, 7);

        assertEquals(42, args.optInteger(0, 42), "nil uses the default");
        assertEquals(7, args.optInteger(1, 42));
        assertEquals("def", args.optString(2, "def"), "missing uses the default");
        assertThrows(IllegalArgumentException.class, () -> args.optString(1, "def"), "wrong type still fails");
    }

    @Test
    void invalidItemStackTablesAreRejected() {
        ArgumentsImpl args = new ArgumentsImpl(Map.of("damage", 1), Map.of("name", "not a valid id!"));

        assertFalse(args.isItemStack(0));
        assertThrows(IllegalArgumentException.class, () -> args.checkItemStack(0));
        assertThrows(IllegalArgumentException.class, () -> args.checkItemStack(1));
    }
}
