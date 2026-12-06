package io.pengudev.opencomputers.integration.vanilla;

import io.pengudev.opencomputers.api.driver.NamedBlock;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.api.prefab.DriverSidedBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;

public final class DriverMobSpawner extends DriverSidedBlockEntity {

    @Override
    public Class<?> getBlockEntityClass() {
        return SpawnerBlockEntity.class;
    }

    @Override
    public ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        return new Environment((SpawnerBlockEntity) level.getBlockEntity(pos));
    }

    public static final class Environment extends ManagedBlockEntityEnvironment<SpawnerBlockEntity>
                                          implements NamedBlock {

        public Environment(SpawnerBlockEntity spawner) {
            super(spawner, "mob_spawner");
        }

        @Override
        public String preferredName() {
            return "mob_spawner";
        }

        @Callback(doc = "function():string -- Get the name of the entity that is being spawned by this spawner, e.g. minecraft:zombie.")
        public Object[] getSpawningMobName(Context context, Arguments args) {
            CompoundTag spawner = target.getSpawner().save(new CompoundTag());
            String id = spawner.getCompound("SpawnData").getCompound("entity").getString("id");
            return new Object[] { id.isEmpty() ? null : id };
        }
    }
}
