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

    private InventorySlots() {}

    public static List<SlotInfo> computer(int tier) {
        return COMPUTER.get(Math.max(0, Math.min(COMPUTER.size() - 1, tier)));
    }
}
