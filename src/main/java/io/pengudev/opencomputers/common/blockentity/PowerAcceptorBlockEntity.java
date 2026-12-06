package io.pengudev.opencomputers.common.blockentity;

import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.BlockEntityEnvironment;
import io.pengudev.opencomputers.common.power.RfAcceptor;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The power acceptor: a place to supply energy to its network, which cables and generators of other
 * mods push into it from any side. It takes no more than the network can store, up to its rate per
 * tick.
 */
public class PowerAcceptorBlockEntity extends BlockEntityEnvironment {

    private final RfAcceptor rfAcceptor = new RfAcceptor(side -> node, this::getLevel,
            () -> ConfigModules.get(PowerConfig.class).powerAcceptorRate);

    public PowerAcceptorBlockEntity(BlockPos pos, BlockState state) {
        super(OCBlockEntities.POWER_ACCEPTOR.get(), pos, state);
        node = NetworkAPIImpl.INSTANCE
                .newNode(this, Visibility.None)
                .withConnector(ConfigModules.get(PowerConfig.class).powerAcceptorBuffer)
                .create();
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> capability, @Nullable Direction side) {
        LazyOptional<T> energy = rfAcceptor.capability(capability, side);
        return energy != null ? energy : super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        rfAcceptor.invalidate();
    }
}
