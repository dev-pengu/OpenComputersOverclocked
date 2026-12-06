package io.pengudev.opencomputers.common.item;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ClientItemDataTest {

    private static CompoundTag componentData() {
        CompoundTag data = new CompoundTag();
        data.putString("oc:label", "disk");
        data.put("fs", new CompoundTag());
        data.put("owners", new ListTag());
        data.put("machine", new CompoundTag());
        return data;
    }

    @Test
    void stripsServerOnlyComponentDataFromNestedItems() {
        CompoundTag inner = new CompoundTag();
        inner.put(ItemTooltips.TAG_DATA, componentData());
        ListTag items = new ListTag();
        items.add(inner);
        CompoundTag stackTag = new CompoundTag();
        stackTag.put(ItemTooltips.TAG_DATA, componentData());
        stackTag.put("oc:items", items);
        CompoundTag stack = new CompoundTag();
        stack.put("tag", stackTag);

        ClientItemData.strip(stack);

        for (CompoundTag data : new CompoundTag[] {
                stackTag.getCompound(ItemTooltips.TAG_DATA), inner.getCompound(ItemTooltips.TAG_DATA) }) {
            assertEquals("disk", data.getString("oc:label"));
            assertFalse(data.contains("fs"));
            assertFalse(data.contains("owners"));
            assertFalse(data.contains("machine"));
        }
    }

    @Test
    void keepsSameNamedKeysOutsideComponentData() {
        CompoundTag tag = new CompoundTag();
        tag.put("machine", new CompoundTag());
        ClientItemData.strip(tag);
        assertTrue(tag.contains("machine"));
    }
}
