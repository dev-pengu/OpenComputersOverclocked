package io.pengudev.opencomputers.integration.adastra;

import io.pengudev.opencomputers.server.component.WorldConditions;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import earth.terrarium.adastra.api.planets.PlanetApi;
import earth.terrarium.adastra.api.systems.GravityApi;
import earth.terrarium.adastra.api.systems.OxygenApi;

/**
 * Ad Astra's planets for the world sensor card. Gravity and oxygen are
 * Ad Astra's at the device's position, so gravity normalizers and oxygen distributors count. Ad Astra knows no other
 * gases nor wind: other gases are taken to be in worlds with an oxygen atmosphere (Earth-like ones) only, and only
 * orbits have no wind.
 */
public final class AdAstraWorldConditions implements WorldConditions {

    @Override
    public double gravity(Level level, BlockPos pos) {
        return GravityApi.API.getGravity(level, pos);
    }

    @Override
    public boolean hasBreathableAtmosphere(Level level, BlockPos pos) {
        return OxygenApi.API.hasOxygen(level, pos);
    }

    @Override
    public boolean isGasPresent(Level level, BlockPos pos, String gas) {
        return gas.equals("oxygen") ? OxygenApi.API.hasOxygen(level, pos) : OxygenApi.API.hasOxygen(level);
    }

    @Override
    public double windLevel(Level level, BlockPos pos) {
        return PlanetApi.API.isSpace(level) ? 0 : 1;
    }
}
