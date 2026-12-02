package io.pengudev.opencomputers.integration.forestry;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.server.driver.CompoundBlockEnvironment;
import io.pengudev.opencomputers.server.driver.DriverRegistry;
import io.pengudev.opencomputers.server.machine.ArgumentsImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import forestry.api.IForestryApi;
import forestry.api.apiculture.ForestryBeeSpecies;
import forestry.api.apiculture.IBeeHousing;
import forestry.api.apiculture.genetics.BeeLifeStage;
import forestry.api.genetics.ForestrySpeciesTypes;
import forestry.api.genetics.IIndividual;
import forestry.api.genetics.IMutation;
import forestry.api.genetics.ISpecies;

import java.util.Map;

/** The Forestry drivers and converters against the real mod, mainly to catch API changes. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ForestryGameTests {

    private ForestryGameTests() {}

    private static ArgumentsImpl args(Object... values) {
        return new ArgumentsImpl(values);
    }

    private static IIndividual bee(ResourceLocation species, boolean analyzed) {
        IIndividual bee = IForestryApi.INSTANCE.getGeneticManager().getSpeciesType(ForestrySpeciesTypes.BEE)
                .getSpecies(species).createIndividual();
        if (analyzed) {
            bee.analyze();
        }
        return bee;
    }

    private static BlockPos place(GameTestHelper helper, String block) {
        BlockPos relative = new BlockPos(1, 1, 1);
        helper.setBlock(relative, ForgeRegistries.BLOCKS.getValue(new ResourceLocation("forestry", block)));
        return helper.absolutePos(relative);
    }

    private static String componentName(GameTestHelper helper, BlockPos pos) {
        var driver = DriverRegistry.INSTANCE.driverFor(helper.getLevel(), pos, Direction.UP);
        helper.assertTrue(driver != null, "no driver");
        return ((CompoundBlockEnvironment) driver.createEnvironment(helper.getLevel(), pos, Direction.UP)).name();
    }

    @GameTest(template = "empty")
    public static void individualConverters(GameTestHelper helper) {
        ItemStack drone = bee(ForestryBeeSpecies.COMMON, true).createStack(BeeLifeStage.DRONE);
        Map<Object, Object> stack = new ConverterItemStack().convert(drone);
        helper.assertTrue(stack != null && stack.get("individual") instanceof IIndividual, "individual " + stack);

        Map<Object, Object> output = new ConverterIndividual().convert(stack.get("individual"));
        helper.assertTrue("bee".equals(output.get("type")), "type " + output.get("type"));
        helper.assertTrue("forestry:bee_common".equals(output.get("ident")), "ident " + output.get("ident"));
        Map<?, ?> active = (Map<?, ?>) output.get("active");
        helper.assertTrue(active != null, "no genome");
        for (String key : new String[] { "species", "speed", "lifespan", "fertility", "temperatureTolerance",
                "humidityTolerance", "effect", "flowerType", "territory" }) {
            helper.assertTrue(active.containsKey(key), "no " + key + " in " + active.keySet());
        }
        helper.assertTrue(active.get("speed") instanceof Float, "speed " + active.get("speed"));
        helper.assertTrue(active.get("territory") instanceof int[] area && area.length == 3, "territory");
        helper.assertTrue(active.get("species") instanceof String, "species " + active.get("species"));

        Map<Object, Object> unanalyzed = new ConverterIndividual().convert(bee(ForestryBeeSpecies.COMMON, false));
        helper.assertFalse(unanalyzed.containsKey("active"), "genome of an unanalyzed bee");
        helper.assertTrue(new ConverterItemStack().convert(new ItemStack(net.minecraft.world.item.Items.STONE)) ==
                null, "stone");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void beeHousing(GameTestHelper helper) {
        BlockPos pos = place(helper, "bee_house");
        String name = componentName(helper, pos);
        helper.assertTrue("bee_housing".equals(name), "component named " + name);

        IBeeHousing housing = (IBeeHousing) helper.getLevel().getBlockEntity(pos);
        housing.getBeeInventory().setQueen(bee(ForestryBeeSpecies.FOREST, false).createStack(BeeLifeStage.QUEEN));
        var environment = new DriverBeeHousing.Environment(housing);
        IIndividual queen = (IIndividual) environment.getQueen(null, args())[0];
        helper.assertTrue(queen != null && ForestryBeeSpecies.FOREST.equals(queen.getSpecies().id()), "queen");
        helper.assertTrue(environment.getDrone(null, args())[0] == null, "no drone");

        Object[] species = (Object[]) environment.listAllSpecies(null, args())[0];
        helper.assertTrue(species.length > 0 && species[0] instanceof ISpecies, "species");
        Object[] parents = (Object[]) environment.getBeeParents(null, args("forestry:bee_cultivated"))[0];
        helper.assertTrue(parents.length > 0 && parents[0] instanceof IMutation, "parents of cultivated");
        Map<Object, Object> mutation = new ConverterGenetics().convert(parents[0]);
        helper.assertTrue(mutation.get("allele1") instanceof ISpecies && mutation.get("chance") instanceof Float,
                "mutation " + mutation);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void analyzer(GameTestHelper helper) {
        BlockPos pos = place(helper, "analyzer");
        String name = componentName(helper, pos);
        helper.assertTrue("forestry_analyzer".equals(name), "component named " + name);
        var environment = new DriverAnalyzer.Environment(
                (forestry.core.tiles.TileAnalyzer) helper.getLevel().getBlockEntity(pos));
        helper.assertFalse((Boolean) environment.isWorking(null, args())[0], "nothing to analyze");
        helper.assertTrue(environment.getIndividualOnDisplay(null, args())[0] == null, "no specimen");
        helper.succeed();
    }
}
