package io.pengudev.opencomputers.integration.agricraft;

import io.pengudev.opencomputers.api.driver.Converter;

import net.minecraft.world.item.ItemStack;

import com.agricraft.agricraft.api.AgriApi;
import com.agricraft.agricraft.api.genetic.AgriGenome;
import com.agricraft.agricraft.api.genetic.AgriGenomeProviderItem;

import java.util.Map;
import java.util.Optional;

/** Seeds' plant and stats, under {@code agricraft}. */
public final class ConverterSeeds implements Converter {

    @Override
    public Map<Object, Object> convert(Object value) {
        if (!(value instanceof ItemStack stack) || stack.isEmpty()) {
            return null;
        }
        Optional<AgriGenome> genome = stack.getItem() instanceof AgriGenomeProviderItem provider ?
                provider.getGenome(stack) :
                AgriApi.getGenomeAdapter(stack).flatMap(adapter -> adapter.valueOf(stack));
        return genome.<Map<Object, Object>>map(it -> Map.of("agricraft", Genomes.table(it))).orElse(null);
    }
}
