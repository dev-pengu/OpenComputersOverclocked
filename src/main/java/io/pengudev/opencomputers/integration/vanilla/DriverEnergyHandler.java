package io.pengudev.opencomputers.integration.vanilla;

import io.pengudev.opencomputers.api.driver.SidedBlock;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;

import org.jetbrains.annotations.Nullable;

/**
 * Energy storage of any block with Forge Energy, the original's driver for Redstone Flux blocks (provided with CoFH's
 * energy API then).
 */
public final class DriverEnergyHandler implements SidedBlock {

    static @Nullable IEnergyStorage storage(@Nullable BlockEntity blockEntity, @Nullable Direction side) {
        return blockEntity == null ? null :
                blockEntity.getCapability(ForgeCapabilities.ENERGY, side).resolve().orElse(null);
    }

    @Override
    public boolean worksWith(Level level, BlockPos pos, Direction side) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        return storage(blockEntity, null) != null || storage(blockEntity, side) != null;
    }

    @Override
    public ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        return new Environment(level.getBlockEntity(pos), side);
    }

    public static final class Environment extends ManagedBlockEntityEnvironment<BlockEntity> {

        private final Direction adapterSide;

        public Environment(BlockEntity blockEntity, Direction adapterSide) {
            super(blockEntity, "energy_handler");
            this.adapterSide = adapterSide;
        }

        private @Nullable IEnergyStorage storage(Arguments args) {
            if (args.count() > 0) {
                int value = args.checkInteger(0);
                if (value >= 0 && value < 6) {
                    return DriverEnergyHandler.storage(target, Direction.from3DDataValue(value));
                }
            }
            IEnergyStorage storage = DriverEnergyHandler.storage(target, null);
            return storage != null ? storage : DriverEnergyHandler.storage(target, adapterSide);
        }

        @Callback(doc = "function([side:number=6]):number -- Returns the amount of stored energy for the given side.")
        public Object[] getEnergyStored(Context context, Arguments args) {
            IEnergyStorage storage = storage(args);
            return new Object[] { storage == null ? 0 : storage.getEnergyStored() };
        }

        @Callback(doc = "function([side:number=6]):number -- Returns the maximum amount of stored energy for the given side.")
        public Object[] getMaxEnergyStored(Context context, Arguments args) {
            IEnergyStorage storage = storage(args);
            return new Object[] { storage == null ? 0 : storage.getMaxEnergyStored() };
        }

        @Callback(doc = "function([side:number=6]):boolean -- Returns whether energy can be taken out from the given side.")
        public Object[] isEnergyProvider(Context context, Arguments args) {
            IEnergyStorage storage = storage(args);
            return new Object[] { storage != null && storage.canExtract() };
        }

        @Callback(doc = "function([side:number=6]):boolean -- Returns whether energy can be put in from the given side.")
        public Object[] isEnergyReceiver(Context context, Arguments args) {
            IEnergyStorage storage = storage(args);
            return new Object[] { storage != null && storage.canReceive() };
        }
    }
}
