package io.pengudev.opencomputers.common.template;

import io.pengudev.opencomputers.common.inventory.ServerItemInventory;
import io.pengudev.opencomputers.common.item.NavigationUpgradeItem;
import io.pengudev.opencomputers.common.item.data.DroneData;
import io.pengudev.opencomputers.common.item.data.MicrocontrollerData;
import io.pengudev.opencomputers.common.item.data.RobotData;
import io.pengudev.opencomputers.common.item.data.TabletData;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.common.registry.OCItems;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiFunction;
import java.util.function.Predicate;

public final class DisassemblerTemplates {

    public record Result(List<ItemStack> parts, List<ItemStack> drops) {

        public static Result of(List<ItemStack> parts) {
            return new Result(parts, List.of());
        }
    }

    /**
     * @param select      whether the template is for the item
     * @param disassemble the item's parts, given the item and its recipe's ingredients (which may be empty)
     */
    public record Template(Predicate<ItemStack> select, BiFunction<ItemStack, List<ItemStack>, Result> disassemble) {}

    private static final List<Template> TEMPLATES = new CopyOnWriteArrayList<>();

    private DisassemblerTemplates() {}

    public static void register(Template template) {
        TEMPLATES.add(template);
    }

    public static Optional<Template> select(ItemStack stack) {
        return TEMPLATES.stream().filter(template -> template.select().test(stack)).findFirst();
    }

    public static void registerDefaults() {
        register(new Template(stack -> stack.is(OCBlocks.ROBOT.get().asItem()), (stack, ingredients) -> {
            RobotData data = new RobotData(stack);
            List<ItemStack> parts = new ArrayList<>();
            parts.add(new ItemStack(byTier(data.tier, OCBlocks.CASE_0.get(), OCBlocks.CASE_1.get(),
                    OCBlocks.CASE_2.get(), OCBlocks.CASE_3.get())));
            parts.addAll(data.containers);
            parts.addAll(data.components);
            return Result.of(parts);
        }));
        register(new Template(stack -> stack.is(OCItems.DRONE.get()), (stack, ingredients) -> {
            DroneData data = new DroneData(stack);
            return Result.of(withCase(byTier(data.tier, OCItems.DRONE_CASE_0.get(), OCItems.DRONE_CASE_1.get(),
                    OCItems.DRONE_CASE_3.get(), OCItems.DRONE_CASE_3.get()), data.components));
        }));
        register(new Template(stack -> stack.is(OCBlocks.MICROCONTROLLER.get().asItem()), (stack, ingredients) -> {
            MicrocontrollerData data = new MicrocontrollerData(stack);
            return Result.of(withCase(byTier(data.tier, OCItems.MICROCONTROLLER_CASE_0.get(),
                    OCItems.MICROCONTROLLER_CASE_1.get(), OCItems.MICROCONTROLLER_CASE_3.get(),
                    OCItems.MICROCONTROLLER_CASE_3.get()), data.components));
        }));
        register(new Template(stack -> stack.is(OCItems.TABLET.get()), (stack, ingredients) -> {
            TabletData data = new TabletData(stack);
            List<ItemStack> parts = new ArrayList<>();
            parts.add(new ItemStack(byTier(data.tier, OCItems.TABLET_CASE_0.get(), OCItems.TABLET_CASE_1.get(),
                    OCItems.TABLET_CASE_3.get(), OCItems.TABLET_CASE_3.get())));
            parts.add(data.container);
            parts.add(data.containerContent);
            parts.addAll(data.items.subList(Math.min(1, data.items.size()), data.items.size()));
            parts.removeIf(ItemStack::isEmpty);
            return Result.of(parts);
        }));
        register(new Template(stack -> stack.is(OCItems.SERVER_0.get()) || stack.is(OCItems.SERVER_1.get()) ||
                stack.is(OCItems.SERVER_2.get()) || stack.is(OCItems.SERVER_3.get()), (stack, ingredients) -> {
                    ServerItemInventory inventory = new ServerItemInventory(stack);
                    List<ItemStack> components = new ArrayList<>();
                    for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                        if (!inventory.getItem(slot).isEmpty()) {
                            components.add(inventory.getItem(slot).copy());
                        }
                    }
                    return new Result(ingredients, components);
                }));
        register(new Template(stack -> stack.is(OCItems.NAVIGATION_UPGRADE.get()), (stack, ingredients) -> {
            ItemStack map = NavigationUpgradeItem.map(stack);
            return Result.of(ingredients.stream()
                    .map(part -> part.is(Items.FILLED_MAP) && !map.isEmpty() ? map.copy() : part)
                    .toList());
        }));
    }

    private static List<ItemStack> withCase(ItemLike caseItem, List<ItemStack> components) {
        List<ItemStack> parts = new ArrayList<>();
        parts.add(new ItemStack(caseItem));
        parts.addAll(components);
        return parts;
    }

    private static ItemLike byTier(int tier, ItemLike... items) {
        return items[Math.max(0, Math.min(items.length - 1, tier))];
    }
}
