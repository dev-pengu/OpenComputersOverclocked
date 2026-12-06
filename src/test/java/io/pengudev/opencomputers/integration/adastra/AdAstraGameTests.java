package io.pengudev.opencomputers.integration.adastra;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.server.component.WorldSensorCard;
import io.pengudev.opencomputers.server.machine.ArgumentsImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import earth.terrarium.adastra.api.planets.Planet;

/** The world sensor card with Ad Astra, against the real mod, mainly to catch API changes. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AdAstraGameTests {

    private AdAstraGameTests() {}

    private static ArgumentsImpl args(Object... values) {
        return new ArgumentsImpl(values);
    }

    @GameTest(template = "empty")
    public static void worldSensorCardOnEarth(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        EnvironmentHost host = new EnvironmentHost() {

            @Override
            public Level level() {
                return helper.getLevel();
            }

            @Override
            public double xPosition() {
                return pos.getX() + 0.5;
            }

            @Override
            public double yPosition() {
                return pos.getY() + 0.5;
            }

            @Override
            public double zPosition() {
                return pos.getZ() + 0.5;
            }

            @Override
            public void markDirty() {}
        };
        WorldSensorCard card = new WorldSensorCard(host);
        double gravity = ((Number) card.getGravity(null, args())[0]).doubleValue();
        helper.assertTrue(Math.abs(gravity - 1) < 1e-3, "gravity " + gravity);
        helper.assertTrue((Boolean) card.hasBreathableAtmosphere(null, args())[0], "breathable");
        helper.assertTrue((Boolean) card.isGasPresent(null, args("Nitrogen"))[0], "nitrogen");
        helper.assertTrue(((Number) card.getWindLevel(null, args())[0]).doubleValue() == 1, "wind");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void moonConditions(GameTestHelper helper) {
        ServerLevel moon = helper.getLevel().getServer().getLevel(Planet.MOON);
        ServerLevel orbit = helper.getLevel().getServer().getLevel(Planet.MOON_ORBIT);
        helper.assertTrue(moon != null && orbit != null, "no moon");
        AdAstraWorldConditions conditions = new AdAstraWorldConditions();
        BlockPos pos = new BlockPos(0, 100, 0);
        double gravity = conditions.gravity(moon, pos);
        helper.assertTrue(Math.abs(gravity - 1.622 / 9.807) < 1e-3, "moon gravity " + gravity);
        helper.assertFalse(conditions.hasBreathableAtmosphere(moon, pos), "moon is breathable");
        helper.assertFalse(conditions.isGasPresent(moon, pos, "oxygen"), "oxygen on the moon");
        helper.assertFalse(conditions.isGasPresent(moon, pos, "nitrogen"), "nitrogen on the moon");
        helper.assertTrue(conditions.windLevel(moon, pos) == 1, "moon wind");
        helper.assertTrue(conditions.windLevel(orbit, pos) == 0, "orbit wind");
        helper.succeed();
    }
}
