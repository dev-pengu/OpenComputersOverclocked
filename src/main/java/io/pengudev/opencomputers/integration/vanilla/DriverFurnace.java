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
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;

/** Furnaces, blast furnaces and smokers. */
public final class DriverFurnace extends DriverSidedBlockEntity {

    @Override
    public Class<?> getBlockEntityClass() {
        return AbstractFurnaceBlockEntity.class;
    }

    @Override
    public ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        return new Environment((AbstractFurnaceBlockEntity) level.getBlockEntity(pos));
    }

    public static final class Environment extends ManagedBlockEntityEnvironment<AbstractFurnaceBlockEntity>
                                          implements NamedBlock {

        public Environment(AbstractFurnaceBlockEntity furnace) {
            super(furnace, "furnace");
        }

        @Override
        public String preferredName() {
            return "furnace";
        }

        private int data(int index) {
            return ContainerDataAccess.get(target, AbstractFurnaceBlockEntity.class, index);
        }

        @Callback(doc = "function():number -- The number of ticks that the furnace will keep burning from the last consumed fuel.")
        public Object[] getBurnTime(Context context, Arguments args) {
            return new Object[] { data(0) };
        }

        @Callback(doc = "function():number -- The number of ticks that the current item has been cooking for.")
        public Object[] getCookTime(Context context, Arguments args) {
            return new Object[] { data(2) };
        }

        @Callback(doc = "function():number -- The number of ticks that the currently burning fuel lasts in total.")
        public Object[] getCurrentItemBurnTime(Context context, Arguments args) {
            return new Object[] { data(1) };
        }

        @Callback(doc = "function():boolean -- Get whether the furnace is currently active.")
        public Object[] isBurning(Context context, Arguments args) {
            return new Object[] { data(0) > 0 };
        }
    }
}
