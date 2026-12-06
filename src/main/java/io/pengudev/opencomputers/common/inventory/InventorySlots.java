package io.pengudev.opencomputers.common.inventory;

import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.driver.item.Slot.OCSlot;

import java.util.List;

public final class InventorySlots {

    public static final int ANY_TIER = Integer.MAX_VALUE;

    public record SlotInfo(Slot slot, int tier) {}

    private static final List<List<SlotInfo>> COMPUTER = List.of(
            List.of(
                    new SlotInfo(OCSlot.Card, 0),
                    new SlotInfo(OCSlot.Card, 0),
                    new SlotInfo(OCSlot.Memory, 0),
                    new SlotInfo(OCSlot.HDD, 0),
                    new SlotInfo(OCSlot.CPU, 0),
                    new SlotInfo(OCSlot.Memory, 0),
                    new SlotInfo(OCSlot.EEPROM, ANY_TIER)),
            List.of(
                    new SlotInfo(OCSlot.Card, 1),
                    new SlotInfo(OCSlot.Card, 0),
                    new SlotInfo(OCSlot.Memory, 1),
                    new SlotInfo(OCSlot.Memory, 1),
                    new SlotInfo(OCSlot.HDD, 1),
                    new SlotInfo(OCSlot.HDD, 0),
                    new SlotInfo(OCSlot.CPU, 1),
                    new SlotInfo(OCSlot.EEPROM, ANY_TIER)),
            List.of(
                    new SlotInfo(OCSlot.Card, 2),
                    new SlotInfo(OCSlot.Card, 1),
                    new SlotInfo(OCSlot.Card, 1),
                    new SlotInfo(OCSlot.Memory, 2),
                    new SlotInfo(OCSlot.Memory, 2),
                    new SlotInfo(OCSlot.HDD, 2),
                    new SlotInfo(OCSlot.HDD, 1),
                    new SlotInfo(OCSlot.Floppy, 0),
                    new SlotInfo(OCSlot.CPU, 2),
                    new SlotInfo(OCSlot.EEPROM, ANY_TIER)),
            List.of(
                    new SlotInfo(OCSlot.Card, 2),
                    new SlotInfo(OCSlot.Card, 2),
                    new SlotInfo(OCSlot.Card, 2),
                    new SlotInfo(OCSlot.Memory, 2),
                    new SlotInfo(OCSlot.Memory, 2),
                    new SlotInfo(OCSlot.HDD, 2),
                    new SlotInfo(OCSlot.HDD, 2),
                    new SlotInfo(OCSlot.Floppy, 0),
                    new SlotInfo(OCSlot.CPU, 2),
                    new SlotInfo(OCSlot.EEPROM, ANY_TIER)));

    private static SlotInfo card(int tier) {
        return new SlotInfo(OCSlot.Card, tier);
    }

    private static final List<List<SlotInfo>> SERVER = List.of(
            List.of(card(1), card(1),
                    new SlotInfo(OCSlot.CPU, 1),
                    new SlotInfo(OCSlot.ComponentBus, 1),
                    new SlotInfo(OCSlot.Memory, 1), new SlotInfo(OCSlot.Memory, 1),
                    new SlotInfo(OCSlot.HDD, 1), new SlotInfo(OCSlot.HDD, 1),
                    new SlotInfo(OCSlot.EEPROM, ANY_TIER)),
            List.of(card(2), card(1),
                    new SlotInfo(OCSlot.CPU, 2),
                    new SlotInfo(OCSlot.ComponentBus, 2), new SlotInfo(OCSlot.ComponentBus, 2),
                    new SlotInfo(OCSlot.Memory, 2), new SlotInfo(OCSlot.Memory, 2),
                    new SlotInfo(OCSlot.Memory, 2),
                    new SlotInfo(OCSlot.HDD, 2), new SlotInfo(OCSlot.HDD, 2), new SlotInfo(OCSlot.HDD, 2),
                    card(1),
                    new SlotInfo(OCSlot.EEPROM, ANY_TIER)),
            List.of(card(2), card(2),
                    new SlotInfo(OCSlot.CPU, 2),
                    new SlotInfo(OCSlot.ComponentBus, 2), new SlotInfo(OCSlot.ComponentBus, 2),
                    new SlotInfo(OCSlot.ComponentBus, 2),
                    new SlotInfo(OCSlot.Memory, 2), new SlotInfo(OCSlot.Memory, 2),
                    new SlotInfo(OCSlot.Memory, 2), new SlotInfo(OCSlot.Memory, 2),
                    new SlotInfo(OCSlot.HDD, 2), new SlotInfo(OCSlot.HDD, 2), new SlotInfo(OCSlot.HDD, 2),
                    new SlotInfo(OCSlot.HDD, 2),
                    card(1), card(1),
                    new SlotInfo(OCSlot.EEPROM, ANY_TIER)),
            List.of(card(2), card(2),
                    new SlotInfo(OCSlot.CPU, 2),
                    new SlotInfo(OCSlot.ComponentBus, 2), new SlotInfo(OCSlot.ComponentBus, 2),
                    new SlotInfo(OCSlot.ComponentBus, 2),
                    new SlotInfo(OCSlot.Memory, 2), new SlotInfo(OCSlot.Memory, 2),
                    new SlotInfo(OCSlot.Memory, 2), new SlotInfo(OCSlot.Memory, 2),
                    new SlotInfo(OCSlot.HDD, 2), new SlotInfo(OCSlot.HDD, 2), new SlotInfo(OCSlot.HDD, 2),
                    new SlotInfo(OCSlot.HDD, 2),
                    card(2), card(2),
                    new SlotInfo(OCSlot.EEPROM, ANY_TIER)));

    private InventorySlots() {}

    /** The slots of servers of the tier, 3 being creative. */
    public static List<SlotInfo> server(int tier) {
        return SERVER.get(Math.max(0, Math.min(SERVER.size() - 1, tier)));
    }

    public static List<SlotInfo> computer(int tier) {
        return COMPUTER.get(Math.max(0, Math.min(COMPUTER.size() - 1, tier)));
    }
}
