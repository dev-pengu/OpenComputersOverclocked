package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.api.internal.Agent;

import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

/** Putting items into and taking them out of a robot's (or drone's) main inventory. */
final class AgentInventories {

    private AgentInventories() {}

    static ItemStack insert(Agent agent, ItemStack stack, boolean simulate) {
        Container inventory = agent.mainInventory();
        ItemStack rest = stack.copy();
        int size = inventory.getContainerSize();
        int selected = agent.selectedSlot();
        for (int pass = 0; pass < 2 && !rest.isEmpty(); pass++) {
            for (int i = 0; i < size && !rest.isEmpty(); i++) {
                int slot = (selected + i) % size;
                ItemStack existing = inventory.getItem(slot);
                boolean empty = existing.isEmpty();
                if (pass == 0 ? empty || !ItemStack.isSameItemSameTags(existing, rest) : !empty) {
                    continue;
                }
                if (!inventory.canPlaceItem(slot, rest)) {
                    continue;
                }
                int limit = Math.min(inventory.getMaxStackSize(), rest.getMaxStackSize());
                int moved = Math.min(rest.getCount(), limit - existing.getCount());
                if (moved <= 0) {
                    continue;
                }
                if (!simulate) {
                    ItemStack placed = empty ? rest.copyWithCount(moved) : existing.copyWithCount(existing.getCount() +
                            moved);
                    inventory.setItem(slot, placed);
                }
                rest.shrink(moved);
            }
        }
        return rest;
    }

    static void insertOrDrop(Agent agent, ItemStack stack) {
        ItemStack rest = insert(agent, stack, false);
        if (!rest.isEmpty() && agent.level() != null) {
            ItemEntity entity = new ItemEntity(agent.level(), agent.xPosition(), agent.yPosition(), agent.zPosition(),
                    rest);
            entity.setDefaultPickUpDelay();
            agent.level().addFreshEntity(entity);
        }
    }
}
