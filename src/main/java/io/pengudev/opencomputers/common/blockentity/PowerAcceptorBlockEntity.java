package io.pengudev.opencomputers.common.blockentity;

import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.BlockEntityEnvironment;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The power acceptor: a place to supply energy to its network, which cables and generators of other
 * mods push into it from any side. It takes no more than the network can store, up to its rate per
 * tick.
 */
public class PowerAcceptorBlockEntity extends BlockEntityEnvironment {

    private final LazyOptional<IEnergyStorage> energy = LazyOptional.of(EnergyInput::new);

    private double receivedThisTick;

    private long tick = -1;

    public PowerAcceptorBlockEntity(BlockPos pos, BlockState state) {
        super(OCBlockEntities.POWER_ACCEPTOR.get(), pos, state);
        node = NetworkAPIImpl.INSTANCE
                .newNode(this, Visibility.None)
                .withConnector(ConfigModules.get(PowerConfig.class).powerAcceptorBuffer)
                .create();
    }

    @Override
    public void onMessage(Message message) {}

    private @Nullable Connector connector() {
        return node instanceof Connector connector && connector.network() != null ? connector : null;
    }

    synchronized int receive(int rf, boolean simulate) {
        PowerConfig config = ConfigModules.get(PowerConfig.class);
        Connector connector = connector();
        if (connector == null || config.ignorePower || rf <= 0 || level == null) {
            return 0;
        }
        if (level.getGameTime() != tick) {
            tick = level.getGameTime();
            receivedThisTick = 0;
        }
        double demand = Math.max(0, connector.globalBufferSize() - connector.globalBuffer());
        double room = Math.min(demand, config.powerAcceptorRate - receivedThisTick);
        int accepted = (int) Math.min(rf, Math.floor(room * config.rfPerEnergy));
        if (accepted <= 0) {
            return 0;
        }
        if (!simulate) {
            double amount = accepted / config.rfPerEnergy;
            double rejected = connector.changeBuffer(amount);
            receivedThisTick += amount - rejected;
            accepted -= (int) Math.ceil(rejected * config.rfPerEnergy);
        }
        return Math.max(0, accepted);
    }

    private final class EnergyInput implements IEnergyStorage {

        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            return receive(maxReceive, simulate);
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            return 0;
        }

        @Override
        public int getEnergyStored() {
            Connector connector = connector();
            return connector == null ? 0 : toRf(connector.globalBuffer());
        }

        @Override
        public int getMaxEnergyStored() {
            Connector connector = connector();
            return connector == null ? 0 : toRf(connector.globalBufferSize());
        }

        @Override
        public boolean canExtract() {
            return false;
        }

        @Override
        public boolean canReceive() {
            return !ConfigModules.get(PowerConfig.class).ignorePower;
        }

        private static int toRf(double energy) {
            return (int) Math.min(Integer.MAX_VALUE, energy * ConfigModules.get(PowerConfig.class).rfPerEnergy);
        }
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(
                                                      @NotNull Capability<T> capability, @Nullable Direction side) {
        if (capability == ForgeCapabilities.ENERGY) {
            return energy.cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        energy.invalidate();
    }
}
