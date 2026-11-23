package io.pengudev.opencomputers.common.template;

import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.internal.Tablet;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.common.inventory.InventorySlots;
import io.pengudev.opencomputers.common.item.data.TabletData;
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

/** Tablets, from their cases, tiers 1, 2 and creative. They get a screen built in. */
public final class TabletTemplate extends ComputerTemplate {

    private static final AssemblerTemplates.SlotSpec NONE = AssemblerTemplates.SlotSpec.NONE;

    private final int tier;
    private final Supplier<net.minecraft.world.item.Item> caseItem;
    private final List<AssemblerTemplates.SlotSpec> containers;
    private final List<AssemblerTemplates.SlotSpec> upgrades;
    private final List<AssemblerTemplates.SlotSpec> components;

    private TabletTemplate(int tier, Supplier<net.minecraft.world.item.Item> caseItem, int[] containerTiers,
                           int[] upgradeTiers, List<AssemblerTemplates.SlotSpec> components) {
        this.tier = tier;
        this.caseItem = caseItem;
        this.containers = AssemblerTemplates.slots(Slot.OCSlot.Container, Tablet.class, containerTiers);
        this.upgrades = AssemblerTemplates.slots(Slot.OCSlot.Upgrade, Tablet.class, upgradeTiers);
        this.components = components;
    }

    private static AssemblerTemplates.SlotSpec spec(Slot kind, int tier) {
        return new AssemblerTemplates.SlotSpec(kind, tier, Tablet.class);
    }

    public static void register() {
        Slot card = Slot.OCSlot.Card;
        Slot cpu = Slot.OCSlot.CPU;
        Slot memory = Slot.OCSlot.Memory;
        Slot eeprom = Slot.OCSlot.EEPROM;
        Slot hdd = Slot.OCSlot.HDD;
        int any = InventorySlots.ANY_TIER;
        AssemblerTemplates.register(new TabletTemplate(0, OCItems.TABLET_CASE_0::get, new int[0],
                new int[] { 2, 1, 0 },
                Arrays.asList(spec(card, 1), spec(card, 1), NONE, spec(cpu, 1), spec(memory, 1), spec(memory, 1),
                        spec(eeprom, any), spec(hdd, 1))));
        AssemblerTemplates.register(new TabletTemplate(1, OCItems.TABLET_CASE_1::get, new int[] { 1 },
                new int[] { 2, 1, 1 },
                Arrays.asList(spec(card, 2), spec(card, 1), NONE, spec(cpu, 2), spec(memory, 1), spec(memory, 1),
                        spec(eeprom, any), spec(hdd, 1))));
        AssemblerTemplates.register(new TabletTemplate(3, OCItems.TABLET_CASE_3::get, new int[] { 2 },
                new int[] { 2, 2, 2, 2, 2, 2, 2, 2, 2 },
                Arrays.asList(spec(card, 2), spec(card, 2), spec(card, 2), spec(cpu, 2), spec(memory, 2),
                        spec(memory, 2), spec(eeprom, any), spec(hdd, 2))));
    }

    @Override
    public boolean select(ItemStack stack) {
        return stack.is(caseItem.get());
    }

    @Override
    protected Class<? extends EnvironmentHost> hostClass() {
        return Tablet.class;
    }

    @Override
    protected int caseTier(Container inventory) {
        return select(inventory.getItem(0)) ? tier : -1;
    }

    @Override
    protected int maxComplexity(Container inventory) {
        return super.maxComplexity(inventory) / 2 + 5;
    }

    @Override
    protected Map<String, Predicate<Container>> suggestedComponents() {
        Map<String, Predicate<Container>> result = new LinkedHashMap<>();
        result.put("bios", inventory -> exists(inventory, stack -> stack.is(OCItems.EEPROM.get())));
        result.put("keyboard", inventory -> exists(inventory, stack -> stack.is(OCBlocks.KEYBOARD.get().asItem())));
        result.put("graphics_card", inventory -> exists(inventory, stack -> stack.is(OCItems.GRAPHICS_CARD_0.get()) ||
                stack.is(OCItems.GRAPHICS_CARD_1.get()) || stack.is(OCItems.GRAPHICS_CARD_2.get()) ||
                stack.is(OCItems.APU0.get()) || stack.is(OCItems.APU1.get()) || stack.is(OCItems.APU2.get())));
        result.put("os", this::hasFileSystem);
        return result;
    }

    @Override
    public AssemblerTemplates.Result assemble(Container inventory) {
        TabletData data = new TabletData();
        data.tier = tier;
        data.container = inventory.getItem(1).copy();
        data.items.add(new ItemStack(OCBlocks.SCREEN_0.get()));
        for (int slot = 2; slot < inventory.getContainerSize(); slot++) {
            if (!inventory.getItem(slot).isEmpty()) {
                data.items.add(inventory.getItem(slot).copy());
            }
        }
        PowerConfig power = ConfigModules.get(PowerConfig.class);
        data.energy = power.tabletBuffer;
        data.maxEnergy = data.energy;
        ItemStack stack = new ItemStack(OCItems.TABLET.get());
        data.save(stack);
        double energy = power.tabletAssemblyBase + complexity(inventory) * power.tabletAssemblyComplexity;
        return new AssemblerTemplates.Result(stack, energy);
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
