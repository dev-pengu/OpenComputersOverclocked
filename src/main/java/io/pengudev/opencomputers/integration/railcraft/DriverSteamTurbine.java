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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import mods.railcraft.world.level.block.entity.SteamTurbineBlockEntity;
import mods.railcraft.world.module.SteamTurbineModule;

import java.util.Optional;

/** Steam turbines, from any of their blocks: output and rotor. Energy and tanks come from the generic drivers. */
public final class DriverSteamTurbine extends DriverSidedBlockEntity {

    @Override
    public Class<?> getBlockEntityClass() {
        return SteamTurbineBlockEntity.class;
    }

    @Override
    public ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        return new Environment((SteamTurbineBlockEntity) level.getBlockEntity(pos));
    }

    public static final class Environment extends ManagedBlockEntityEnvironment<SteamTurbineBlockEntity>
                                          implements NamedBlock {

        public Environment(SteamTurbineBlockEntity turbine) {
            super(turbine, "steam_turbine");
        }

        @Override
        public String preferredName() {
            return "steam_turbine";
        }

        private Optional<SteamTurbineModule> turbine() {
            return target.getMasterBlockEntity().map(SteamTurbineBlockEntity::getSteamTurbineModule);
        }

        private static Object[] notFormed() {
            return new Object[] { null, ErrorMessage.TURBINE_NOT_FORMED };
        }

        @Callback(doc = "function():boolean -- Get whether the turbine is formed (a complete multiblock).")
        public Object[] isFormed(Context context, Arguments args) {
            return new Object[] { target.isFormed() };
        }

        @Callback(doc = "function():number -- Returns the output of the steam turbine, in charge per tick (averaged).")
        public Object[] getTurbineOutput(Context context, Arguments args) {
            return turbine().map(it -> new Object[] { it.getOperatingRatio() * SteamTurbineModule.CHARGE_OUTPUT })
                    .orElseGet(Environment::notFormed);
        }

        @Callback(doc = "function():number -- Returns the durability of the rotor in percent (0 without a rotor).")
        public Object[] getTurbineRotorStatus(Context context, Arguments args) {
            return turbine().map(it -> {
                ItemStack rotor = it.getRotorContainer().getItem(0);
                if (rotor.isEmpty() || !rotor.isDamageableItem()) {
                    return new Object[] { 0 };
                }
                return new Object[] { 100 - (int) (rotor.getDamageValue() * 100.0 / rotor.getMaxDamage()) };
            }).orElseGet(Environment::notFormed);
        }

        @Callback(doc = "function():boolean -- Returns whether the rotor is missing or more than 75% worn.")
        public Object[] needsMaintenance(Context context, Arguments args) {
            return turbine().map(it -> new Object[] { it.needsMaintenance() }).orElseGet(Environment::notFormed);
        }
    }
}
