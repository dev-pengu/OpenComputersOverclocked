package io.pengudev.opencomputers.integration.appeng;

import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.api.prefab.DriverSidedBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

import appeng.blockentity.networking.ControllerBlockEntity;

/** ME controllers: their network. */
public final class DriverController extends DriverSidedBlockEntity {

    @Override
    public Class<?> getBlockEntityClass() {
        return ControllerBlockEntity.class;
    }

    @Override
    public ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        return new Environment(level, pos);
    }

    public static final class Environment extends NetworkControl {

        public Environment(Level level, BlockPos pos) {
            super(level, pos, "me_controller");
        }

        @Override
        public int priority() {
            return 5;
        }
    }
}
