package io.pengudev.opencomputers.common.template;

import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.driver.item.Slot.OCSlot;
import io.pengudev.opencomputers.api.internal.Microcontroller;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.common.inventory.InventorySlots;
import io.pengudev.opencomputers.common.item.data.MicrocontrollerData;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PowerConfig;

import net.minecraft.util.Tuple;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

import oshi.util.tuples.Triplet;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** Microcontrollers, from their cases, tiers 1, 2 and creative. */
public final class MicrocontrollerTemplate extends ComputerTemplate {

    private final int tier;
    private final Supplier<net.minecraft.world.item.Item> caseItem;
    private final List<Template.SlotSpec> upgrades;
    private final List<Template.SlotSpec> components;
    private final int maxComplexity;

    private MicrocontrollerTemplate(
                                    int tier,
                                    Supplier<net.minecraft.world.item.Item> caseItem,
                                    int maxComplexity,
                                    List<Template.SlotSpec> upgrades,
                                    List<Template.SlotSpec> components) {
        this.tier = tier;
        this.caseItem = caseItem;
        this.maxComplexity = maxComplexity;
        this.upgrades = upgrades;
        this.components = components;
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
    public Template.Result assemble(Container inventory) {
        MicrocontrollerData data = new MicrocontrollerData();
        data.tier = tier;
        data.components.clear();
        data.components.addAll(
                new ArrayList<>(parts(inventory).stream().map(ItemStack::copy).toList()));
        if (data.components.stream().noneMatch(stack -> stack.is(OCItems.EEPROM.get()))) {
            data.components.add(ItemStack.EMPTY);
        }
        PowerConfig power = ConfigModules.get(PowerConfig.class);
        data.storedEnergy = (int) power.microcontrollerBuffer;
        double energy = power.microcontrollerAssemblyBase +
                complexity(inventory) * power.microcontrollerAssemblyComplexity;
        return new Template.Result(data.createItemStack(), energy);
    }

    @Override
    public List<Template.SlotSpec> containerSlots() {
        return List.of();
    }

    @Override
    public List<Template.SlotSpec> upgradeSlots() {
        return upgrades;
    }

    @Override
    public List<Template.SlotSpec> componentSlots() {
        return components;
    }

    public static Builder builder(int tier, Supplier<net.minecraft.world.item.Item> caseItem, int maxComplexity) {
        return new Builder(tier, caseItem, maxComplexity);
    }

    public static final class Builder implements Template.Builder<MicrocontrollerTemplate> {

        private final int tier;
        private final Supplier<net.minecraft.world.item.Item> caseItem;
        private final List<Integer> upgradeTiers = new ArrayList<>();
        private final List<Template.SlotSpec> components;
        private final int maxComplexity;

        public Builder(int tier, Supplier<net.minecraft.world.item.Item> caseItem, int maxComplexity) {
            this.tier = tier;
            this.caseItem = caseItem;
            this.maxComplexity = maxComplexity;
            this.components = Arrays.asList(new Template.SlotSpec[7]);
        }

        @Override
        public Class<? extends EnvironmentHost> getEnvironmentHost() {
            return Microcontroller.class;
        }

        @Override
        public Builder withUpgradeSlot(int tier) {
            this.upgradeTiers.add(tier);
            return this;
        }

        @Override
        public Builder withUpgradeSlots(int... tiers) {
            for (int tier : tiers) {
                this.upgradeTiers.add(tier);
            }
            return this;
        }

        public Builder withCardSlots(Triplet<Integer, Integer, Integer> cardTiers) {
            this.components.set(0, optionalSlotSpec(OCSlot.Card, cardTiers.getA()));
            this.components.set(1, optionalSlotSpec(OCSlot.Card, cardTiers.getB()));
            this.components.set(2, optionalSlotSpec(OCSlot.Card, cardTiers.getC()));
            return this;
        }

        public Builder withCpu(int tier) {
            this.components.set(3, spec(OCSlot.CPU, tier));
            return this;
        }

        public Builder withMemory(Tuple<Integer, Integer> memoryTiers) {
            this.components.set(4, optionalSlotSpec(OCSlot.Memory, memoryTiers.getA()));
            this.components.set(5, optionalSlotSpec(OCSlot.Memory, memoryTiers.getB()));
            return this;
        }

        public MicrocontrollerTemplate build() {
            this.components.set(6, spec(OCSlot.EEPROM, InventorySlots.ANY_TIER));
            return new MicrocontrollerTemplate(
                    tier,
                    caseItem,
                    maxComplexity,
                    slots(Slot.OCSlot.Upgrade, upgradeTiers.stream().mapToInt(Integer::intValue).toArray()),
                    components);
        }
    }
}
