package io.pengudev.opencomputers.common.inventory;

import io.pengudev.opencomputers.common.item.DatabaseUpgradeItem;

import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class DatabaseInventory implements Container {

    public static final String TAG_ITEMS = "oc:items";

    private final ItemStack container;
    private final NonNullList<ItemStack> items;
    private final Runnable onChanged;

    public DatabaseInventory(ItemStack container, Runnable onChanged) {
        this.container = container;
        this.onChanged = onChanged;
        items = NonNullList.withSize(DatabaseUpgradeItem.entries(container), ItemStack.EMPTY);
        load();
    }

    public ItemStack container() {
        return container;
    }

    public int tier() {
        return DatabaseUpgradeItem.tier(container);
    }

    private void load() {
        CompoundTag tag = container.getTag();
        if (tag == null) {
            return;
        }
        ListTag list = tag.getList(TAG_ITEMS, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            int slot = entry.getByte("slot");
            if (slot >= 0 && slot < items.size()) {
                items.set(slot, ItemStack.of(entry.getCompound("item")));
            }
        }
    }

    private void save() {
        ListTag list = new ListTag();
        for (int slot = 0; slot < items.size(); slot++) {
            if (!items.get(slot).isEmpty()) {
                CompoundTag entry = new CompoundTag();
                entry.putByte("slot", (byte) slot);
                entry.put("item", items.get(slot).save(new CompoundTag()));
                list.add(entry);
            }
        }
        if (list.isEmpty()) {
            container.removeTagKey(TAG_ITEMS);
        } else {
            container.getOrCreateTag().put(TAG_ITEMS, list);
        }
    }

    @Override
    public int getContainerSize() {
        return items.size();
    }

    @Override
    public boolean isEmpty() {
        return items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot >= 0 && slot < items.size() ? items.get(slot) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack removed = getItem(slot);
        setItem(slot, ItemStack.EMPTY);
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return removeItem(slot, 1);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot >= 0 && slot < items.size()) {
            items.set(slot, stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1));
            setChanged();
        }
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return stack != container;
    }

    @Override
    public void setChanged() {
        save();
        onChanged.run();
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void clearContent() {
        items.replaceAll(stack -> ItemStack.EMPTY);
        setChanged();
    }
}
