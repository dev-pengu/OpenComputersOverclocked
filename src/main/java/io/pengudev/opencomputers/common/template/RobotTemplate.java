package io.pengudev.opencomputers.common.template;

import io.pengudev.opencomputers.api.driver.item.Inventory;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.internal.Robot;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.common.inventory.InventorySlots;
import io.pengudev.opencomputers.common.item.data.RobotData;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PowerConfig;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** Robots, from computer cases, tiers 1 to 3 and creative, with the original's slots. */
public final class RobotTemplate extends ComputerTemplate {

    private static final AssemblerTemplates.SlotSpec NONE = AssemblerTemplates.SlotSpec.NONE;

    private final int tier;
    private final Supplier<net.minecraft.world.item.Item> caseItem;
    private final List<AssemblerTemplates.SlotSpec> containers;
    private final List<AssemblerTemplates.SlotSpec> upgrades;
    private final List<AssemblerTemplates.SlotSpec> components;

    private RobotTemplate(int tier, Supplier<net.minecraft.world.item.Item> caseItem, int[] containerTiers,
                          int[] upgradeTiers, List<AssemblerTemplates.SlotSpec> components) {
        this.tier = tier;
        this.caseItem = caseItem;
        this.containers = AssemblerTemplates.slots(Slot.OCSlot.Container, Robot.class, containerTiers);
        this.upgrades = AssemblerTemplates.slots(Slot.OCSlot.Upgrade, Robot.class, upgradeTiers);
        this.components = components;
    }

    private static AssemblerTemplates.SlotSpec spec(Slot kind, int tier) {
        return new AssemblerTemplates.SlotSpec(kind, tier, Robot.class);
    }

    public static void register() {
        Slot card = Slot.OCSlot.Card;
        Slot cpu = Slot.OCSlot.CPU;
        Slot memory = Slot.OCSlot.Memory;
        Slot eeprom = Slot.OCSlot.EEPROM;
        Slot hdd = Slot.OCSlot.HDD;
        int any = InventorySlots.ANY_TIER;
        AssemblerTemplates.register(new RobotTemplate(0, () -> OCBlocks.CASE_0.get().asItem(), new int[] { 1, 0, 0 },
                new int[] { 0, 0, 0 },
                Arrays.asList(spec(card, 0), NONE, NONE, spec(cpu, 0), spec(memory, 0), spec(memory, 0),
                        spec(eeprom, any), spec(hdd, 0))));
        AssemblerTemplates.register(new RobotTemplate(1, () -> OCBlocks.CASE_1.get().asItem(), new int[] { 2, 1, 0 },
                new int[] { 1, 1, 1, 0, 0, 0 },
                Arrays.asList(spec(card, 1), spec(card, 0), NONE, spec(cpu, 1), spec(memory, 1), spec(memory, 1),
                        spec(eeprom, any), spec(hdd, 1))));
        AssemblerTemplates.register(new RobotTemplate(2, () -> OCBlocks.CASE_2.get().asItem(), new int[] { 2, 1, 1 },
                new int[] { 2, 2, 2, 1, 1, 1, 0, 0, 0 },
                Arrays.asList(spec(card, 2), spec(card, 1), spec(card, 1), spec(cpu, 2), spec(memory, 2),
                        spec(memory, 2), spec(eeprom, any), spec(hdd, 2), spec(hdd, 1))));
        AssemblerTemplates.register(new RobotTemplate(3, () -> OCBlocks.CASE_3.get().asItem(), new int[] { 2, 2, 2 },
                new int[] { 2, 2, 2, 2, 2, 2, 2, 2, 2 },
                Arrays.asList(spec(card, 2), spec(card, 2), spec(card, 2), spec(cpu, 2), spec(memory, 2),
                        spec(memory, 2), spec(eeprom, any), spec(hdd, 2), spec(hdd, 2))));
    }

    @Override
    public boolean select(ItemStack stack) {
        return stack.is(caseItem.get());
    }

    @Override
    protected Class<? extends EnvironmentHost> hostClass() {
        return Robot.class;
    }

    @Override
    protected int caseTier(Container inventory) {
        return select(inventory.getItem(0)) ? tier : -1;
    }

    @Override
    protected Map<String, Predicate<Container>> suggestedComponents() {
        Map<String, Predicate<Container>> result = new LinkedHashMap<>();
        result.put("bios", inventory -> exists(inventory, stack -> stack.is(OCItems.EEPROM.get())));
        result.put("screen", inventory -> exists(inventory, stack -> stack.is(OCBlocks.SCREEN_0.get().asItem())));
        result.put("keyboard", inventory -> exists(inventory, stack -> stack.is(OCBlocks.KEYBOARD.get().asItem())));
        result.put("graphics_card", inventory -> exists(inventory, stack -> stack.is(OCItems.GRAPHICS_CARD_0.get()) ||
                stack.is(OCItems.GRAPHICS_CARD_1.get()) || stack.is(OCItems.GRAPHICS_CARD_2.get()) ||
                stack.is(OCItems.APU0.get()) || stack.is(OCItems.APU1.get()) || stack.is(OCItems.APU2.get())));
        result.put("inventory", inventory -> exists(inventory, stack -> driverFor(stack) instanceof Inventory));
        result.put("os", this::hasFileSystem);
        return result;
    }

    @Override
    public AssemblerTemplates.Result assemble(Container inventory) {
        RobotData data = new RobotData();
        data.tier = tier;
        data.name = RobotData.randomName();
        PowerConfig power = ConfigModules.get(PowerConfig.class);
        data.robotEnergy = (int) power.robotBuffer;
        data.totalEnergy = data.robotEnergy;
        for (int slot = 1; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (slot <= AssemblerTemplates.CONTAINER_SLOTS) {
                data.containers.add(stack.copy());
            } else {
                data.components.add(stack.copy());
            }
        }
        double energy = power.robotAssemblyBase + complexity(inventory) * power.robotAssemblyComplexity;
        return new AssemblerTemplates.Result(data.createItemStack(), energy);
    }

    @Override
    public List<AssemblerTemplates.SlotSpec> containerSlots() {
        return containers;
    }

    @Override
    public List<AssemblerTemplates.SlotSpec> upgradeSlots() {
        return upgrades;
    }

    @Override
    public List<AssemblerTemplates.SlotSpec> componentSlots() {
        return components;
    }
}
