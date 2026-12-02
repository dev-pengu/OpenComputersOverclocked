package io.pengudev.opencomputers.integration.forestry;

import io.pengudev.opencomputers.api.driver.Converter;

import net.minecraft.world.item.ItemStack;

import forestry.api.IForestryApi;
import forestry.api.circuits.ICircuitBoard;
import forestry.api.genetics.IIndividual;
import forestry.api.genetics.capability.IIndividualHandlerItem;

import java.util.Arrays;
import java.util.Map;
import java.util.Objects;

/**
 * Item tables of bees, saplings, pollen, butterflies
 */
public final class ConverterItemStack implements Converter {

    @Override
    public Map<Object, Object> convert(Object value) {
        if (!(value instanceof ItemStack stack) || stack.isEmpty()) {
            return null;
        }
        IIndividual individual = IIndividualHandlerItem.getIndividual(stack);
        if (individual != null) {
            return Map.of("individual", individual);
        }
        ICircuitBoard board = IForestryApi.INSTANCE.getCircuitManager().getCircuitBoard(stack);
        if (board != null) {
            String[] circuits = Arrays.stream(board.getCircuits()).filter(Objects::nonNull)
                    .map(circuit -> circuit.getDisplayName().getString()).toArray(String[]::new);
            if (circuits.length > 0) {
                return Map.of("circuits", circuits);
            }
        }
        return null;
    }
}
