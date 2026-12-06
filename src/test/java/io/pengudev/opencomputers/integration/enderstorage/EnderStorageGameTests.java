package io.pengudev.opencomputers.integration.enderstorage;

import io.pengudev.opencomputers.Constants;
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

import codechicken.enderstorage.tile.TileFrequencyOwner;
import codechicken.lib.colour.EnumColour;

/** The EnderStorage driver against the real mod, mainly to catch API changes. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EnderStorageGameTests {

    private EnderStorageGameTests() {}

    private static void frequency(GameTestHelper helper, String block) {
        BlockPos relative = new BlockPos(1, 1, 1);
        helper.setBlock(relative, ForgeRegistries.BLOCKS.getValue(new ResourceLocation("enderstorage", block)));
        BlockPos pos = helper.absolutePos(relative);
        var driver = DriverRegistry.INSTANCE.driverFor(helper.getLevel(), pos, Direction.UP);
        helper.assertTrue(driver != null, "no driver");
        String name = ((CompoundBlockEnvironment) driver.createEnvironment(helper.getLevel(), pos, Direction.UP))
                .name();
        helper.assertTrue("ender_storage".equals(name), "component named " + name);

        TileFrequencyOwner owner = (TileFrequencyOwner) helper.getLevel().getBlockEntity(pos);
        var environment = new DriverFrequencyOwner.Environment(owner);
        helper.assertTrue(((Number) environment.getFrequency(null, new ArgumentsImpl(new Object[0]))[0])
                .intValue() == 0, "white, white, white");
        // Red (14), lime (5), black (15).
        environment.setFrequency(null, new ArgumentsImpl(new Object[] { 14 << 8 | 5 << 4 | 15 }));
        helper.assertTrue(owner.getFrequency().getLeft() == EnumColour.RED &&
                owner.getFrequency().getMiddle() == EnumColour.LIME &&
                owner.getFrequency().getRight() == EnumColour.BLACK, "set " + owner.getFrequency());
        helper.assertTrue(((Number) environment.getFrequency(null, new ArgumentsImpl(new Object[0]))[0])
                .intValue() == (14 << 8 | 5 << 4 | 15), "get");
        helper.assertTrue("global".equals(environment.getOwner(null, new ArgumentsImpl(new Object[0]))[0]),
                "owner");
        Object[] colors = environment.getFrequencyWithColor(null, new ArgumentsImpl(new Object[0]));
        helper.assertTrue(((Number) colors[0]).intValue() == 14 && ((Number) colors[1]).intValue() == 5 &&
                ((Number) colors[2]).intValue() == 15, "get with colors");
        // Blue (11), orange (1), white (0).
        environment.setFrequencyWithColor(null, new ArgumentsImpl(new Object[] { 11, 1, 0 }));
        helper.assertTrue(owner.getFrequency().getLeft() == EnumColour.BLUE &&
                owner.getFrequency().getMiddle() == EnumColour.ORANGE &&
                owner.getFrequency().getRight() == EnumColour.WHITE, "set with colors " + owner.getFrequency());
        try {
            environment.setFrequencyWithColor(null, new ArgumentsImpl(new Object[] { 16, 0, 0 }));
            helper.fail("accepted an invalid color");
        } catch (IllegalArgumentException expected) {}
        try {
            environment.setFrequency(null, new ArgumentsImpl(new Object[] { 0x1000 }));
            helper.fail("accepted an invalid frequency");
        } catch (IllegalArgumentException expected) {}
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void enderChest(GameTestHelper helper) {
        frequency(helper, "ender_chest");
    }

    @GameTest(template = "empty")
    public static void enderTank(GameTestHelper helper) {
        frequency(helper, "ender_tank");
    }
}
