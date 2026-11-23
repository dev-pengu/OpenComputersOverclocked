package io.pengudev.opencomputers.common.inventory;

import io.pengudev.opencomputers.api.driver.Item;
import io.pengudev.opencomputers.api.internal.Server;
import io.pengudev.opencomputers.common.item.ServerItem;
import io.pengudev.opencomputers.server.driver.DriverRegistry;

import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The components of a server that isn't in a rack, stored in its item under {@code oc:items}.
 * Servers in racks keep them in the same place, see {@link io.pengudev.opencomputers.server.component.RackServer}.
 */
public class ServerItemInventory implements Container {

    public static final String TAG_ITEMS = "oc:items";

    private final ItemStack container;
    private final NonNullList<ItemStack> items;

    public ServerItemInventory(ItemStack container) {
        this.container = container;
        items = NonNullList.withSize(InventorySlots.server(ServerItem.tier(container)).size(), ItemStack.EMPTY);
        load(container, items);
    }

    public static void load(ItemStack container, NonNullList<ItemStack> items) {
        items.replaceAll(stack -> ItemStack.EMPTY);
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

    public static void save(ItemStack container, NonNullList<ItemStack> items) {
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

    public static boolean canPlace(int tier, int slot, ItemStack stack) {
        var slots = InventorySlots.server(tier);
        if (slot < 0 || slot >= slots.size()) {
            return false;
        }
        Item driver = DriverRegistry.INSTANCE.driverFor(stack, Server.class);
        return driver != null && driver.slot(stack) == slots.get(slot).slot() &&
                driver.tier(stack) <= slots.get(slot).tier();
    }

    public ItemStack container() {
        return container;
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
        ItemStack stack = getItem(slot);
        if (!stack.isEmpty()) {
            items.set(slot, ItemStack.EMPTY);
            setChanged();
        }
        return stack;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return removeItem(slot, 1);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot >= 0 && slot < items.size()) {
            items.set(slot, stack);
            setChanged();
        }
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return stack != container && canPlace(ServerItem.tier(container), slot, stack);
    }

    @Override
    public void setChanged() {
        save(container, items);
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
