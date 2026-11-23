package io.pengudev.opencomputers.common.template;

import io.pengudev.opencomputers.api.driver.item.Slot;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

class AssemblerTemplatesTest {

    private static final AssemblerTemplates.SlotSpec CARD = new AssemblerTemplates.SlotSpec(Slot.OCSlot.Card, 1,
            null);
    private static final AssemblerTemplates.SlotSpec UPGRADE = new AssemblerTemplates.SlotSpec(Slot.OCSlot.Upgrade,
            2, null);
    private static final AssemblerTemplates.SlotSpec CONTAINER = new AssemblerTemplates.SlotSpec(
            Slot.OCSlot.Container, 0, null);

    private static final AssemblerTemplates.Template TEMPLATE = new AssemblerTemplates.Template() {

        @Override
        public boolean select(ItemStack stack) {
            return false;
        }

        @Override
        public AssemblerTemplates.Validation validate(Container inventory) {
            return null;
        }

        @Override
        public AssemblerTemplates.Result assemble(Container inventory) {
            return null;
        }

        @Override
        public List<AssemblerTemplates.SlotSpec> containerSlots() {
            return List.of(CONTAINER);
        }

        @Override
        public List<AssemblerTemplates.SlotSpec> upgradeSlots() {
            return List.of(UPGRADE, UPGRADE);
        }

        @Override
        public List<AssemblerTemplates.SlotSpec> componentSlots() {
            return Arrays.asList(CARD, null, CARD);
        }
    };

    @Test
    void mapsAssemblerSlotsToTemplateSlots() {
        assertEquals(22, AssemblerTemplates.SIZE);
        assertSame(AssemblerTemplates.SlotSpec.NONE, AssemblerTemplates.slot(TEMPLATE, 0));
        assertSame(CONTAINER, AssemblerTemplates.slot(TEMPLATE, 1));
        assertSame(AssemblerTemplates.SlotSpec.NONE, AssemblerTemplates.slot(TEMPLATE, 2));
        assertSame(UPGRADE, AssemblerTemplates.slot(TEMPLATE, 4));
        assertSame(UPGRADE, AssemblerTemplates.slot(TEMPLATE, 5));
        assertSame(AssemblerTemplates.SlotSpec.NONE, AssemblerTemplates.slot(TEMPLATE, 6));
        assertSame(CARD, AssemblerTemplates.slot(TEMPLATE, 13));
        assertSame(AssemblerTemplates.SlotSpec.NONE, AssemblerTemplates.slot(TEMPLATE, 14));
        assertSame(CARD, AssemblerTemplates.slot(TEMPLATE, 15));
        assertSame(AssemblerTemplates.SlotSpec.NONE, AssemblerTemplates.slot(TEMPLATE, 21));
        assertSame(AssemblerTemplates.SlotSpec.NONE, AssemblerTemplates.slot(TEMPLATE, 22));
        assertFalse(AssemblerTemplates.SlotSpec.NONE.isEnabled());
    }
}
