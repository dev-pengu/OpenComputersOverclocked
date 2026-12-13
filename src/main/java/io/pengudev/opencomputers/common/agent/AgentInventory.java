package io.pengudev.opencomputers.common.agent;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;

/**
 * An agent's inventory, as one container: its equipment first (slot 0 the tool, then the slots its
 * containers provide), then its main inventory. Only the first {@link #inventorySize()} slots of the main inventory are
 * usable, as many as its upgrades allow; the container is always its full size, so menus can bind to fixed slots.
 * <p>
 * What a change means to its host (components, signals, syncing) is up to the host, through its {@link Listener}.
 */
@MethodsReturnNonnullByDefault
public final class AgentInventory implements Container {

    public static final int TOOL_SLOT = 0;

    /** How an inventory tells its host about changes, and asks it what only the host can decide. */
    public interface Listener {

        /** Whether the stack may go into the equipment slot. */
        boolean canEquip(int slot, ItemStack stack);

        /** An equipment slot changed, after the change. Old and new may be the same stack, if its count changed. */
        void onEquipmentChanged(int slot, ItemStack old, ItemStack stack);

        /** A slot of the main inventory changed, by its index in the main inventory. */
        void onInventoryChanged(int slot);

        /**
         * Takes a stack that no longer fits: one in a main inventory slot that went away, or a tool given to an
         * agent without a tool slot that didn't fit into its inventory.
         */
        void onOverflow(ItemStack stack);

        boolean stillValid(Player player);

        void markDirty();
    }

    private final Listener listener;
    private final NonNullList<ItemStack> items;
    private final int equipmentSlots;
    private final int maxInventory;
    private int inventorySize;
    private int selectedSlot;
    private final Container equipmentView;
    private final Container mainView;

    public AgentInventory(Listener listener, int equipmentSlots, int maxInventory) {
        this.listener = listener;
        this.equipmentSlots = equipmentSlots;
        this.maxInventory = maxInventory;
        this.items = NonNullList.withSize(equipmentSlots + maxInventory, ItemStack.EMPTY);
        this.equipmentView = new View(0, false);
        this.mainView = new View(equipmentSlots, true);
    }

    // ----------------------------------------------------------------------- //
    // Layout

    public int equipmentSlots() {
        return equipmentSlots;
    }

    public int maxInventory() {
        return maxInventory;
    }

    /** The number of usable slots in the main inventory. */
    public int inventorySize() {
        return inventorySize;
    }

    /**
     * Sets how many slots of the main inventory are usable. What's in slots that aren't goes to the listener's
     * {@link Listener#onOverflow}; the selected slot is kept in range.
     */
    public void setInventorySize(int size) {
        size = Math.max(0, Math.min(maxInventory, size));
        boolean changed = size != inventorySize;
        inventorySize = size;
        for (int i = equipmentSlots + size; i < items.size(); i++) {
            ItemStack stack = items.get(i);
            if (!stack.isEmpty()) {
                items.set(i, ItemStack.EMPTY);
                listener.onOverflow(stack);
                changed = true;
            }
        }
        setSelectedSlot(selectedSlot);
        if (changed) {
            listener.markDirty();
        }
    }

    /** The selected slot of the main inventory. */
    public int selectedSlot() {
        return selectedSlot;
    }

    public void setSelectedSlot(int slot) {
        selectedSlot = Math.max(0, Math.min(inventorySize - 1, slot));
    }

    private boolean isContainerSlot(int slot) {
        return slot > TOOL_SLOT && slot < equipmentSlots;
    }

    // ----------------------------------------------------------------------- //
    // Tool and main inventory

    /** The equipped tool, or empty if there is none or no tool slot. */
    public ItemStack tool() {
        return equipmentSlots > 0 ? items.get(TOOL_SLOT) : ItemStack.EMPTY;
    }

    /** Replaces the equipped tool. Without a tool slot the stack goes into the main inventory instead. */
    public void setTool(ItemStack stack) {
        if (equipmentSlots > 0) {
            setItem(TOOL_SLOT, stack);
        } else if (!stack.isEmpty()) {
            ItemStack rest = insert(stack);
            if (!rest.isEmpty()) {
                listener.onOverflow(rest);
            }
        }
    }

    /** The stack in a slot of the main inventory, or empty if the slot isn't usable. */
    public ItemStack inventoryItem(int slot) {
        return slot >= 0 && slot < inventorySize ? items.get(equipmentSlots + slot) : ItemStack.EMPTY;
    }

    public void setInventoryItem(int slot, ItemStack stack) {
        if (slot >= 0 && slot < maxInventory) {
            setItem(equipmentSlots + slot, stack);
        }
    }

    /** Same as {@code insert(stack, false)}. */
    public ItemStack insert(ItemStack stack) {
        return insert(stack, false);
    }

    /**
     * Puts the stack into the main inventory, onto matching stacks first, then into empty slots, each starting at the
     * selected slot. Leaves the given stack alone; returns what didn't fit, which is the given stack itself if nothing
     * did.
     */
    public ItemStack insert(ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || inventorySize == 0) {
            return stack;
        }
        ItemStack rest = stack.copy();
        int limit = Math.min(getMaxStackSize(), rest.getMaxStackSize());
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < inventorySize; i++) {
                int slot = (selectedSlot + i) % inventorySize;
                int index = equipmentSlots + slot;
                ItemStack existing = items.get(index);
                boolean empty = existing.isEmpty();
                if (pass == 0 ? empty || !ItemStack.isSameItemSameTags(existing, rest) : !empty) {
                    continue;
                }
                int moved = Math.min(rest.getCount(), limit - existing.getCount());
                if (moved <= 0) {
                    continue;
                }
                if (!simulate) {
                    if (empty) {
                        items.set(index, rest.copyWithCount(moved));
                    } else {
                        existing.grow(moved);
                    }
                    listener.onInventoryChanged(slot);
                    listener.markDirty();
                }
                rest.shrink(moved);
                if (rest.isEmpty()) {
                    return ItemStack.EMPTY;
                }
            }
        }
        return rest.getCount() == stack.getCount() ? stack : rest;
    }

    // ----------------------------------------------------------------------- //
    // Container, by slot over equipment and main inventory

    @Override
    public int getContainerSize() {
        return items.size();
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot >= 0 && slot < items.size() ? items.get(slot) : ItemStack.EMPTY;
    }

    @Override
    public void setItem(int slot, @NotNull ItemStack stack) {
        if (slot < 0 || slot >= items.size()) {
            return;
        }
        if (stack.isEmpty()) {
            stack = ItemStack.EMPTY;
        }
        ItemStack old = items.set(slot, stack);
        if (old == stack && isContainerSlot(slot)) {
            return;
        }
        changed(slot, old, stack);
    }

    /** Takes from the slot; what's in a container slot is a component, and is taken whole. */
    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack stack = getItem(slot);
        if (stack.isEmpty() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        if (isContainerSlot(slot) || amount >= stack.getCount()) {
            setItem(slot, ItemStack.EMPTY);
            return stack;
        }
        ItemStack result = stack.split(amount);
        changed(slot, stack, stack);
        return result;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack stack = getItem(slot);
        setItem(slot, ItemStack.EMPTY);
        return stack;
    }

    @Override
    public boolean canPlaceItem(int slot, @NotNull ItemStack stack) {
        if (slot < 0) {
            return false;
        }
        if (slot < equipmentSlots) {
            return listener.canEquip(slot, stack);
        }
        return slot - equipmentSlots < inventorySize;
    }

    @Override
    public void setChanged() {
        listener.markDirty();
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return listener.stillValid(player);
    }

    @Override
    public void clearContent() {
        for (int i = 0; i < items.size(); i++) {
            setItem(i, ItemStack.EMPTY);
        }
    }

    private void changed(int slot, ItemStack old, ItemStack stack) {
        if (slot < equipmentSlots) {
            listener.onEquipmentChanged(slot, old, stack);
        } else {
            listener.onInventoryChanged(slot - equipmentSlots);
        }
        listener.markDirty();
    }

    // ----------------------------------------------------------------------- //

    /** Sets a slot without telling the listener, as when syncing to a client. */
    public void setItemSilently(int slot, ItemStack stack) {
        if (slot >= 0 && slot < items.size()) {
            items.set(slot, stack.isEmpty() ? ItemStack.EMPTY : stack);
        }
    }

    /** Hands every stack to the consumer and empties the inventory, without telling the listener. */
    public void dropAll(Consumer<ItemStack> drop) {
        for (int i = 0; i < items.size(); i++) {
            ItemStack stack = items.get(i);
            if (!stack.isEmpty()) {
                items.set(i, ItemStack.EMPTY);
                drop.accept(stack);
            }
        }
    }

    /** Replaces the contents with the saved ones, without telling the listener. Leaves the sizes alone. */
    public void load(CompoundTag tag) {
        items.replaceAll(stack -> ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items);
    }

    public CompoundTag save() {
        return ContainerHelper.saveAllItems(new CompoundTag(), items);
    }

    // ----------------------------------------------------------------------- //
    // Views

    /** The equipment as a container of its own: the tool, then the container slots. */
    public Container equipmentInventory() {
        return equipmentView;
    }

    /** The usable part of the main inventory as a container of its own. */
    public Container mainInventory() {
        return mainView;
    }

    /** A range of this inventory: the equipment, or the usable main inventory. */
    private final class View implements Container {

        private final int offset;
        private final boolean main;

        View(int offset, boolean main) {
            this.offset = offset;
            this.main = main;
        }

        @Override
        public int getContainerSize() {
            return main ? inventorySize : equipmentSlots;
        }

        private boolean inRange(int slot) {
            return slot >= 0 && slot < getContainerSize();
        }

        @Override
        public boolean isEmpty() {
            for (int i = 0, size = getContainerSize(); i < size; i++) {
                if (!items.get(offset + i).isEmpty()) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public ItemStack getItem(int slot) {
            return inRange(slot) ? items.get(offset + slot) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            return inRange(slot) ? AgentInventory.this.removeItem(offset + slot, amount) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            return inRange(slot) ? AgentInventory.this.removeItemNoUpdate(offset + slot) : ItemStack.EMPTY;
        }

        @Override
        public void setItem(int slot, @NotNull ItemStack stack) {
            if (inRange(slot)) {
                AgentInventory.this.setItem(offset + slot, stack);
            }
        }

        @Override
        public boolean canPlaceItem(int slot, @NotNull ItemStack stack) {
            return inRange(slot) && AgentInventory.this.canPlaceItem(offset + slot, stack);
        }

        @Override
        public void setChanged() {
            listener.markDirty();
        }

        @Override
        public boolean stillValid(@NotNull Player player) {
            return listener.stillValid(player);
        }

        @Override
        public void clearContent() {
            for (int i = 0, size = getContainerSize(); i < size; i++) {
                AgentInventory.this.setItem(offset + i, ItemStack.EMPTY);
            }
        }
    }
}
