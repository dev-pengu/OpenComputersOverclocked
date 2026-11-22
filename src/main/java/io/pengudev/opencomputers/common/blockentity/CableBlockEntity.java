package io.pengudev.opencomputers.common.blockentity;

import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.BlockEntityEnvironment;
import io.pengudev.opencomputers.common.block.CableBlock;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.server.network.CableColored;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockState;

public class CableBlockEntity extends BlockEntityEnvironment implements CableColored {

    public CableBlockEntity(BlockPos pos, BlockState state) {
        super(OCBlockEntities.CABLE.get(), pos, state);
        node = NetworkAPIImpl.INSTANCE.newNode(this, Visibility.None).create();
    }

    @Override
    public DyeColor cableColor() {
        BlockState state = getBlockState();
        return state.hasProperty(CableBlock.COLOR) ? state.getValue(CableBlock.COLOR) : DyeColor.LIGHT_GRAY;
    }
}
