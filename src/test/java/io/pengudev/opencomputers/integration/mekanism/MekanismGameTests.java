package io.pengudev.opencomputers.integration.mekanism;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.machine.LimitReachedException;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.server.driver.CompoundBlockEnvironment;
import io.pengudev.opencomputers.server.driver.DriverRegistry;
import io.pengudev.opencomputers.server.machine.ArgumentsImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import mekanism.common.integration.computer.IComputerTile;
import mekanism.common.registries.MekanismGases;
import mekanism.common.util.MekanismUtils;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/** The Mekanism integration against the real mod, mainly to catch changes in the Mekanism internals it uses. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MekanismGameTests {

    private MekanismGameTests() {}

    private static ArgumentsImpl args(Object... values) {
        return new ArgumentsImpl(values);
    }

    @GameTest(template = "empty")
    public static void energyCubeMethods(GameTestHelper helper) throws Exception {
        BlockPos relative = new BlockPos(1, 1, 1);
        helper.setBlock(relative, ForgeRegistries.BLOCKS.getValue(new ResourceLocation("mekanism",
                "basic_energy_cube")));
        BlockPos pos = helper.absolutePos(relative);
        var be = helper.getLevel().getBlockEntity(pos);
        helper.assertTrue(be instanceof IComputerTile, "not a computer tile: " + be);
        helper.assertTrue(new DriverComputerTile().worksWith(helper.getLevel(), pos, Direction.UP),
                "driver doesn't work with it, name '" + DriverComputerTile.name((IComputerTile) be) + "'");
        var driver = DriverRegistry.INSTANCE.driverFor(helper.getLevel(), pos, Direction.UP);
        helper.assertTrue(driver != null, "no driver");
        CompoundBlockEnvironment compound = (CompoundBlockEnvironment) driver.createEnvironment(helper.getLevel(),
                pos, Direction.UP);
        String name = compound.name();
        // Mekanism's name for a basic energy cube is basicEnergyCube. No ComputerCraft peripheral besides.
        helper.assertTrue("basic_energy_cube".equals(name) && compound.environments().stream()
                .noneMatch(environment -> environment.getClass().getSimpleName().equals("PeripheralEnvironment")),
                "component named " + name + " from " +
                        compound.environments().stream()
                                .map(e -> e.getClass().getName() +
                                        (e instanceof io.pengudev.opencomputers.api.driver.NamedBlock n ?
                                                "=" + n.preferredName() + "/" +
                                                        n.priority() :
                                                ""))
                                .toList());

        var environment = new DriverComputerTile.Environment(
                (IComputerTile) helper.getLevel().getBlockEntity(pos));
        List<String> methods = Arrays.asList(environment.methods());
        for (String method : new String[] { "help", "getEnergy", "getEnergyFilledPercentage", "joulesToFE" }) {
            helper.assertTrue(methods.contains(method), "no " + method + " in " + methods);
        }
        Object[] energy = environment.invoke("getEnergy", null, args());
        helper.assertTrue(energy.length == 1 && energy[0] instanceof Number number && number.doubleValue() == 0,
                "energy " + Arrays.toString(energy));
        Object[] fe = environment.invoke("joulesToFE", null, args(250.0));
        helper.assertTrue(fe.length == 1 && fe[0] instanceof Number, "joulesToFE " + Arrays.toString(fe));
        Object[] help = environment.invoke("help", null, args());
        helper.assertTrue(help.length == 1 && help[0] instanceof Map, "help " + Arrays.toString(help));
        try {
            environment.invoke("getEnergy", null, args(1));
            helper.fail("accepted a wrong argument count");
        } catch (IllegalArgumentException expected) {}

        // Methods that aren't thread safe go to the server thread: off it, OC is told to call again from there.
        CompletableFuture<Throwable> offThread = CompletableFuture.supplyAsync(() -> {
            try {
                environment.invoke("getEnergy", null, args());
                return null;
            } catch (Throwable t) {
                return t;
            }
        });
        Throwable thrown = offThread.get(5, TimeUnit.SECONDS);
        helper.assertTrue(thrown instanceof LimitReachedException, "off the server thread: " + thrown);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void chemicalStacksAndWrench(GameTestHelper helper) {
        Map<Object, Object> hydrogen = new ConverterChemicalStack().convert(MekanismGases.HYDROGEN.getStack(1000));
        helper.assertTrue(hydrogen != null && ((Number) hydrogen.get("amount")).longValue() == 1000, "amount");
        helper.assertTrue("mekanism:hydrogen".equals(hydrogen.get("name")), "name " + hydrogen.get("name"));
        helper.assertTrue(hydrogen.get("label") instanceof String, "label");
        helper.assertTrue(MekanismUtils.canUseAsWrench(OCItems.WRENCH.asStack()), "the wrench isn't a wrench");
        helper.succeed();
    }
}
