package io.pengudev.opencomputers.common.registry;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.inventory.ServerItemInventory;
import io.pengudev.opencomputers.common.item.data.DroneData;
import io.pengudev.opencomputers.common.item.data.MicrocontrollerData;
import io.pengudev.opencomputers.common.item.data.NavigationUpgradeData;
import io.pengudev.opencomputers.common.item.data.RobotData;
import io.pengudev.opencomputers.common.item.data.TabletData;
import io.pengudev.opencomputers.common.template.DisassemblerTemplate;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static io.pengudev.opencomputers.common.registry.OCRegistries.DISASSEMBLER_TEMPLATES;

public class OCDisassemblerTemplates {

    public static final DisassemblerTemplate ROBOT = DISASSEMBLER_TEMPLATES.register(
            Constants.resource("robot"),
            new DisassemblerTemplate(stack -> stack.is(OCBlocks.ROBOT.asItem()), (stack, ingredients) -> {
                RobotData data = new RobotData(stack);
                return DisassemblerTemplate.Result.of(data.getParts());
            }));
    public static final DisassemblerTemplate DRONE = DISASSEMBLER_TEMPLATES.register(
            Constants.resource("drone"),
            new DisassemblerTemplate(stack -> stack.is(OCItems.DRONE.asItem()), (stack, ingredients) -> {
                DroneData data = new DroneData(stack);
                return DisassemblerTemplate.Result.of(data.getParts());
            }));
    public static final DisassemblerTemplate MICROCONTROLLER = DISASSEMBLER_TEMPLATES.register(
            Constants.resource("microcontroller"),
            new DisassemblerTemplate(stack -> stack.is(OCBlocks.MICROCONTROLLER.asItem()), (stack, ingredients) -> {
                MicrocontrollerData data = new MicrocontrollerData(stack);
                return DisassemblerTemplate.Result.of(data.getParts());
            }));
    public static final DisassemblerTemplate TABLET = DISASSEMBLER_TEMPLATES.register(
            Constants.resource("tablet"),
            new DisassemblerTemplate(stack -> stack.is(OCItems.TABLET.asItem()), (stack, ingredients) -> {
                TabletData data = new TabletData(stack);
                return DisassemblerTemplate.Result.of(data.getParts());
            }));
    public static final DisassemblerTemplate SERVER = DISASSEMBLER_TEMPLATES.register(
            Constants.resource("server"),
            new DisassemblerTemplate(
                    stack -> stack.is(OCItems.SERVER_0.asItem()) || stack.is(OCItems.SERVER_1.asItem()) ||
                            stack.is(OCItems.SERVER_2.asItem()) || stack.is(OCItems.SERVER_3.asItem()),
                    (stack, ingredients) -> {
                        ServerItemInventory inventory = new ServerItemInventory(stack);
                        List<ItemStack> components = new ArrayList<>();
                        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                            if (!inventory.getItem(slot).isEmpty()) {
                                components.add(inventory.getItem(slot).copy());
                            }
                        }
                        return new DisassemblerTemplate.Result(ingredients, components);
                    }));
    public static final DisassemblerTemplate NAVIGATION_UPGRADE = DISASSEMBLER_TEMPLATES.register(
            Constants.resource("navigation_upgrade"),
            new DisassemblerTemplate(stack -> stack.is(OCItems.NAVIGATION_UPGRADE.asItem()), (stack, ingredients) -> {
                ItemStack map = NavigationUpgradeData.map(stack);
                return DisassemblerTemplate.Result.of(ingredients.stream()
                        .map(part -> part.is(Items.FILLED_MAP) && !map.isEmpty() ? map.copy() : part)
                        .toList());
            }));

    public static void init() {}

    public static Optional<DisassemblerTemplate> get(ItemStack stack) {
        return select(ordered(), stack);
    }

    public static Optional<DisassemblerTemplate> select(List<DisassemblerTemplate> ordered, ItemStack stack) {
        for (DisassemblerTemplate template : ordered) {
            if (template.input().test(stack)) {
                return Optional.of(template);
            }
        }
        return Optional.empty();
    }

    public static List<DisassemblerTemplate> byPriority(
                                                        Collection<Map.Entry<ResourceLocation, DisassemblerTemplate>> entries) {
        return entries.stream()
                .sorted(Comparator.<Map.Entry<ResourceLocation, DisassemblerTemplate>>comparingInt(
                        entry -> entry.getValue().priority())
                        .reversed()
                        .thenComparing(Map.Entry::getKey))
                .map(Map.Entry::getValue)
                .toList();
    }

    private record Ordered(int version, List<DisassemblerTemplate> templates) {}

    private static volatile Ordered ordered;

    private static List<DisassemblerTemplate> ordered() {
        Ordered current = ordered;
        int version = DISASSEMBLER_TEMPLATES.getVersion();
        if (current == null || current.version() != version) {
            current = new Ordered(version, byPriority(DISASSEMBLER_TEMPLATES.entries()));
            ordered = current;
        }
        return current.templates();
    }
}
