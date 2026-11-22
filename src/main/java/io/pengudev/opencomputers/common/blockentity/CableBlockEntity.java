package io.pengudev.opencomputers.common.blockentity;

import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.BlockEntityEnvironment;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public class CableBlockEntity extends BlockEntityEnvironment {

    public CableBlockEntity(BlockPos pos, BlockState state) {
        super(OCBlockEntities.CABLE.get(), pos, state);
        node = NetworkAPIImpl.INSTANCE.newNode(this, Visibility.None).create();
    }
}
