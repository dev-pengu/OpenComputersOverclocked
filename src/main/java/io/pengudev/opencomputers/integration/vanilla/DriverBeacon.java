package io.pengudev.opencomputers.integration.vanilla;

import io.pengudev.opencomputers.api.driver.NamedBlock;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.api.prefab.DriverSidedBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;

public final class DriverBeacon extends DriverSidedBlockEntity {

    @Override
    public Class<?> getBlockEntityClass() {
        return BeaconBlockEntity.class;
    }

    @Override
    public ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        return new Environment((BeaconBlockEntity) level.getBlockEntity(pos));
    }

    public static final class Environment extends ManagedBlockEntityEnvironment<BeaconBlockEntity>
                                          implements NamedBlock {

        public Environment(BeaconBlockEntity beacon) {
            super(beacon, "beacon");
        }

        @Override
        public String preferredName() {
            return "beacon";
        }

        private int data(int index) {
            return ContainerDataAccess.get(target, BeaconBlockEntity.class, index);
        }

        @Callback(doc = "function():number -- Get the number of levels for this beacon.")
        public Object[] getLevels(Context context, Arguments args) {
            return new Object[] { data(0) };
        }

        @Callback(doc = "function():string -- Get the name of the active primary effect, e.g. minecraft:speed.")
        public Object[] getPrimaryEffect(Context context, Arguments args) {
            return new Object[] { effectName(data(1)) };
        }

        @Callback(doc = "function():string -- Get the name of the active secondary effect, e.g. minecraft:speed.")
        public Object[] getSecondaryEffect(Context context, Arguments args) {
            return new Object[] { effectName(data(2)) };
        }

        private static String effectName(int id) {
            MobEffect effect = id >= 0 ? MobEffect.byId(id) : null;
            var key = effect == null ? null : BuiltInRegistries.MOB_EFFECT.getKey(effect);
            return key == null ? null : key.toString();
        }
    }
}
