package io.pengudev.opencomputers.integration.agricraft;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.event.GeolyzerEvent;
import io.pengudev.opencomputers.api.network.EnvironmentHost;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import com.agricraft.agricraft.api.AgriApi;
import com.agricraft.agricraft.api.crop.AgriCrop;
import com.agricraft.agricraft.api.genetic.AgriGenome;
import com.agricraft.agricraft.api.plant.AgriPlant;
import com.agricraft.agricraft.common.item.AgriSeedItem;

import java.util.Map;

/** The AgriCraft converter and geolyzer data against the real mod, mainly to catch API changes. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AgriCraftGameTests {

    private AgriCraftGameTests() {}

    private static AgriPlant wheat(GameTestHelper helper) {
        return AgriApi.getPlant("minecraft:wheat", helper.getLevel().registryAccess())
                .orElseThrow(() -> new AssertionError("no wheat plant"));
    }

    private static void assertStats(GameTestHelper helper, Map<?, ?> table) {
        helper.assertTrue("minecraft:wheat".equals(table.get("plant")), "plant " + table.get("plant"));
        for (String stat : new String[] { "gain", "growth", "strength", "fertility", "resistance", "mutativity" }) {
            String max = "max" + Character.toUpperCase(stat.charAt(0)) + stat.substring(1);
            helper.assertTrue(table.get(stat) instanceof Integer && table.get(max) instanceof Integer,
                    stat + " in " + table);
        }
    }

    @GameTest(template = "empty")
    public static void seedStats(GameTestHelper helper) {
        Map<Object, Object> output = new ConverterSeeds().convert(AgriSeedItem.toStack(wheat(helper)));
        helper.assertTrue(output != null && output.get("agricraft") instanceof Map, "seed " + output);
        assertStats(helper, (Map<?, ?>) output.get("agricraft"));
        helper.assertTrue(new ConverterSeeds().convert(Blocks.STONE.asItem().getDefaultInstance()) == null, "stone");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void geolyzerAnalyzesCrops(GameTestHelper helper) {
        BlockPos relative = new BlockPos(1, 2, 1);
        helper.setBlock(relative.below(), Blocks.FARMLAND);
        helper.setBlock(relative, ForgeRegistries.BLOCKS.getValue(new ResourceLocation("agricraft", "crop")));
        BlockPos pos = helper.absolutePos(relative);
        AgriCrop crop = AgriApi.getCrop(helper.getLevel(), pos).orElseThrow(() -> new AssertionError("no crop"));
        crop.plantGenome(new AgriGenome(wheat(helper)), null);
        helper.assertTrue(crop.hasPlant(), "not planted");

        EnvironmentHost host = new EnvironmentHost() {

            @Override
            public Level level() {
                return helper.getLevel();
            }

            @Override
            public double xPosition() {
                return pos.getX();
            }

            @Override
            public double yPosition() {
                return pos.getY();
            }

            @Override
            public double zPosition() {
                return pos.getZ();
            }

            @Override
            public void markDirty() {}
        };
        GeolyzerEvent.Analyze event = new GeolyzerEvent.Analyze(host, Map.of(), pos);
        GeolyzerHandlerAgriCraft.onAnalyze(event);
        helper.assertTrue(event.data.get("growth") instanceof Float growth && growth > 0 && growth <= 1,
                "growth " + event.data.get("growth"));
        helper.assertTrue(event.data.get("agricraft") instanceof Map, "agricraft " + event.data);
        assertStats(helper, (Map<?, ?>) event.data.get("agricraft"));
        helper.succeed();
    }
}
