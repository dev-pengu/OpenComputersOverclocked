package io.pengudev.opencomputers.common.blockentity;

import io.pengudev.opencomputers.common.block.PrintBlock;
import io.pengudev.opencomputers.common.print.PrintData;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A placed 3D print: just its {@link PrintData}. Which state it's in, where it faces and its light are in the block
 * state, so toggling it is a plain block change, and the data only goes to clients when the chunk loads or the
 * print is placed. Never ticks.
 */
public class PrintBlockEntity extends BlockEntity {

    public static final ModelProperty<PrintData> DATA = new ModelProperty<>();

    private PrintData data = PrintData.EMPTY;

    public PrintBlockEntity(BlockPos pos, BlockState state) {
        super(OCBlockEntities.PRINT.get(), pos, state);
    }

    public PrintData data() {
        return data;
    }

    public void setData(PrintData data) {
        this.data = data;
        setChanged();
        if (level != null && level.isClientSide()) {
            refreshModel();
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
        return ModelData.builder().with(DATA, data).build();
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        data = PrintData.load(tag.getCompound(PrintData.TAG));
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put(PrintData.TAG, data.save());
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.put(PrintData.TAG, data.save());
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        data = PrintData.load(tag.getCompound(PrintData.TAG));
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

    public boolean isActive() {
        BlockState state = getBlockState();
        return state.hasProperty(PrintBlock.ACTIVE) && state.getValue(PrintBlock.ACTIVE);
    }
}
