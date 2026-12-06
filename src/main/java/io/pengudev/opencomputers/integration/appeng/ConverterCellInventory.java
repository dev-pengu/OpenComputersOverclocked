package io.pengudev.opencomputers.integration.appeng;

import io.pengudev.opencomputers.api.driver.Converter;

import net.minecraft.world.item.ItemStack;

import appeng.api.storage.StorageCells;
import appeng.api.storage.cells.StorageCell;
import appeng.me.cells.BasicCellInventory;

import java.util.HashMap;
import java.util.Map;

/** Adds AE2 storage cells' contents and capacity to item stacks' tables. */
public final class ConverterCellInventory implements Converter {

    @Override
    public Map<Object, Object> convert(Object value) {
        if (!(value instanceof ItemStack stack) || stack.isEmpty() || !StorageCells.isCellHandled(stack)) {
            return null;
        }
        StorageCell cell = StorageCells.getCellInventory(stack, null);
        if (cell == null) {
            return null;
        }
        Map<Object, Object> output = new HashMap<>();
        output.put("cellStatus", cell.getStatus().name().toLowerCase());
        output.put("idleDrain", cell.getIdleDrain());
        if (cell instanceof BasicCellInventory basic) {
            output.put("storedItemTypes", basic.getStoredItemTypes());
            output.put("storedItemCount", basic.getStoredItemCount());
            output.put("remainingItemTypes", basic.getRemainingItemTypes());
            output.put("remainingItemCount", basic.getRemainingItemCount());
            output.put("totalItemTypes", basic.getTotalItemTypes());
            output.put("totalBytes", basic.getTotalBytes());
            output.put("freeBytes", basic.getFreeBytes());
            output.put("usedBytes", basic.getUsedBytes());
            output.put("unusedItemCount", basic.getUnusedItemCount());
            output.put("canHoldNewItem", basic.canHoldNewItem());
            output.put("fuzzyMode", basic.getFuzzyMode().name().toLowerCase());
        }
        return output;
    }
}
