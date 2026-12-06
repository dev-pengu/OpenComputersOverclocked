package io.pengudev.opencomputers.integration.gregtech;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.manual.MachineRecipes;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.server.driver.CompoundBlockEnvironment;
import io.pengudev.opencomputers.server.driver.DriverRegistry;
import io.pengudev.opencomputers.server.machine.ArgumentsImpl;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.capability.GTCapabilityHelper;
import com.gregtechceu.gtceu.api.capability.IEnergyContainer;
import com.gregtechceu.gtceu.api.capability.forge.GTCapability;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.common.data.GTItems;
import com.gregtechceu.gtceu.common.data.GTMachines;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.gregtechceu.gtceu.common.data.machines.GTMultiMachines;
import com.gregtechceu.gtceu.data.recipe.builder.GTRecipeBuilder;
import com.gregtechceu.gtceu.utils.ResearchManager;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Map;

/** The GregTech drivers and converters against the real mod, mainly to catch API changes. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GregTechGameTests {

    private GregTechGameTests() {}

    /** The manual reads assembler recipes, those the GregTech recipe set makes some items with. */
    @GameTest(template = "empty")
    public static void manualShowsAssemblerRecipes(GameTestHelper helper) {
        GTRecipe recipe = GTRecipeBuilder.of(Constants.resource("memory0"), GTRecipeTypes.ASSEMBLER_RECIPES)
                .inputItems(OCItems.MICROCHIP_0.get(), 3)
                .inputItems(OCItems.PRINTED_CIRCUIT_BOARD.get(), 3)
                .outputItems(new ItemStack(OCItems.MEMORY_0.get()))
                .EUt(GTValues.VA[GTValues.LV])
                .duration(250)
                .buildRawRecipe();
        MachineRecipes.View view = MachineRecipes.view(recipe).orElseThrow();
        helper.assertTrue(view.inputs().size() == 2, "two inputs: " + view.inputs());
        ItemStack chips = view.inputs().get(0).get(0);
        helper.assertTrue(chips.is(OCItems.MICROCHIP_0.get()) && chips.getCount() == 3, "3 microchips: " + chips);
        helper.assertTrue(view.result().is(OCItems.MEMORY_0.get()), "makes memory: " + view.result());
        helper.assertTrue(view.machine().is(GTMachines.ASSEMBLER[GTValues.LV].getItem()), "LV assembler: " +
                view.machine());
        String detail = view.detail().getString();
        helper.assertTrue(detail.equals("30 EU/t (LV), 12.5 s"), "detail: " + detail);
        helper.succeed();
    }

    private static ArgumentsImpl args(Object... values) {
        return new ArgumentsImpl(values);
    }

    @GameTest(template = "empty")
    public static void machineEnergyAndControl(GameTestHelper helper) {
        BlockPos furnace = new BlockPos(1, 1, 1);
        helper.setBlock(furnace, GTMachines.ELECTRIC_FURNACE[GTValues.LV].getBlock());
        BlockPos pos = helper.absolutePos(furnace);
        var level = helper.getLevel();

        helper.assertTrue(new DriverEnergyContainer().worksWith(level, pos, Direction.UP), "energy container");
        helper.assertTrue(new DriverWorkable().worksWith(level, pos, Direction.UP), "workable");
        helper.assertTrue(new DriverControllable().worksWith(level, pos, Direction.UP), "controllable");
        // Energy containers are energy info providers too, but have their own driver.
        helper.assertFalse(new DriverEnergyInfo().worksWith(level, pos, Direction.UP), "energy info");
        helper.assertFalse(new DriverTurbine().worksWith(level, pos, Direction.UP), "turbine");

        IEnergyContainer container = MachineEnvironment.find(level, pos, GTCapability.CAPABILITY_ENERGY_CONTAINER);
        container.changeEnergy(100);
        var energy = new DriverEnergyContainer.Environment(level, pos);
        helper.assertTrue(((Number) energy.getStoredEU(null, args())[0]).longValue() == 100, "stored EU");
        helper.assertTrue(((Number) energy.getEUCapacity(null, args())[0]).longValue() > 0, "EU capacity");
        helper.assertTrue(((Number) energy.getInputVoltage(null, args())[0]).longValue() == GTValues.V[GTValues.LV],
                "input voltage");

        var machine = new DriverControllable.Environment(level, pos);
        helper.assertTrue((Boolean) machine.isWorkingEnabled(null, args())[0], "working by default");
        helper.assertTrue((Boolean) machine.setWorkingEnabled(null, args(false))[0], "previous state");
        helper.assertFalse((Boolean) machine.isWorkingEnabled(null, args())[0], "stopped");

        var workable = new DriverWorkable.Environment(level, pos);
        helper.assertFalse((Boolean) workable.isActive(null, args())[0], "idle");
        helper.assertTrue(((Number) workable.getProgress(null, args())[0]).intValue() == 0, "no progress");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void itemConverters(GameTestHelper helper) {
        ItemStack battery = GTItems.BATTERY_LV_LITHIUM.asStack();
        GTCapabilityHelper.getElectricItem(battery).charge(1000, GTValues.LV, true, false);
        Map<Object, Object> charge = new ConverterElectricItem().convert(battery);
        helper.assertTrue(charge != null && ((Number) charge.get("charge")).longValue() == 1000, "charge");
        helper.assertTrue(((Number) charge.get("maxCharge")).longValue() > 1000, "max charge");
        helper.assertTrue(((Number) charge.get("tier")).intValue() == GTValues.LV, "tier");

        ItemStack stick = GTItems.TOOL_DATA_STICK.asStack();
        CompoundTag tag = stick.getOrCreateTag();
        ResearchManager.writeResearchToNBT(tag, "test_research", GTRecipeTypes.ASSEMBLY_LINE_RECIPES);
        Map<Object, Object> output = new ConverterDataStick().convert(stick);
        helper.assertTrue(output != null, "research");
        Map<?, ?> research = (Map<?, ?>) output.get("research");
        helper.assertTrue("test_research".equals(research.get("id")), "research id");
        helper.assertTrue("gtceu:assembly_line".equals(research.get("recipeType")), "recipe type");

        helper.assertTrue(new ConverterElectricItem().convert(stick) == null, "data stick isn't electric");
        helper.assertTrue(new ConverterDataStick().convert(battery) == null, "battery has no research");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void turbineController(GameTestHelper helper) {
        BlockPos controller = new BlockPos(1, 1, 1);
        helper.setBlock(controller, GTMultiMachines.LARGE_GAS_TURBINE.getBlock());
        BlockPos pos = helper.absolutePos(controller);
        var level = helper.getLevel();
        var driver = DriverRegistry.INSTANCE.driverFor(level, pos, Direction.UP);
        helper.assertTrue(driver != null, "no driver");
        var environment = driver.createEnvironment(level, pos, Direction.UP);
        String name = ((CompoundBlockEnvironment) environment).name();
        helper.assertTrue("gt_turbine".equals(name), "component named " + name);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void robotToolWear(GameTestHelper helper) {
        ItemStack before = GTItems.BATTERY_LV_LITHIUM.asStack();
        GTCapabilityHelper.getElectricItem(before).charge(1000, GTValues.LV, true, false);
        ItemStack after = before.copy();
        GTCapabilityHelper.getElectricItem(after).discharge(500, GTValues.LV, true, false, false);
        ModGregTech.onApplyDamageRate(
                new io.pengudev.opencomputers.api.event.RobotUsedToolEvent.ApplyDamageRate(null, before, after,
                        0.1));
        long charge = GTCapabilityHelper.getElectricItem(after).getCharge();
        // 500 EU used, a tenth of it kept.
        helper.assertTrue(charge == 950, "charge " + charge);
        helper.succeed();
    }
}
