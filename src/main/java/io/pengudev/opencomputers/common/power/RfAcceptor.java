package io.pengudev.opencomputers.common.power;

import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.Node;

import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;

import org.jetbrains.annotations.Nullable;

import java.util.function.DoubleSupplier;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Forge Energy (RF) accepted directly by a block that uses power: on each side with a node, into
 * that node's network, converted at {@code rfPerEnergy}, up to the block's
 * rate per tick over all its sides together.
 */
public final class RfAcceptor {

    private final Function<@Nullable Direction, @Nullable Node> nodeForSide;
    private final Supplier<@Nullable Level> level;
    private final DoubleSupplier rate;

    @SuppressWarnings("unchecked")
    private final LazyOptional<IEnergyStorage>[] sides = new LazyOptional[7];

    private double receivedThisTick;
    private long tick = -1;

    /**
     * @param nodeForSide the node power from the side goes to (null for none), its network's
     *                    connectors take it
     * @param rate        the most energy (not RF) the block takes per tick
     */
    public RfAcceptor(
                      Function<@Nullable Direction, @Nullable Node> nodeForSide,
                      Supplier<@Nullable Level> level,
                      DoubleSupplier rate) {
        this.nodeForSide = nodeForSide;
        this.level = level;
        this.rate = rate;
    }

    private static @Nullable Connector connectorFor(@Nullable Node node) {
        if (node == null || node.network() == null) {
            return null;
        }
        if (node instanceof Connector connector) {
            return connector;
        }
        for (Node other : node.network().nodes()) {
            if (other instanceof Connector connector) {
                return connector;
            }
        }
        return null;
    }

    synchronized double budget() {
        Level level = this.level.get();
        if (level == null) {
            return 0;
        }
        if (level.getGameTime() != tick) {
            tick = level.getGameTime();
            receivedThisTick = 0;
        }
        return Math.max(0, rate.getAsDouble() - receivedThisTick);
    }

    synchronized void received(double amount) {
        receivedThisTick += amount;
    }

    public @Nullable <T> LazyOptional<T> capability(
                                                    Capability<T> capability, @Nullable Direction side) {
        if (capability != ForgeCapabilities.ENERGY) {
            return null;
        }
        int index = side == null ? 6 : side.get3DDataValue();
        if (sides[index] == null) {
            sides[index] = LazyOptional.of(
                    () -> new RfInput(() -> connectorFor(nodeForSide.apply(side)), this));
        }
        return sides[index].cast();
    }

    public void invalidate() {
        for (int i = 0; i < sides.length; i++) {
            if (sides[i] != null) {
                sides[i].invalidate();
                sides[i] = null;
            }
        }
    }
}
