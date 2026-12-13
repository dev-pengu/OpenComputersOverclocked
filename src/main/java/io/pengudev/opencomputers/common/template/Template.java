package io.pengudev.opencomputers.common.template;

import io.pengudev.opencomputers.api.driver.Item;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.server.driver.DriverRegistry;

import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public interface Template {

    boolean select(ItemStack stack);

    Validation validate(Container inventory);

    Result assemble(Container inventory);

    List<SlotSpec> containerSlots();

    List<SlotSpec> upgradeSlots();

    List<SlotSpec> componentSlots();

    record SlotSpec(@Nullable Slot kind, int tier, @Nullable Class<? extends EnvironmentHost> hostClass) {

        public static final SlotSpec NONE = new SlotSpec(null, -1, null);

        public boolean isEnabled() {
            return kind != null;
        }

        public boolean accepts(ItemStack stack) {
            if (kind == null || stack.isEmpty()) {
                return false;
            }
            Item driver = hostClass == null ? DriverRegistry.INSTANCE.driverFor(stack) :
                    DriverRegistry.INSTANCE.driverFor(stack, hostClass);
            return driver != null && driver.slot(stack) == kind && driver.tier(stack) <= tier;
        }
    }

    record Validation(boolean valid, @Nullable Component progress, List<Component> warnings) {}

    record Result(ItemStack stack, double energy) {}

    interface Builder<T extends Template> {

        Builder<T> withUpgradeSlot(int tier);

        Builder<T> withUpgradeSlots(int... tiers);

        T build();

        Class<? extends EnvironmentHost> getEnvironmentHost();

        default SlotSpec optionalSlotSpec(Slot kind, @Nullable Integer tier) {
            return tier == null ? SlotSpec.NONE : spec(kind, tier);
        }

        default SlotSpec spec(Slot kind, int tier) {
            return new SlotSpec(kind, tier, getEnvironmentHost());
        }

        default List<SlotSpec> slots(Slot kind, int... tiers) {
            List<SlotSpec> result = new ArrayList<>();
            for (int tier : tiers) {
                result.add(new SlotSpec(kind, tier, getEnvironmentHost()));
            }
            return result;
        }
    }

    int CONTAINER_SLOTS = 3;
    int UPGRADE_SLOTS = 9;
    int COMPONENT_SLOTS = 9;
    int SIZE = 1 + CONTAINER_SLOTS + UPGRADE_SLOTS + COMPONENT_SLOTS;

    static SlotSpec slot(Template template, int index) {
        List<SlotSpec> slots;
        int offset;
        if (index >= 1 && index < 1 + CONTAINER_SLOTS) {
            slots = template.containerSlots();
            offset = index - 1;
        } else if (index >= 1 + CONTAINER_SLOTS && index < 1 + CONTAINER_SLOTS + UPGRADE_SLOTS) {
            slots = template.upgradeSlots();
            offset = index - 1 - CONTAINER_SLOTS;
        } else if (index >= 1 + CONTAINER_SLOTS + UPGRADE_SLOTS && index < SIZE) {
            slots = template.componentSlots();
            offset = index - 1 - CONTAINER_SLOTS - UPGRADE_SLOTS;
        } else {
            return SlotSpec.NONE;
        }
        return offset < slots.size() && slots.get(offset) != null ? slots.get(offset) : SlotSpec.NONE;
    }
}
