package io.pengudev.opencomputers.common.blockentity;

import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.BlockEntityEnvironment;
import io.pengudev.opencomputers.common.block.CableBlock;
import io.pengudev.opencomputers.common.facade.FacadeSet;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.server.network.CableColored;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class CableBlockEntity extends BlockEntityEnvironment implements CableColored {

    public static final ModelProperty<FacadeSet> FACADES = new ModelProperty<>();
    private static final String FACADES_TAG = "facades";

    private FacadeSet facades = FacadeSet.EMPTY;

    public CableBlockEntity(BlockPos pos, BlockState state) {
        super(OCBlockEntities.CABLE.get(), pos, state);
        node = NetworkAPIImpl.INSTANCE.newNode(this, Visibility.None).create();
    }

    @Override
    public DyeColor cableColor() {
        BlockState state = getBlockState();
        return state.hasProperty(CableBlock.COLOR) ? state.getValue(CableBlock.COLOR) : DyeColor.LIGHT_GRAY;
    }

    public FacadeSet facades() {
        return facades;
    }

    public void setFacade(Direction side, @Nullable BlockState facade) {
        setFacade(side, facade, false);
    }

    public void setFacade(Direction side, @Nullable BlockState facade, boolean ae2) {
        FacadeSet changed = facades.with(side, facade, ae2);
        if (changed.equals(facades)) {
            return;
        }
        facades = changed;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    private void refreshModel() {
        requestModelDataUpdate();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);
        }
    }

    @Override
    public @NotNull ModelData getModelData() {
        return facades.isEmpty() ? ModelData.EMPTY : ModelData.builder().with(FACADES, facades).build();
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        facades = FacadeSet.load(tag.getCompound(FACADES_TAG));
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!facades.isEmpty()) {
            tag.put(FACADES_TAG, facades.save());
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.put(FACADES_TAG, facades.save());
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        facades = FacadeSet.load(tag.getCompound(FACADES_TAG));
        refreshModel();
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet) {
        handleUpdateTag(packet.getTag() == null ? new CompoundTag() : packet.getTag());
    }
}
