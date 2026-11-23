package io.pengudev.opencomputers.common.blockentity;

import io.pengudev.opencomputers.common.registry.OCBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A creative source of Forge Energy (RF), for testing
 */
public class CreativeRfGeneratorBlockEntity extends BlockEntity {

    public static final int PUSH_PER_TICK = 1_000_000;

    private final LazyOptional<IEnergyStorage> energy = LazyOptional.of(InfiniteEnergy::new);

    public CreativeRfGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(OCBlockEntities.CREATIVE_RF_GENERATOR.get(), pos, state);
    }

    public void serverTick() {
        for (Direction side : Direction.values()) {
            BlockPos pos = worldPosition.relative(side);
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockEntity neighbor = level.getBlockEntity(pos);
            if (neighbor == null || neighbor instanceof CreativeRfGeneratorBlockEntity) {
                continue;
            }
            neighbor.getCapability(ForgeCapabilities.ENERGY, side.getOpposite()).ifPresent(storage -> {
                if (storage.canReceive()) {
                    storage.receiveEnergy(PUSH_PER_TICK, false);
                }
            });
        }
    }

    private static final class InfiniteEnergy implements IEnergyStorage {

        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            return 0;
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            return Math.max(0, maxExtract);
        }

        @Override
        public int getEnergyStored() {
            return Integer.MAX_VALUE;
        }

        @Override
        public int getMaxEnergyStored() {
            return Integer.MAX_VALUE;
        }

        @Override
        public boolean canExtract() {
            return true;
        }

        @Override
        public boolean canReceive() {
            return false;
        }
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> capability, @Nullable Direction side) {
        return capability == ForgeCapabilities.ENERGY ? energy.cast() : super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        energy.invalidate();
    }
}
