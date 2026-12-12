package io.pengudev.opencomputers.common.template;

import io.pengudev.opencomputers.api.driver.item.Inventory;
import io.pengudev.opencomputers.api.driver.item.Slot.OCSlot;
import io.pengudev.opencomputers.api.internal.Robot;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.common.inventory.InventorySlots;
import io.pengudev.opencomputers.common.item.data.RobotData;
import io.pengudev.opencomputers.common.registry.OCBlocks;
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

/** Robots, from computer cases, tiers 1 to 3 and creative, with the original's slots. */
public final class RobotTemplate extends ComputerTemplate {

    private final int tier;
    private final Supplier<net.minecraft.world.item.Item> caseItem;
    private final List<Template.SlotSpec> containers;
    private final List<Template.SlotSpec> upgrades;
    private final List<Template.SlotSpec> components;

    private RobotTemplate(int tier, Supplier<net.minecraft.world.item.Item> caseItem,
                          List<Template.SlotSpec> containers,
                          List<Template.SlotSpec> upgrades, List<Template.SlotSpec> components) {
        this.tier = tier;
        this.caseItem = caseItem;
        this.containers = containers;
        this.upgrades = upgrades;
        this.components = components;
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
    public Template.Result assemble(Container inventory) {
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
            if (slot <= Template.CONTAINER_SLOTS) {
                data.containers.add(stack.copy());
            } else {
                data.components.add(stack.copy());
            }
        }
        double energy = power.robotAssemblyBase + complexity(inventory) * power.robotAssemblyComplexity;
        return new Template.Result(data.createItemStack(), energy);
    }

    @Override
    public List<Template.SlotSpec> containerSlots() {
        return containers;
    }

    @Override
    public List<Template.SlotSpec> upgradeSlots() {
        return upgrades;
    }

    @Override
    public List<Template.SlotSpec> componentSlots() {
        return components;
    }

    public static Builder builder(int tier, Supplier<net.minecraft.world.item.Item> caseItem) {
        return new Builder(tier, caseItem);
    }

    public static final class Builder implements Template.Builder<RobotTemplate> {

        private final int tier;
        private final Supplier<net.minecraft.world.item.Item> caseItem;
        private final List<Integer> containerTiers = new ArrayList<>();
        private final List<Integer> upgradeTiers = new ArrayList<>();
        private final List<Template.SlotSpec> components;

        public Builder(int tier, Supplier<net.minecraft.world.item.Item> caseItem) {
            this.tier = tier;
            this.caseItem = caseItem;
            this.components = Arrays.asList(new Template.SlotSpec[9]);
        }

        @Override
        public Class<? extends EnvironmentHost> getEnvironmentHost() {
            return Robot.class;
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

        public Builder withContainerSlot(int tier) {
            this.containerTiers.add(tier);
            return this;
        }

        public Builder withContainerSlots(int... tiers) {
            for (int tier : tiers) {
                this.containerTiers.add(tier);
            }
            return this;
        }

        public Builder withCardSlots(
                                     Triplet<Integer, Integer, Integer> cardTiers) {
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

        public Builder withHdd(Tuple<Integer, Integer> hddTiers) {
            this.components.set(7, optionalSlotSpec(OCSlot.HDD, hddTiers.getA()));
            this.components.set(8, optionalSlotSpec(OCSlot.HDD, hddTiers.getB()));
            return this;
        }

        public RobotTemplate build() {
            this.components.set(6, spec(OCSlot.EEPROM, InventorySlots.ANY_TIER));
            return new RobotTemplate(
                    tier,
                    caseItem,
                    slots(OCSlot.Container, containerTiers.stream().mapToInt(Integer::intValue).toArray()),
                    slots(OCSlot.Upgrade, upgradeTiers.stream().mapToInt(Integer::intValue).toArray()),
                    components);
        }
    }
}
