package io.pengudev.opencomputers.common.blockentity;

import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.BlockEntityEnvironment;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.server.navigation.Waypoints;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

/**
 * A waypoint: a labeled point of reference that navigation upgrades find, with the redstone signal going into it.
 * It's a {@code waypoint} component too, to get and set its label.
 */
public class WaypointBlockEntity extends BlockEntityEnvironment implements Waypoints.Waypoint {

    public static final int MAX_LABEL_LENGTH = 32;
    private static final String TAG_LABEL = "oc:label";

    private String label = "";
    private boolean registered;

    public WaypointBlockEntity(BlockPos pos, BlockState state) {
        super(OCBlockEntities.WAYPOINT.get(), pos, state);
        node = NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network).withComponent("waypoint").create();
    }

    @Override
    public Level level() {
        return level;
    }

    @Override
    public BlockPos position() {
        return worldPosition;
    }

    @Override
    public Direction facing() {
        return Rotation.facing(getBlockState());
    }

    @Override
    public synchronized String label() {
        return label;
    }

    @Override
    public int maxInput() {
        return level == null ? 0 : Math.min(15, level.getBestNeighborSignal(worldPosition));
    }

    @Override
    public @Nullable String address() {
        return node == null ? null : node.address();
    }

    public void setLabel(String value) {
        synchronized (this) {
            label = value.length() > MAX_LABEL_LENGTH ? value.substring(0, MAX_LABEL_LENGTH) : value;
        }
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    // ----------------------------------------------------------------------- //

    @Callback(doc = "function(): string -- Get the current label of this waypoint.")
    public Object[] getLabel(Context context, Arguments args) {
        return new Object[] { label() };
    }

    @Callback(doc = "function(value:string) -- Set the label for this waypoint.")
    public Object[] setLabel(Context context, Arguments args) {
        setLabel(args.checkString(0));
        context.pause(0.5);
        return null;
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void serverTick() {
        super.serverTick();
        if (!registered) {
            registered = true;
            Waypoints.add(this);
        }
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        Waypoints.remove(this);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        Waypoints.remove(this);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        label = tag.getString(TAG_LABEL);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putString(TAG_LABEL, label());
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putString(TAG_LABEL, label());
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        label = tag.getString(TAG_LABEL);
    }

    @Override
    public @Nullable net.minecraft.network.protocol.Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet) {
        handleUpdateTag(packet.getTag() == null ? new CompoundTag() : packet.getTag());
    }
}
