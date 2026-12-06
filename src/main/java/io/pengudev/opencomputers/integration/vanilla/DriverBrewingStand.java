package io.pengudev.opencomputers.integration.vanilla;

import io.pengudev.opencomputers.api.driver.NamedBlock;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.api.prefab.DriverSidedBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;

public final class DriverBrewingStand extends DriverSidedBlockEntity {

    @Override
    public Class<?> getBlockEntityClass() {
        return BrewingStandBlockEntity.class;
    }

    @Override
    public ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        return new Environment((BrewingStandBlockEntity) level.getBlockEntity(pos));
    }

    public static final class Environment extends ManagedBlockEntityEnvironment<BrewingStandBlockEntity>
                                          implements NamedBlock {

        public Environment(BrewingStandBlockEntity stand) {
            super(stand, "brewing_stand");
        }

        @Override
        public String preferredName() {
            return "brewing_stand";
        }

        @Callback(doc = "function():number -- Get the number of ticks remaining of the current brewing operation.")
        public Object[] getBrewTime(Context context, Arguments args) {
            return new Object[] { ContainerDataAccess.get(target, BrewingStandBlockEntity.class, 0) };
        }
    }
}
