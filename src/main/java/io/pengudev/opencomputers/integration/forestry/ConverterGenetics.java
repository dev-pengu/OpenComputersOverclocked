package io.pengudev.opencomputers.integration.forestry;

import io.pengudev.opencomputers.api.driver.Converter;

import net.minecraft.network.chat.Component;

import forestry.api.genetics.IMutation;
import forestry.api.genetics.ISpecies;

import java.util.HashMap;
import java.util.Map;

/** Species, by name and id, and mutations: their parents, result and chance. */
public final class ConverterGenetics implements Converter {

    @Override
    public Map<Object, Object> convert(Object value) {
        if (value instanceof ISpecies<?> species) {
            Map<Object, Object> output = new HashMap<>();
            output.put("name", species.getDisplayName().getString());
            output.put("uid", species.id().toString());
            return output;
        }
        if (value instanceof IMutation<?> mutation) {
            Map<Object, Object> output = new HashMap<>();
            output.put("allele1", mutation.getFirstParent());
            output.put("allele2", mutation.getSecondParent());
            output.put("result", mutation.getResult());
            output.put("chance", mutation.getChance());
            output.put("specialConditions", mutation.getSpecialConditions().stream().map(Component::getString)
                    .toArray(String[]::new));
            return output;
        }
        return null;
    }
}
