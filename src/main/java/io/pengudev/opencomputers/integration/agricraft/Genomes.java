package io.pengudev.opencomputers.integration.agricraft;

import com.agricraft.agricraft.api.genetic.AgriGenePair;
import com.agricraft.agricraft.api.genetic.AgriGenome;
import com.agricraft.agricraft.api.stat.AgriStat;
import com.agricraft.agricraft.api.stat.AgriStatRegistry;

import java.util.HashMap;
import java.util.Map;

/**
 * A genome as a table: the plant, and each stat with its maximum ({@code gain}, {@code maxGain}, ...),
 * for all of AgriCraft's stats (and addons').
 */
final class Genomes {

    private Genomes() {}

    static Map<String, Object> table(AgriGenome genome) {
        Map<String, Object> table = new HashMap<>();
        table.put("plant", genome.getSpeciesGene().getTrait());
        for (AgriStat stat : AgriStatRegistry.getInstance()) {
            AgriGenePair<Integer> gene = genome.getStatGene(stat);
            if (gene == null) {
                continue;
            }
            String id = stat.getId();
            table.put(id, gene.getTrait());
            table.put("max" + Character.toUpperCase(id.charAt(0)) + id.substring(1), stat.getMax());
        }
        return table;
    }
}
