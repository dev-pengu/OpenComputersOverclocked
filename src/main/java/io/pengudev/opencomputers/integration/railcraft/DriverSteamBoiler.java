package io.pengudev.opencomputers.integration.railcraft;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.driver.NamedBlock;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.api.prefab.DriverSidedBlockEntity;
import io.pengudev.opencomputers.integration.vanilla.ManagedBlockEntityEnvironment;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

import mods.railcraft.world.level.block.entity.steamboiler.SteamBoilerBlockEntity;
import mods.railcraft.world.level.material.steam.SteamBoiler;
import mods.railcraft.world.module.SteamBoilerModule;

import java.util.Optional;

/**
 * Steam boilers, from any of their blocks (fireboxes and tanks): the boiler's heat and fire. Named
 * {@code boiler_firebox}.
 */
public final class DriverSteamBoiler extends DriverSidedBlockEntity {

    @Override
    public Class<?> getBlockEntityClass() {
        return SteamBoilerBlockEntity.class;
    }

    @Override
    public ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        return new Environment((SteamBoilerBlockEntity) level.getBlockEntity(pos));
    }

    public static final class Environment extends ManagedBlockEntityEnvironment<SteamBoilerBlockEntity>
                                          implements NamedBlock {

        public Environment(SteamBoilerBlockEntity boiler) {
            super(boiler, "boiler_firebox");
        }

        @Override
        public String preferredName() {
            return "boiler_firebox";
        }

        private Optional<SteamBoiler> boiler() {
            return target.getMasterBlockEntity()
                    .flatMap(master -> master.getModule(SteamBoilerModule.class))
                    .map(module -> ((SteamBoilerModule<?>) module).getBoiler());
        }

        private static Object[] notFormed() {
            return new Object[] { null, ErrorMessage.BOILER_NOT_FORMED };
        }

        @Callback(doc = "function():boolean -- Get whether the boiler is formed (a complete multiblock).")
        public Object[] isFormed(Context context, Arguments args) {
            return new Object[] { target.isFormed() };
        }

        @Callback(doc = "function():boolean -- Get whether the firebox is burning.")
        public Object[] isBurning(Context context, Arguments args) {
            return boiler().map(it -> new Object[] { it.isBurning() }).orElseGet(Environment::notFormed);
        }

        @Callback(doc = "function():boolean -- Get whether the firebox has fuel.")
        public Object[] hasFuel(Context context, Arguments args) {
            return boiler().map(it -> new Object[] { it.hasFuel() }).orElseGet(Environment::notFormed);
        }

        @Callback(doc = "function():number -- Get the temperature of the boiler.")
        public Object[] getTemperature(Context context, Arguments args) {
            return boiler().map(it -> new Object[] { it.getTemperature() }).orElseGet(Environment::notFormed);
        }

        @Callback(doc = "function():number -- Get the maximum temperature of the boiler.")
        public Object[] getMaxHeat(Context context, Arguments args) {
            return boiler().map(it -> new Object[] { it.getMaxTemperature() }).orElseGet(Environment::notFormed);
        }

        @Callback(doc = "function():boolean -- Get whether the boiler is hot enough to make steam.")
        public Object[] isSuperHeated(Context context, Arguments args) {
            return boiler().map(it -> new Object[] { it.isSuperHeated() }).orElseGet(Environment::notFormed);
        }
    }
}
