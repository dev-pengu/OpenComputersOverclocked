package io.pengudev.opencomputers.common.blockentity;

import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.SidedEnvironment;
import io.pengudev.opencomputers.api.prefab.BlockEntityEnvironment;
import io.pengudev.opencomputers.common.block.KeyboardBlock;
import io.pengudev.opencomputers.common.block.ScreenBlock;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.common.network.packet.TextBufferPacket;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.server.component.ScreenTextBuffer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

public class ScreenBlockEntity extends BlockEntityEnvironment implements SidedEnvironment, EnvironmentHost {

    private static final String TAG_BUFFER = "oc:buffer";

    private final ScreenTextBuffer buffer;
    private final ChangeTracker changes = new ChangeTracker(this);

    public ScreenBlockEntity(BlockPos pos, BlockState state) {
        super(OCBlockEntities.SCREEN.get(), pos, state);
        int tier = state.getBlock() instanceof ScreenBlock block ? block.tier() : 0;
        buffer = new ScreenTextBuffer(this, tier);
        node = buffer.node();
    }

    public ScreenTextBuffer buffer() {
        return buffer;
    }

    public int tier() {
        return buffer.tier();
    }

    public Direction facing() {
        return Rotation.facing(getBlockState());
    }

    public boolean hasKeyboard() {
        if (level == null) {
            return false;
        }
        for (Direction side : Direction.values()) {
            if (level.getBlockState(worldPosition.relative(side)).getBlock() instanceof KeyboardBlock) {
                return true;
            }
        }
        return false;
    }

    private boolean isKeyboard(Direction side) {
        return level != null && level.isLoaded(worldPosition.relative(side)) &&
                level.getBlockEntity(worldPosition.relative(side)) instanceof KeyboardBlockEntity;
    }

    @Override
    public @Nullable Node sidedNode(Direction side) {
        return side != facing() || isKeyboard(side) ? node : null;
    }

    @Override
    public boolean canConnect(Direction side) {
        return side != facing();
    }

    // ----------------------------------------------------------------------- //

    public void serverTick() {
        super.serverTick();
        changes.apply();
        byte[] operations = buffer.takePendingOperations();
        if (operations != null && level != null) {
            setChanged();
            NetworkService.sendToAllPlayersTrackingChunk(level.getChunkAt(worldPosition),
                    new TextBufferPacket(worldPosition, operations));
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        buffer.load(tag.getCompound(TAG_BUFFER));
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        CompoundTag bufferNbt = new CompoundTag();
        buffer.save(bufferNbt);
        tag.put(TAG_BUFFER, bufferNbt);
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        tag.put(TAG_BUFFER, buffer.saveClientState());
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        buffer.loadClientState(tag.getCompound(TAG_BUFFER));
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) {
            handleUpdateTag(packet.getTag());
        }
    }

    // ----------------------------------------------------------------------- //
    // EnvironmentHost

    @Override
    public Level level() {
        return level;
    }

    @Override
    public double xPosition() {
        return worldPosition.getX() + 0.5;
    }

    @Override
    public double yPosition() {
        return worldPosition.getY() + 0.5;
    }

    @Override
    public double zPosition() {
        return worldPosition.getZ() + 0.5;
    }

    @Override
    public void markDirty() {
        changes.markChanged();
    }
}
