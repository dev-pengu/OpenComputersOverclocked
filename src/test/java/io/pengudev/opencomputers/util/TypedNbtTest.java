package io.pengudev.opencomputers.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class TypedNbtTest {

    @Test
    void roundTrips() {
        CompoundTag tag = new CompoundTag();
        tag.putByte("b", (byte) 1);
        tag.putShort("s", (short) 2);
        tag.putInt("i", 3);
        tag.putLong("l", 4L);
        tag.putFloat("f", 5.5f);
        tag.putDouble("d", 6.5);
        tag.putString("str", "hello");
        tag.putByteArray("ba", new byte[] { 1, 2 });
        tag.putIntArray("ia", new int[] { 3, 4 });
        ListTag list = new ListTag();
        list.add(StringTag.valueOf("x"));
        tag.put("list", list);
        tag.put("nested", new CompoundTag());

        Map<String, Object> typed = TypedNbt.toTypedMap(tag);
        assertEquals((int) Tag.TAG_COMPOUND, typed.get("type"));
        assertEquals(tag, TypedNbt.fromTypedMap(typed));
    }

    @Test
    void acceptsLuaShapedTables() {
        // As from Lua: numbers are doubles, sequences are maps by index with table.pack's n.
        Map<Object, Object> typed = Map.of("type", 10.0, "value", Map.of(
                "list", Map.of("type", 9.0, "value", Map.of(
                        1.0, Map.of("type", 3.0, "value", 7.0),
                        2.0, Map.of("type", 3.0, "value", 8.0),
                        "n", 2.0)),
                "name", Map.of("type", 8.0, "value", "test".getBytes())));

        CompoundTag tag = (CompoundTag) TypedNbt.fromTypedMap(typed);
        assertEquals(7, tag.getList("list", Tag.TAG_INT).getInt(0));
        assertEquals(8, tag.getList("list", Tag.TAG_INT).getInt(1));
        assertEquals("test", tag.getString("name"));
    }

    @Test
    void rejectsBadTables() {
        assertThrows(IllegalArgumentException.class, () -> TypedNbt.fromTypedMap(Map.of("value", 1)));
        assertThrows(IllegalArgumentException.class, () -> TypedNbt.fromTypedMap(Map.of("type", 99, "value", 1)));
        assertThrows(IllegalArgumentException.class, () -> TypedNbt.fromTypedMap(Map.of("type", 3)));
    }
}
