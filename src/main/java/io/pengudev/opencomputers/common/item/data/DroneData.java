package io.pengudev.opencomputers.common.item.data;

import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.common.template.IDisassembleable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * What a drone is, kept in its item: its name, tier, the components it was assembled with (cards, CPU, memory,
 * EEPROM and upgrades) and its stored energy. The name is the item's custom name, a random one if it has none.
 */
public final class DroneData implements IDisassembleable {

    private static final String TAG_TIER = "oc:tier";
    private static final String TAG_COMPONENTS = "oc:components";
    private static final String TAG_STORED_ENERGY = "oc:storedEnergy";
    private static final String TAG_NAME = "oc:name";

    public String name = "";
    public int tier;
    public final List<ItemStack> components = new ArrayList<>();
    public int storedEnergy;

    public DroneData() {}

    public DroneData(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        load(tag == null ? new CompoundTag() : tag);
        if (stack.hasCustomHoverName()) {
            name = stack.getHoverName().getString();
        }
        if (name.isEmpty()) {
            name = RobotData.randomName();
        }
    }

    public void load(CompoundTag nbt) {
        tier = nbt.getInt(TAG_TIER);
        components.clear();
        ListTag list = nbt.getList(TAG_COMPONENTS, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            ItemStack stack = ItemStack.of(list.getCompound(i));
            if (!stack.isEmpty()) {
                components.add(stack);
            }
        }
        storedEnergy = nbt.getInt(TAG_STORED_ENERGY);
        name = nbt.getString(TAG_NAME);
    }

    public void save(CompoundTag nbt) {
        nbt.putInt(TAG_TIER, tier);
        ListTag list = new ListTag();
        for (ItemStack stack : components) {
            if (!stack.isEmpty()) {
                list.add(stack.save(new CompoundTag()));
            }
        }
        nbt.put(TAG_COMPONENTS, list);
        nbt.putInt(TAG_STORED_ENERGY, storedEnergy);
        if (!name.isEmpty()) {
            nbt.putString(TAG_NAME, name);
        }
    }

    public ItemStack createItemStack() {
        ItemStack stack = new ItemStack(OCItems.DRONE.get());
        save(stack.getOrCreateTag());
        stack.getOrCreateTag().remove(TAG_NAME);
        if (!name.isEmpty()) {
            stack.setHoverName(Component.literal(name));
        }
        return stack;
    }

    @Override
    public List<ItemStack> getParts() {
        return IDisassembleable.withCase(IDisassembleable.byTier(tier, OCItems.DRONE_CASE_0, OCItems.DRONE_CASE_1,
                OCItems.DRONE_CASE_3, OCItems.DRONE_CASE_3), components);
    }
}
