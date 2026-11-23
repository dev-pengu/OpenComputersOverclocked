package io.pengudev.opencomputers.common.inventory;

import io.pengudev.opencomputers.api.driver.item.Slot;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class InventorySlotsTest {

    /** The number of positions the server GUI has for the tier, as laid out in ServerMenu. */
    private static int serverGuiSlots(int tier) {
        int vertical = Math.min(3, 1 + tier);
        return 2 + 3 * (vertical + 1) + Math.max(0, vertical - 1) + 1;
    }

    @Test
    void serversHaveTheOriginalsSlots() {
        int[] sizes = { 9, 13, 17, 17 };
        for (int tier = 0; tier < 4; tier++) {
            List<InventorySlots.SlotInfo> slots = InventorySlots.server(tier);
            assertEquals(sizes[tier], slots.size(), "tier " + tier);
            assertEquals(sizes[tier], serverGuiSlots(tier), "the GUI fits tier " + tier);
            assertEquals(1, slots.stream().filter(s -> s.slot() == Slot.OCSlot.CPU).count());
            assertEquals(Slot.OCSlot.EEPROM, slots.get(slots.size() - 1).slot(), "the EEPROM goes last");
            assertEquals(Math.min(3, tier + 1),
                    slots.stream().filter(s -> s.slot() == Slot.OCSlot.ComponentBus).count());
        }
        assertSame(InventorySlots.server(3), InventorySlots.server(7), "clamped");
    }
}
