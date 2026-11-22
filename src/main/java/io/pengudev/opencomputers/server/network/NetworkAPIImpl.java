package io.pengudev.opencomputers.server.network;

import io.pengudev.opencomputers.api.module.NetworkAPI;
import io.pengudev.opencomputers.api.network.*;
import io.pengudev.opencomputers.api.network.builder.ComponentBuilder;
import io.pengudev.opencomputers.api.network.builder.ComponentConnectorBuilder;
import io.pengudev.opencomputers.api.network.builder.ConnectorBuilder;
import io.pengudev.opencomputers.api.network.builder.NodeBuilder;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.NetworkConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.fml.util.thread.EffectiveSide;

import org.jetbrains.annotations.Nullable;

/** Implementation of the network API module. */
public final class NetworkAPIImpl implements NetworkAPI {

    public static final NetworkAPIImpl INSTANCE = new NetworkAPIImpl();

    private NetworkAPIImpl() {}

    // ----------------------------------------------------------------------- //

    @Override
    public void joinOrCreateNetwork(BlockEntity blockEntity) {
        Level level = blockEntity.getLevel();
        if (blockEntity.isRemoved() || level == null || level.isClientSide()) {
            return;
        }
        BlockPos pos = blockEntity.getBlockPos();
        for (Direction side : Direction.values()) {
            BlockPos neighborPos = pos.relative(side);
            if (!level.isLoaded(neighborPos)) {
                continue;
            }
            if (!(getNetworkNode(blockEntity, side) instanceof NodeImpl node)) {
                continue;
            }
            BlockEntity neighborBlockEntity = level.getBlockEntity(neighborPos);
            if (getNetworkNode(neighborBlockEntity, side.getOpposite()) instanceof NodeImpl neighbor &&
                    neighbor != node && neighbor.network != null) {
                if (canConnectBasedOnColor(blockEntity, neighborBlockEntity)) {
                    neighbor.connect(node);
                } else {
                    node.disconnect(neighbor);
                }
            }
            if (node.network == null) {
                joinNewNetwork(node);
            }
        }
    }

    /** The node a block entity exposes on the specified side, if any. */
    public static @Nullable Node getNetworkNode(@Nullable BlockEntity blockEntity, Direction side) {
        if (blockEntity instanceof SidedEnvironment host) {
            return host.sidedNode(side);
        }
        if (blockEntity instanceof Environment host) {
            if (host instanceof SidedComponent sided && !sided.canConnectNode(side)) {
                return null;
            }
            return host.node();
        }
        return null;
    }

    private static DyeColor cableColor(@Nullable BlockEntity blockEntity) {
        return blockEntity instanceof CableColored cable ? cable.cableColor() : DyeColor.LIGHT_GRAY;
    }

    private static boolean canConnectBasedOnColor(BlockEntity a, @Nullable BlockEntity b) {
        DyeColor colorA = cableColor(a);
        DyeColor colorB = cableColor(b);
        return colorA == colorB || colorA == DyeColor.LIGHT_GRAY || colorB == DyeColor.LIGHT_GRAY;
    }

    @Override
    public void joinNewNetwork(Node node) {
        if (node instanceof NodeImpl impl && impl.network == null) {
            new ComponentNetwork(impl);
        }
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void joinWirelessNetwork(WirelessEndpoint endpoint) {
        WirelessNetwork.add(endpoint);
    }

    @Override
    public void updateWirelessNetwork(WirelessEndpoint endpoint) {
        WirelessNetwork.update(endpoint);
    }

    @Override
    public void leaveWirelessNetwork(WirelessEndpoint endpoint) {
        WirelessNetwork.remove(endpoint);
    }

    @Override
    public void leaveWirelessNetwork(WirelessEndpoint endpoint, ResourceKey<Level> dimension) {
        WirelessNetwork.remove(endpoint, dimension);
    }

    @Override
    public void sendWirelessPacket(WirelessEndpoint source, double strength, Packet packet) {
        for (WirelessEndpoint endpoint : WirelessNetwork.computeReachableFrom(source, strength)) {
            endpoint.receivePacket(packet, source);
        }
    }

    // ----------------------------------------------------------------------- //

    @Override
    public NodeBuilder newNode(Environment host, Visibility reachability) {
        return new NodeBuilderImpl(host, reachability);
    }

    @Override
    public Packet newPacket(String source, String destination, int port, Object[] data) {
        NetworkPacket packet = new NetworkPacket(source, destination, port, data, NetworkPacket.DEFAULT_TTL);
        // The size check happens here rather than in the packet itself, so loading saved packets never fails.
        int maxSize = ConfigModules.get(NetworkConfig.class).maxNetworkPacketSize;
        if (packet.size() > maxSize) {
            throw new IllegalArgumentException("packet too big (max " + maxSize + ")");
        }
        return packet;
    }

    @Override
    public Packet newPacket(CompoundTag nbt) {
        return NetworkPacket.load(nbt);
    }

    // ----------------------------------------------------------------------- //
    // Node builders. Nodes only exist on the server; on the client the builders return null.
    // Note: this relies on Forge's effective side, so threads that create nodes (e.g. machine worker threads)
    // must belong to the server thread group (SidedThreadGroups.SERVER).

    private static boolean isServer() {
        return EffectiveSide.get().isServer();
    }

    private record NodeBuilderImpl(Environment host, Visibility reachability) implements NodeBuilder {

        @Override
        public ComponentBuilder withComponent(String name, Visibility visibility) {
            return new ComponentBuilderImpl(host, reachability, name, visibility);
        }

        @Override
        public ComponentBuilder withComponent(String name) {
            return withComponent(name, reachability);
        }

        @Override
        public ConnectorBuilder withConnector(double bufferSize) {
            return new ConnectorBuilderImpl(host, reachability, bufferSize);
        }

        @Override
        public ConnectorBuilder withConnector() {
            return withConnector(0);
        }

        @Override
        public Node create() {
            return isServer() ? new NodeImpl(host, reachability) : null;
        }
    }

    private record ComponentBuilderImpl(Environment host, Visibility reachability, String name,
                                        Visibility visibility)
            implements ComponentBuilder {

        @Override
        public ComponentConnectorBuilder withConnector(double bufferSize) {
            return new ComponentConnectorBuilderImpl(host, reachability, name, visibility, bufferSize);
        }

        @Override
        public ComponentConnectorBuilder withConnector() {
            return withConnector(0);
        }

        @Override
        public Component create() {
            return isServer() ? new ComponentImpl(host, reachability, name, visibility) : null;
        }
    }

    private record ConnectorBuilderImpl(Environment host, Visibility reachability, double bufferSize)
            implements ConnectorBuilder {

        @Override
        public ComponentConnectorBuilder withComponent(String name, Visibility visibility) {
            return new ComponentConnectorBuilderImpl(host, reachability, name, visibility, bufferSize);
        }

        @Override
        public ComponentConnectorBuilder withComponent(String name) {
            return withComponent(name, reachability);
        }

        @Override
        public Connector create() {
            return isServer() ? new ConnectorImpl(host, reachability, bufferSize) : null;
        }
    }

    private record ComponentConnectorBuilderImpl(Environment host, Visibility reachability, String name,
                                                 Visibility visibility, double bufferSize)
            implements ComponentConnectorBuilder {

        @Override
        public ComponentConnector create() {
            return isServer() ? new ComponentConnectorImpl(host, reachability, name, visibility, bufferSize) : null;
        }
    }
}
