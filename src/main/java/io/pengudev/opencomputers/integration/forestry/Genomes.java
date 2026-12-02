package io.pengudev.opencomputers.integration.forestry;

import net.minecraft.core.Vec3i;

import forestry.api.genetics.IGenome;
import forestry.api.genetics.ISpecies;
import forestry.api.genetics.ISpeciesType;
import forestry.api.genetics.alleles.AllelePair;
import forestry.api.genetics.alleles.IAllele;
import forestry.api.genetics.alleles.IBooleanAllele;
import forestry.api.genetics.alleles.IChromosome;
import forestry.api.genetics.alleles.IFloatAllele;
import forestry.api.genetics.alleles.IIntegerAllele;
import forestry.api.genetics.alleles.IValueAllele;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Genomes as tables
 */
final class Genomes {

    private Genomes() {}

    static Map<String, Object> active(IGenome genome, ISpeciesType<?, ?> type) {
        return read(genome, type, AllelePair::active);
    }

    static Map<String, Object> inactive(IGenome genome, ISpeciesType<?, ?> type) {
        return read(genome, type, AllelePair::inactive);
    }

    static String typeName(ISpeciesType<?, ?> type) {
        String path = type.id().getPath();
        return path.endsWith("_species") ? path.substring(0, path.length() - "_species".length()) : path;
    }

    private static Map<String, Object> read(IGenome genome, ISpeciesType<?, ?> type,
                                            Function<AllelePair<?>, IAllele> side) {
        IChromosome<?> species = genome.getKaryotype().getSpeciesChromosome();
        String prefix = typeName(type) + "_";
        Map<String, Object> result = new HashMap<>();
        for (Map.Entry<IChromosome<?>, AllelePair<?>> entry : genome.getChromosomes().entrySet()) {
            IChromosome<?> chromosome = entry.getKey();
            String key = chromosome == species ? "species" : key(chromosome.id().getPath(), prefix);
            result.put(key, value(chromosome, side.apply(entry.getValue())));
        }
        return result;
    }

    private static String key(String path, String prefix) {
        String name = path.startsWith(prefix) ? path.substring(prefix.length()) : path;
        StringBuilder key = new StringBuilder();
        boolean upper = false;
        for (char c : name.toCharArray()) {
            if (c == '_' || c == '/' || c == '.') {
                upper = key.length() > 0;
            } else {
                key.append(upper ? Character.toUpperCase(c) : Character.toLowerCase(c));
                upper = false;
            }
        }
        return key.length() > 0 ? key.toString() : name;
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    private static Object value(IChromosome<?> chromosome, IAllele allele) {
        if (allele instanceof IFloatAllele value) {
            return value.value();
        }
        if (allele instanceof IIntegerAllele value) {
            return value.value();
        }
        if (allele instanceof IBooleanAllele value) {
            return value.value();
        }
        if (allele instanceof IValueAllele<?> value) {
            Object inner = value.value();
            if (inner instanceof ISpecies<?> species) {
                return species.getDisplayName().getString();
            }
            if (inner instanceof Vec3i area) {
                return new int[] { area.getX(), area.getY(), area.getZ() };
            }
        }
        return ((IChromosome) chromosome).getDisplayName(allele).getString();
    }
}
