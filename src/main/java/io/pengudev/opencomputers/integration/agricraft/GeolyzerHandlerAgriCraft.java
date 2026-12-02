package io.pengudev.opencomputers.integration.agricraft;

import io.pengudev.opencomputers.api.event.GeolyzerEvent;

import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import com.agricraft.agricraft.api.AgriApi;
import com.agricraft.agricraft.api.genetic.AgriGenome;

import java.util.Map;

/**
 * The geolyzer's analysis of AgriCraft crops: {@code growth} is how far the crop has grown (0 to 1), like for
 * vanilla crops, and {@code agricraft} has its plant and stats.
 */
public final class GeolyzerHandlerAgriCraft {

    private GeolyzerHandlerAgriCraft() {}

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onAnalyze(GeolyzerEvent.Analyze e) {
        Level level = e.host.level();
        if (level == null) {
            return;
        }
        AgriApi.getCrop(level, e.pos).ifPresent(crop -> {
            if (!crop.hasPlant()) {
                return;
            }
            e.data.put("growth", (float) crop.getGrowthPercent());
            AgriGenome genome = crop.getGenome();
            if (genome != null) {
                Map<String, Object> table = Genomes.table(genome);
                if (crop.hasWeeds()) {
                    table.put("weeds", crop.getWeedId());
                }
                e.data.put("agricraft", table);
            }
        });
    }
}
