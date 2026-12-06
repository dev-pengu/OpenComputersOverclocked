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
import net.minecraft.world.level.block.entity.ComparatorBlockEntity;

public final class DriverComparator extends DriverSidedBlockEntity {

    @Override
    public Class<?> getBlockEntityClass() {
        return ComparatorBlockEntity.class;
    }

    @Override
    public ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        return new Environment((ComparatorBlockEntity) level.getBlockEntity(pos));
    }

    public static final class Environment extends ManagedBlockEntityEnvironment<ComparatorBlockEntity>
                                          implements NamedBlock {

        public Environment(ComparatorBlockEntity comparator) {
            super(comparator, "comparator");
        }

        @Override
        public String preferredName() {
            return "comparator";
        }

        @Callback(doc = "function():number -- Get the strength of the comparators output signal.")
        public Object[] getOutputSignal(Context context, Arguments args) {
            return new Object[] { target.getOutputSignal() };
        }
    }
}
