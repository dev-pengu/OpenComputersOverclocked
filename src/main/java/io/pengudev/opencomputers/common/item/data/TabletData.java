package io.pengudev.opencomputers.common.item.data;

import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.common.template.IDisassembleable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * What a tablet is made of and its state, kept in its item: its components (the first is its
 * screen), its container, tier, energy and whether it's running.
 */
public final class TabletData implements IDisassembleable {

    public static final String TAG_ITEMS = "oc:items";
    public static final String TAG_RUNNING = "oc:isRunning";
    public static final String TAG_ENERGY = "oc:energy";
    public static final String TAG_MAX_ENERGY = "oc:maxEnergy";
    public static final String TAG_TIER = "oc:tier";
    public static final String TAG_CONTAINER = "oc:container";
    public static final String TAG_CONTAINER_CONTENT = "oc:containerContent";
    private static final String TAG_COMPONENT = "oc:component";

    public final List<ItemStack> items = new ArrayList<>();
    public ItemStack container = ItemStack.EMPTY;
    public ItemStack containerContent = ItemStack.EMPTY;
    public boolean isRunning;
    public double energy;
    public double maxEnergy;
    public int tier;

    public TabletData() {}

    public TabletData(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null) {
            load(tag);
        }
    }

    public void load(CompoundTag nbt) {
        items.clear();
        ListTag list = nbt.getList(TAG_ITEMS, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag slot = list.getCompound(i);
            int index = slot.getByte("slot");
            while (items.size() <= index) {
                items.add(ItemStack.EMPTY);
            }
            items.set(index, ItemStack.of(slot.getCompound("item")));
        }
        isRunning = nbt.getBoolean(TAG_RUNNING);
        energy = nbt.getDouble(TAG_ENERGY);
        maxEnergy = nbt.getDouble(TAG_MAX_ENERGY);
        tier = nbt.getInt(TAG_TIER);
        container = nbt.contains(TAG_CONTAINER) ? ItemStack.of(nbt.getCompound(TAG_CONTAINER)) : ItemStack.EMPTY;
        containerContent = nbt.contains(TAG_CONTAINER_CONTENT) ?
                ItemStack.of(nbt.getCompound(TAG_CONTAINER_CONTENT)) : ItemStack.EMPTY;
    }

    public void save(CompoundTag nbt) {
        ListTag list = new ListTag();
        for (int i = 0; i < items.size(); i++) {
            if (!items.get(i).isEmpty()) {
                CompoundTag slot = new CompoundTag();
                slot.putByte("slot", (byte) i);
                slot.put("item", items.get(i).save(new CompoundTag()));
                list.add(slot);
            }
        }
        nbt.put(TAG_ITEMS, list);
        nbt.putBoolean(TAG_RUNNING, isRunning);
        nbt.putDouble(TAG_ENERGY, energy);
        nbt.putDouble(TAG_MAX_ENERGY, maxEnergy);
        nbt.putInt(TAG_TIER, tier);
        if (containerContent.isEmpty()) {
            nbt.remove(TAG_CONTAINER_CONTENT);
        } else {
            nbt.put(TAG_CONTAINER_CONTENT, containerContent.save(new CompoundTag()));
        }
        if (container.isEmpty()) {
            nbt.remove(TAG_CONTAINER);
        } else {
            nbt.put(TAG_CONTAINER, container.save(new CompoundTag()));
        }
    }

    public void save(ItemStack stack) {
        save(stack.getOrCreateTag());
    }

    public void saveStatus(ItemStack stack) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putBoolean(TAG_RUNNING, isRunning);
        tag.putDouble(TAG_ENERGY, energy);
        tag.putDouble(TAG_MAX_ENERGY, maxEnergy);
    }

    public static CompoundTag machineTag(ItemStack stack) {
        return stack.getOrCreateTag();
    }

    public static CompoundTag componentState(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? new CompoundTag() : tag.getCompound(TAG_COMPONENT);
    }

    public static void setComponentState(ItemStack stack, CompoundTag state) {
        stack.getOrCreateTag().put(TAG_COMPONENT, state);
    }

    @Override
    public List<ItemStack> getParts() {
        List<ItemStack> parts = new ArrayList<>();
        parts.add(new ItemStack(IDisassembleable.byTier(tier, OCItems.TABLET_CASE_0, OCItems.TABLET_CASE_1,
                OCItems.TABLET_CASE_3, OCItems.TABLET_CASE_3)));
        parts.add(container);
        parts.add(containerContent);
        parts.addAll(items.subList(Math.min(1, items.size()), items.size()));
        parts.removeIf(ItemStack::isEmpty);
        return parts;
    }
}
