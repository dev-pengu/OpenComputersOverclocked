package io.pengudev.opencomputers.common.power;

import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PowerConfig;

import net.minecraftforge.energy.IEnergyStorage;

import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * One side of an {@link RfAcceptor}: Forge Energy (RF) going into a network, converted at {@code rfPerEnergy}, within
 * the block's rate per tick, as long as the network has room. Receive-only.
 */
final class RfInput implements IEnergyStorage {

    private final Supplier<@Nullable Connector> connector;
    private final RfAcceptor acceptor;

    RfInput(Supplier<@Nullable Connector> connector, RfAcceptor acceptor) {
        this.connector = connector;
        this.acceptor = acceptor;
    }

    private @Nullable Connector connector() {
        Connector connector = this.connector.get();
        return connector != null && connector.network() != null ? connector : null;
    }

    @Override
    public int receiveEnergy(int rf, boolean simulate) {
        PowerConfig config = ConfigModules.get(PowerConfig.class);
        Connector connector = connector();
        if (connector == null || config.ignorePower || rf <= 0) {
            return 0;
        }
        double demand = Math.max(0, connector.globalBufferSize() - connector.globalBuffer());
        double room = Math.min(demand, acceptor.budget());
        int accepted = (int) Math.min(rf, Math.floor(room * config.rfPerEnergy));
        if (accepted <= 0) {
            return 0;
        }
        if (!simulate) {
            double amount = accepted / config.rfPerEnergy;
            double rejected = connector.changeBuffer(amount);
            acceptor.received(amount - rejected);
            accepted -= (int) Math.ceil(rejected * config.rfPerEnergy);
        }
        return Math.max(0, accepted);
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
