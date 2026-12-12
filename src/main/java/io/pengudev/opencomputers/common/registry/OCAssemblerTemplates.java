package io.pengudev.opencomputers.common.registry;

import io.pengudev.opencomputers.common.template.DroneTemplate;
import io.pengudev.opencomputers.common.template.MicrocontrollerTemplate;
import io.pengudev.opencomputers.common.template.RobotTemplate;
import io.pengudev.opencomputers.common.template.TabletTemplate;
import io.pengudev.opencomputers.common.template.Template;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ComputerConfig;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Tuple;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.registries.ForgeRegistries;

import oshi.util.tuples.Triplet;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import static io.pengudev.opencomputers.common.registry.OCRegistries.ASSEMBLER_TEMPLATES;

public class OCAssemblerTemplates {

    private static final List<Predicate<ItemStack>> FILTERS = new CopyOnWriteArrayList<>();

    public static final MicrocontrollerTemplate MICROCONTROLLER_0 = ASSEMBLER_TEMPLATES.register(
            key(OCItems.MICROCONTROLLER_CASE_0),
            MicrocontrollerTemplate.builder(0, OCItems.MICROCONTROLLER_CASE_0, 4)
                    .withUpgradeSlot(1)
                    .withCardSlots(new Triplet<>(0, 0, null))
                    .withCpu(0)
                    .withMemory(new Tuple<>(0, null))
                    .build());
    public static final MicrocontrollerTemplate MICROCONTROLLER_1 = ASSEMBLER_TEMPLATES.register(
            key(OCItems.MICROCONTROLLER_CASE_1),
            MicrocontrollerTemplate.builder(1, OCItems.MICROCONTROLLER_CASE_1, 5)
                    .withUpgradeSlot(2)
                    .withCardSlots(new Triplet<>(1, 0, null))
                    .withCpu(0)
                    .withMemory(new Tuple<>(0, 0))
                    .build());
    public static final MicrocontrollerTemplate MICROCONTROLLER_3 = ASSEMBLER_TEMPLATES.register(
            key(OCItems.MICROCONTROLLER_CASE_3),
            MicrocontrollerTemplate.builder(3, OCItems.MICROCONTROLLER_CASE_3, 9001)
                    .withUpgradeSlots(2, 2, 2, 2, 2, 2, 2, 2, 2)
                    .withCardSlots(new Triplet<>(2, 2, 2))
                    .withCpu(2)
                    .withMemory(new Tuple<>(2, 2))
                    .build());
    public static final DroneTemplate DRONE_0 = ASSEMBLER_TEMPLATES.register(
            key(OCItems.DRONE_CASE_0),
            DroneTemplate.builder(0, OCItems.DRONE_CASE_0, 5)
                    .withUpgradeSlots(1, 0)
                    .withCardSlots(new Triplet<>(1, 0, null))
                    .withCpu(0)
                    .withMemory(new Tuple<>(0, null))
                    .build());
    public static final DroneTemplate DRONE_1 = ASSEMBLER_TEMPLATES.register(
            key(OCItems.DRONE_CASE_1),
            DroneTemplate.builder(1, OCItems.DRONE_CASE_1, 8)
                    .withUpgradeSlots(2, 1, 0)
                    .withCardSlots(new Triplet<>(1, 1, null))
                    .withCpu(0)
                    .withMemory(new Tuple<>(0, 0))
                    .build());
    public static final DroneTemplate DRONE_3 = ASSEMBLER_TEMPLATES.register(
            key(OCItems.DRONE_CASE_3),
            DroneTemplate.builder(3, OCItems.DRONE_CASE_3, 9001)
                    .withUpgradeSlots(2, 2, 2, 2, 2, 2, 2, 2, 2)
                    .withCardSlots(new Triplet<>(2, 2, 2))
                    .withCpu(2)
                    .withMemory(new Tuple<>(2, 2))
                    .build());
    public static final RobotTemplate ROBOT_0 = ASSEMBLER_TEMPLATES.register(
            key(OCBlocks.CASE_0),
            RobotTemplate.builder(0, OCBlocks.CASE_0::asItem)
                    .withContainerSlots(1, 0, 0)
                    .withUpgradeSlots(0, 0, 0)
                    .withCardSlots(new Triplet<>(0, null, null))
                    .withCpu(0)
                    .withMemory(new Tuple<>(0, 0))
                    .withHdd(new Tuple<>(0, null))
                    .build());
    public static final RobotTemplate ROBOT_1 = ASSEMBLER_TEMPLATES.register(
            key(OCBlocks.CASE_1),
            RobotTemplate.builder(1, OCBlocks.CASE_1::asItem)
                    .withContainerSlots(2, 1, 0)
                    .withUpgradeSlots(1, 1, 1, 0, 0, 0)
                    .withCardSlots(new Triplet<>(1, 0, null))
                    .withCpu(1)
                    .withMemory(new Tuple<>(1, 1))
                    .withHdd(new Tuple<>(1, null))
                    .build());
    public static final RobotTemplate ROBOT_2 = ASSEMBLER_TEMPLATES.register(
            key(OCBlocks.CASE_2),
            RobotTemplate.builder(2, OCBlocks.CASE_2::asItem)
                    .withContainerSlots(2, 1, 1)
                    .withUpgradeSlots(2, 2, 2, 1, 1, 1, 0, 0, 0)
                    .withCardSlots(new Triplet<>(2, 1, 1))
                    .withCpu(2)
                    .withMemory(new Tuple<>(2, 2))
                    .withHdd(new Tuple<>(2, 1))
                    .build());
    public static final RobotTemplate ROBOT_3 = ASSEMBLER_TEMPLATES.register(
            key(OCBlocks.CASE_3),
            RobotTemplate.builder(3, OCBlocks.CASE_3::asItem)
                    .withContainerSlots(2, 2, 2)
                    .withUpgradeSlots(2, 2, 2, 2, 2, 2, 2, 2, 2)
                    .withCardSlots(new Triplet<>(2, 2, 2))
                    .withCpu(2)
                    .withMemory(new Tuple<>(2, 2))
                    .withHdd(new Tuple<>(2, 2))
                    .build());
    public static final TabletTemplate TABLET_0 = ASSEMBLER_TEMPLATES.register(
            key(OCItems.TABLET_CASE_0),
            TabletTemplate.builder(0, OCItems.TABLET_CASE_0)
                    .withUpgradeSlots(2, 1, 0)
                    .withCardSlots(new Triplet<>(1, 1, null))
                    .withCpu(1)
                    .withMemory(new Tuple<>(1, 1))
                    .withHdd(1)
                    .build());
    public static final TabletTemplate TABLET_1 = ASSEMBLER_TEMPLATES.register(
            key(OCItems.TABLET_CASE_1),
            TabletTemplate.builder(1, OCItems.TABLET_CASE_1)
                    .withContainerSlot(1)
                    .withUpgradeSlots(2, 1, 1)
                    .withCardSlots(new Triplet<>(2, 1, null))
                    .withCpu(2)
                    .withMemory(new Tuple<>(1, 1))
                    .withHdd(1)
                    .build());
    public static final TabletTemplate TABLET_3 = ASSEMBLER_TEMPLATES.register(
            key(OCItems.TABLET_CASE_3),
            TabletTemplate.builder(3, OCItems.TABLET_CASE_3)
                    .withContainerSlot(2)
                    .withUpgradeSlots(2, 2, 2, 2, 2, 2, 2, 2, 2)
                    .withCardSlots(new Triplet<>(2, 2, 2))
                    .withCpu(2)
                    .withMemory(new Tuple<>(2, 2))
                    .withHdd(2)
                    .build());

    public static void init() {
        FILTERS.add(stack -> !Arrays.asList(
                ConfigModules.get(ComputerConfig.class).assemblerBlacklist)
                .contains(ForgeRegistries.ITEMS.getKey(stack.getItem()).toString()));
    }

    public static Template get(ItemStack stack) {
        if (stack.isEmpty() || !FILTERS.stream().allMatch(filter -> filter.test(stack))) {
            return null;
        }
        var rl = key(stack.getItem());
        return ASSEMBLER_TEMPLATES.get(rl);
    }

    private static ResourceLocation key(ItemLike itemLike) {
        return ForgeRegistries.ITEMS.getKey(itemLike.asItem());
    }
}
