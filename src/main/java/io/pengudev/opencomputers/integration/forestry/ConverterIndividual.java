package io.pengudev.opencomputers.integration.forestry;

import io.pengudev.opencomputers.api.driver.Converter;

import forestry.api.apiculture.genetics.IBee;
import forestry.api.genetics.IIndividual;
import forestry.api.genetics.IIndividualLiving;
import forestry.api.genetics.alleles.ButterflyChromosomes;
import forestry.api.lepidopterology.genetics.IButterfly;

import java.util.HashMap;
import java.util.Map;

/** Bees, trees and butterflies: their species, and their genome once analyzed. */
public final class ConverterIndividual implements Converter {

    @Override
    public Map<Object, Object> convert(Object value) {
        if (!(value instanceof IIndividual individual)) {
            return null;
        }
        Map<Object, Object> output = new HashMap<>();
        output.put("displayName", individual.getSpecies().getDisplayName().getString());
        output.put("ident", individual.getSpecies().id().toString());
        output.put("type", Genomes.typeName(individual.getType()));
        output.put("isAnalyzed", individual.isAnalyzed());
        output.put("isSecret", individual.isSecret());
        if (individual instanceof IIndividualLiving living) {
            output.put("health", living.getHealth());
            output.put("maxHealth", living.getMaxHealth());
            output.put("isAlive", living.isAlive());
        }
        if (individual instanceof IBee bee) {
            output.put("generation", bee.getGeneration());
            output.put("hasEffect", bee.hasGlint());
            output.put("isNatural", bee.isPristine());
        } else if (individual instanceof IButterfly butterfly) {
            output.put("size", butterfly.getGenome().getActiveValue(ButterflyChromosomes.SIZE));
        }
        if (individual.isAnalyzed()) {
            output.put("active", Genomes.active(individual.getGenome(), individual.getType()));
            output.put("inactive", Genomes.inactive(individual.getGenome(), individual.getType()));
        }
        return output;
    }
}
