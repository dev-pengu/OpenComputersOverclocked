package io.pengudev.opencomputers.common.template;

import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.internal.Microcontroller;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.common.inventory.InventorySlots;
import io.pengudev.opencomputers.common.item.data.MicrocontrollerData;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PowerConfig;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** Microcontrollers, from their cases, tiers 1, 2 and creative. */
public final class MicrocontrollerTemplate extends ComputerTemplate {

    private static final AssemblerTemplates.SlotSpec NONE = AssemblerTemplates.SlotSpec.NONE;

    private final int tier;
    private final Supplier<net.minecraft.world.item.Item> caseItem;
    private final List<AssemblerTemplates.SlotSpec> upgrades;
    private final List<AssemblerTemplates.SlotSpec> components;
    private final int maxComplexity;

    private MicrocontrollerTemplate(int tier, Supplier<net.minecraft.world.item.Item> caseItem, int maxComplexity,
                                    int[] upgradeTiers, List<AssemblerTemplates.SlotSpec> components) {
        this.tier = tier;
        this.caseItem = caseItem;
        this.maxComplexity = maxComplexity;
        this.upgrades = AssemblerTemplates.slots(Slot.OCSlot.Upgrade, Microcontroller.class, upgradeTiers);
        this.components = components;
    }

    private static AssemblerTemplates.SlotSpec spec(Slot kind, int tier) {
        return new AssemblerTemplates.SlotSpec(kind, tier, Microcontroller.class);
    }

    public static void register() {
        Slot card = Slot.OCSlot.Card;
        Slot cpu = Slot.OCSlot.CPU;
        Slot memory = Slot.OCSlot.Memory;
        Slot eeprom = Slot.OCSlot.EEPROM;
        int any = InventorySlots.ANY_TIER;
        AssemblerTemplates.register(new MicrocontrollerTemplate(0, OCItems.MICROCONTROLLER_CASE_0::get, 4,
                new int[] { 1 },
                Arrays.asList(spec(card, 0), spec(card, 0), NONE, spec(cpu, 0), spec(memory, 0), NONE,
                        spec(eeprom, any))));
        AssemblerTemplates.register(new MicrocontrollerTemplate(1, OCItems.MICROCONTROLLER_CASE_1::get, 5,
                new int[] { 2 },
                Arrays.asList(spec(card, 1), spec(card, 0), NONE, spec(cpu, 0), spec(memory, 0), spec(memory, 0),
                        spec(eeprom, any))));
        AssemblerTemplates.register(new MicrocontrollerTemplate(3, OCItems.MICROCONTROLLER_CASE_3::get, 9001,
                new int[] { 2, 2, 2, 2, 2, 2, 2, 2, 2 },
                Arrays.asList(spec(card, 2), spec(card, 2), spec(card, 2), spec(cpu, 2), spec(memory, 2),
                        spec(memory, 2), spec(eeprom, any))));
    }

    @Override
    public boolean select(ItemStack stack) {
        return stack.is(caseItem.get());
    }

    @Override
    protected Class<? extends EnvironmentHost> hostClass() {
        return Microcontroller.class;
    }

    @Override
    protected int caseTier(Container inventory) {
        return select(inventory.getItem(0)) ? tier : -1;
    }

    @Override
    protected int maxComplexity(Container inventory) {
        return maxComplexity;
    }

    @Override
    protected Map<String, Predicate<Container>> suggestedComponents() {
        Map<String, Predicate<Container>> result = new LinkedHashMap<>();
        result.put("bios", inventory -> exists(inventory, stack -> stack.is(OCItems.EEPROM.get())));
        return result;
    }

    @Override
    public AssemblerTemplates.Result assemble(Container inventory) {
        MicrocontrollerData data = new MicrocontrollerData();
        data.tier = tier;
        data.components.clear();
        data.components.addAll(new ArrayList<>(parts(inventory).stream().map(ItemStack::copy).toList()));
        if (data.components.stream().noneMatch(stack -> stack.is(OCItems.EEPROM.get()))) {
            data.components.add(ItemStack.EMPTY);
        }
        PowerConfig power = ConfigModules.get(PowerConfig.class);
        data.storedEnergy = (int) power.microcontrollerBuffer;
        double energy = power.microcontrollerAssemblyBase +
                complexity(inventory) * power.microcontrollerAssemblyComplexity;
        return new AssemblerTemplates.Result(data.createItemStack(), energy);
    }

    @Override
    public List<AssemblerTemplates.SlotSpec> containerSlots() {
        return List.of();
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
