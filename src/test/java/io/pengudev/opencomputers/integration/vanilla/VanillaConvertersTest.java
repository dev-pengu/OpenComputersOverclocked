package io.pengudev.opencomputers.integration.vanilla;

import io.pengudev.opencomputers.testutil.ServerSideExtension;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerSideExtension.class)
class VanillaConvertersTest {

    @Test
    void flattensNbt() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("i", 3);
        ListTag list = new ListTag();
        list.add(StringTag.valueOf("x"));
        tag.put("list", list);

        Map<Object, Object> converted = VanillaConverters.NBT.convert(tag);
        @SuppressWarnings("unchecked")
        Map<String, Object> flat = (Map<String, Object>) converted.get("oc:flatten");
        assertEquals(3, flat.get("i"));
        assertArrayEquals(new Object[] { "x" }, (Object[]) flat.get("list"));
        assertNull(VanillaConverters.NBT.convert("not nbt"));
    }
}
