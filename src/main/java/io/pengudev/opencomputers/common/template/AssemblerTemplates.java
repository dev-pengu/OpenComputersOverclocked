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
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

/**
 * What the assembler can build: templates, selected by the base part in its first slot, that say which parts go
 * in its other slots, whether the parts make a valid device, and what they make.
 * <p>
 * The assembler's slots: 0 the base part, 1-3 containers, 4-12 upgrades, 13-21 components.
 */
public final class AssemblerTemplates {

    public static final int CONTAINER_SLOTS = 3;
    public static final int UPGRADE_SLOTS = 9;
    public static final int COMPONENT_SLOTS = 9;
    public static final int SIZE = 1 + CONTAINER_SLOTS + UPGRADE_SLOTS + COMPONENT_SLOTS;

    public record SlotSpec(@Nullable Slot kind, int tier, @Nullable Class<? extends EnvironmentHost> hostClass) {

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

    public record Validation(boolean valid, @Nullable Component progress, List<Component> warnings) {}

    public record Result(ItemStack stack, double energy) {}

    public interface Template {

        boolean select(ItemStack stack);

        Validation validate(Container inventory);

        Result assemble(Container inventory);

        List<SlotSpec> containerSlots();

        List<SlotSpec> upgradeSlots();

        List<SlotSpec> componentSlots();
    }

    private static final List<Template> TEMPLATES = new CopyOnWriteArrayList<>();
    private static final List<Predicate<ItemStack>> FILTERS = new CopyOnWriteArrayList<>();

    private AssemblerTemplates() {}

    public static void register(Template template) {
        TEMPLATES.add(template);
    }

    public static void addFilter(Predicate<ItemStack> filter) {
        FILTERS.add(filter);
    }

    public static Optional<Template> select(ItemStack stack) {
        if (stack.isEmpty() || !FILTERS.stream().allMatch(filter -> filter.test(stack))) {
            return Optional.empty();
        }
        return TEMPLATES.stream().filter(template -> template.select(stack)).findFirst();
    }

    public static SlotSpec slot(Template template, int index) {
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

    public static List<SlotSpec> slots(Slot kind, @Nullable Class<? extends EnvironmentHost> hostClass,
                                       int... tiers) {
        List<SlotSpec> result = new ArrayList<>();
        for (int tier : tiers) {
            result.add(new SlotSpec(kind, tier, hostClass));
        }
        return result;
    }
}
