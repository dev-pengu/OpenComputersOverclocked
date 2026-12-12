package io.pengudev.opencomputers.common.item.data;

import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.common.template.IDisassembleable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * What a microcontroller is made of, kept in its item: its tier, its components and its
 * stored energy. Components always have a last empty entry if there's no EEPROM, for swapping one in later.
 */
public final class MicrocontrollerData implements IDisassembleable {

    private static final String TAG_TIER = "oc:tier";
    private static final String TAG_COMPONENTS = "oc:components";
    private static final String TAG_STORED_ENERGY = "oc:storedEnergy";

    public int tier;
    public final List<ItemStack> components = new ArrayList<>();
    public int storedEnergy;

    public MicrocontrollerData() {
        components.add(ItemStack.EMPTY);
    }

    public MicrocontrollerData(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        load(tag == null ? new CompoundTag() : tag);
    }

    public void load(CompoundTag nbt) {
        tier = nbt.getByte(TAG_TIER);
        components.clear();
        ListTag list = nbt.getList(TAG_COMPONENTS, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            ItemStack stack = ItemStack.of(list.getCompound(i));
            if (!stack.isEmpty()) {
                components.add(stack);
            }
        }
        storedEnergy = nbt.getInt(TAG_STORED_ENERGY);
        if (components.stream().noneMatch(stack -> stack.is(OCItems.EEPROM.get()))) {
            components.add(ItemStack.EMPTY);
        }
    }

    public void save(CompoundTag nbt) {
        nbt.putByte(TAG_TIER, (byte) tier);
        ListTag list = new ListTag();
        for (ItemStack stack : components) {
            if (!stack.isEmpty()) {
                list.add(stack.save(new CompoundTag()));
            }
        }
        nbt.put(TAG_COMPONENTS, list);
        nbt.putInt(TAG_STORED_ENERGY, storedEnergy);
    }

    public ItemStack createItemStack() {
        ItemStack stack = new ItemStack(OCBlocks.MICROCONTROLLER.get());
        save(stack.getOrCreateTag());
        return stack;
    }

    @Override
    public List<ItemStack> getParts() {
        return IDisassembleable.withCase(IDisassembleable.byTier(tier, OCItems.MICROCONTROLLER_CASE_0,
                OCItems.MICROCONTROLLER_CASE_1, OCItems.MICROCONTROLLER_CASE_3,
                OCItems.MICROCONTROLLER_CASE_3), components);
    }
}
