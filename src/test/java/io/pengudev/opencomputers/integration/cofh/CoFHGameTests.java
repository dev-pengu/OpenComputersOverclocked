package io.pengudev.opencomputers.integration.cofh;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.integration.vanilla.DriverEnergyHandler;
import io.pengudev.opencomputers.integration.vanilla.VanillaConverters;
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

import cofh.lib.api.control.IRedstoneControllable;
import cofh.lib.api.control.ISecurable;

import java.util.Map;

/** The CoFH drivers and the Forge Energy driver and converter, against Thermal's energy cell. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CoFHGameTests {

    private CoFHGameTests() {}

    private static ArgumentsImpl args(Object... values) {
        return new ArgumentsImpl(values);
    }

    @GameTest(template = "empty")
    public static void energyCell(GameTestHelper helper) {
        BlockPos relative = new BlockPos(1, 1, 1);
        helper.setBlock(relative, ForgeRegistries.BLOCKS.getValue(new ResourceLocation("thermal", "energy_cell")));
        BlockPos pos = helper.absolutePos(relative);
        var driver = DriverRegistry.INSTANCE.driverFor(helper.getLevel(), pos, Direction.UP);
        helper.assertTrue(driver != null, "no driver");
        var compound = (CompoundBlockEnvironment) driver.createEnvironment(helper.getLevel(), pos, Direction.UP);
        var types = compound.environments().stream().map(environment -> environment.getClass()).toList();
        for (Class<?> type : new Class<?>[] { DriverEnergyHandler.Environment.class,
                DriverRedstoneControl.Environment.class, DriverSecureTile.Environment.class }) {
            helper.assertTrue(types.contains(type), "no " + type.getSimpleName() + " in " + types);
        }
        var blockEntity = helper.getLevel().getBlockEntity(pos);

        var energy = new DriverEnergyHandler.Environment(blockEntity, Direction.UP);
        helper.assertTrue(((Number) energy.getMaxEnergyStored(null, args())[0]).intValue() > 0, "capacity");
        helper.assertTrue(((Number) energy.getEnergyStored(null, args())[0]).intValue() == 0, "stored");

        var control = new DriverRedstoneControl.Environment((IRedstoneControllable) blockEntity);
        control.setControlSetting(null, args("low"));
        helper.assertTrue("LOW".equals(control.getControlSettingName(null, args())[0]), "low");
        control.setControlSetting(null, args(3, 7));
        helper.assertTrue("EQUAL".equals(control.getControlSettingName(null, args())[0]), "equal");
        helper.assertTrue(((Number) control.getThreshold(null, args())[0]).intValue() == 7, "threshold");
        control.setControlDisable(null, args());
        helper.assertTrue((Boolean) control.getControlDisable(null, args())[0], "disabled");
        try {
            control.setControlSetting(null, args("sideways"));
            helper.fail("accepted an invalid setting");
        } catch (IllegalArgumentException expected) {}

        var security = new DriverSecureTile.Environment((ISecurable) blockEntity);
        helper.assertTrue("PUBLIC".equals(security.getAccess(null, args())[0]), "access");
        helper.assertTrue(Boolean.TRUE.equals(security.canPlayerAccess(null, args("someone"))[0]), "public access");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void energyItems(GameTestHelper helper) {
        Map<Object, Object> boots = VanillaConverters.ENERGY_ITEM.convert(OCItems.HOVER_BOOTS.asStack());
        helper.assertTrue(boots != null && ((Number) boots.get("maxEnergy")).intValue() > 0 &&
                boots.get("energy") instanceof Number, "hover boots " + boots);
        helper.assertTrue(VanillaConverters.ENERGY_ITEM.convert(OCItems.WRENCH.asStack()) == null, "wrench");
        helper.succeed();
    }
}
