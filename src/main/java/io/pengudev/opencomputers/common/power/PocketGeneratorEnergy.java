package io.pengudev.opencomputers.common.power;

import io.pengudev.opencomputers.common.item.PocketGeneratorItem;
import io.pengudev.opencomputers.common.item.data.PocketGeneratorData;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PowerConfig;

import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The pocket generator's RF, as other mods see it: they may charge it, e.g. wireless chargers charging a player's
 * items, and take from it, each at the configured rate. The energy lives in the stack's tag.
 */
public final class PocketGeneratorEnergy implements IEnergyStorage, ICapabilityProvider {

    private final ItemStack stack;
    private final LazyOptional<IEnergyStorage> holder = LazyOptional.of(() -> this);

    public PocketGeneratorEnergy(ItemStack stack) {
        this.stack = stack;
    }

    private static PowerConfig config() {
        return ConfigModules.get(PowerConfig.class);
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> capability, @Nullable Direction side) {
        return ForgeCapabilities.ENERGY.orEmpty(capability, holder);
    }

    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {
        int energy = getEnergyStored();
        int received = Math.max(0,
                Math.min(maxReceive, Math.min(config().pocketGeneratorReceiveRate, getMaxEnergyStored() - energy)));
        if (!simulate && received > 0) {
            PocketGeneratorData.setEnergy(stack, energy + received);
        }
        return received;
    }

    @Override
    public int extractEnergy(int maxExtract, boolean simulate) {
        int energy = getEnergyStored();
        int extracted = Math.max(0, Math.min(maxExtract, Math.min(config().pocketGeneratorTransferRate, energy)));
        if (!simulate && extracted > 0) {
            PocketGeneratorData.setEnergy(stack, energy - extracted);
        }
        return extracted;
    }

    @Override
    public int getEnergyStored() {
        return Math.min(PocketGeneratorData.energy(stack), getMaxEnergyStored());
    }

    @Override
    public int getMaxEnergyStored() {
        return PocketGeneratorItem.capacity();
    }

    @Override
    public boolean canExtract() {
        return config().pocketGeneratorTransferRate > 0;
    }

    @Override
    public boolean canReceive() {
        return config().pocketGeneratorReceiveRate > 0;
    }
}
