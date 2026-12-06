package io.pengudev.opencomputers.common.blockentity;

import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.Environment;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.SidedEnvironment;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.util.PowerBalancer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The power distributor: shares energy between the separate networks on its sides, without connecting them. Its
 * lights show how full they are, together.
 */
public class PowerDistributorBlockEntity extends BlockEntity implements SidedEnvironment {

    private static final String TAG_CONNECTORS = "oc:connector";
    private static final String TAG_RATIO = "oc:ratio";

    private final Node[] nodes = new Node[6];
    private boolean addedToNetwork;
    private float ratio;
    private float sentRatio = -1;

    public PowerDistributorBlockEntity(BlockPos pos, BlockState state) {
        super(OCBlockEntities.POWER_DISTRIBUTOR.get(), pos, state);
        Environment host = new Environment() {

            @Override
            public Node node() {
                return null;
            }

            @Override
            public void onConnect(Node node) {}

            @Override
            public void onDisconnect(Node node) {}

            @Override
            public void onMessage(Message message) {}
        };
        double buffer = ConfigModules.get(PowerConfig.class).distributorBuffer;
        for (Direction side : Direction.values()) {
            nodes[side.get3DDataValue()] = NetworkAPIImpl.INSTANCE.newNode(host, Visibility.None)
                    .withConnector(buffer)
                    .create();
        }
    }

    public float ratio() {
        return ratio;
    }

    @Override
    public @Nullable Node sidedNode(Direction side) {
        return nodes[side.get3DDataValue()];
    }

    @Override
    public boolean canConnect(Direction side) {
        return true;
    }

    public void serverTick() {
        if (!addedToNetwork) {
            addedToNetwork = true;
            NetworkAPIImpl.INSTANCE.joinOrCreateNetwork(this);
        }
        if (level.getGameTime() % (long) ConfigModules.get(PowerConfig.class).tickFrequency != 0) {
            return;
        }
        List<Connector> connectors = new ArrayList<>();
        for (Node node : nodes) {
            if (node instanceof Connector connector) {
                connectors.add(connector);
            }
        }
        ratio = (float) PowerBalancer.balance(connectors).ratio();
        if (Math.abs(ratio - sentRatio) > 0.05 || ratio == 0 && sentRatio != 0 || ratio == 1 && sentRatio != 1) {
            sentRatio = ratio;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private void removeNodes() {
        for (Node node : nodes) {
            if (node != null) {
                node.remove();
            }
        }
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        removeNodes();
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        removeNodes();
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        ListTag list = tag.getList(TAG_CONNECTORS, Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(list.size(), nodes.length); i++) {
            if (nodes[i] != null) {
                nodes[i].load(list.getCompound(i));
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ListTag list = new ListTag();
        for (Node node : nodes) {
            CompoundTag nodeTag = new CompoundTag();
            if (node != null) {
                node.save(nodeTag);
            }
            list.add(nodeTag);
        }
        tag.put(TAG_CONNECTORS, list);
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putFloat(TAG_RATIO, ratio);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        ratio = tag.getFloat(TAG_RATIO);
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
