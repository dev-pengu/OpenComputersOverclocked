package io.pengudev.opencomputers.integration.mekanism;

import io.pengudev.opencomputers.api.driver.Converter;

import mekanism.api.chemical.ChemicalStack;

import java.util.HashMap;
import java.util.Map;

/** Chemical stacks (gases, infuse types, pigments, slurries), like fluid stacks; the original's gas stacks. */
public final class ConverterChemicalStack implements Converter {

    @Override
    public Map<Object, Object> convert(Object value) {
        if (!(value instanceof ChemicalStack<?> stack)) {
            return null;
        }
        Map<Object, Object> output = new HashMap<>();
        output.put("amount", stack.getAmount());
        if (!stack.isEmpty()) {
            output.put("name", stack.getTypeRegistryName().toString());
            output.put("label", stack.getTextComponent().getString());
        }
        return output;
    }
}
