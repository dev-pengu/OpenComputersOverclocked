package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.component.RackBusConnectable;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.event.NetworkActivityEvent;
import io.pengudev.opencomputers.api.internal.Rack;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Packet;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.common.network.packet.NetworkActivityPacket;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.NetworkConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.network.PacketDistributor;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * The {@code modem} component of a wired network card: sends packets to the other cards in its network, and turns
 * packets on its open ports into {@code modem_message} signals. A wake message starts the computer when it arrives,
 * on any port.
 */
public class NetworkCard extends WakeMessageAware implements DeviceInfo, RackBusConnectable {

    private static final String TAG_OPEN_PORTS = "openPorts";

    protected final EnvironmentHost host;
    protected final Visibility visibility;

    protected final Set<Integer> openPorts = new TreeSet<>();

    private Map<String, String> deviceInfo;

    public NetworkCard(EnvironmentHost host) {
        this(host, false);
    }

    /**
     * @param wireless whether the card is wireless: wireless cards reach the whole network, and have a connector
     *                 for the energy sending costs
     */
    protected NetworkCard(EnvironmentHost host, boolean wireless) {
        this.host = host;
        this.visibility = host instanceof Rack ? Visibility.Neighbors : Visibility.Network;
        if (wireless) {
            setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network)
                    .withComponent("modem", Visibility.Neighbors)
                    .withConnector()
                    .create());
        } else {
            setNode(NetworkAPIImpl.INSTANCE.newNode(this, visibility)
                    .withComponent("modem", Visibility.Neighbors)
                    .create());
        }
    }

    protected int maxOpenPorts() {
        return ConfigModules.get(NetworkConfig.class).maxOpenPorts(0);
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        if (deviceInfo == null) {
            NetworkConfig config = ConfigModules.get(NetworkConfig.class);
            deviceInfo = Map.of(
                    DeviceAttribute.Class, DeviceClass.Network,
                    DeviceAttribute.Description, "Ethernet controller",
                    DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                    DeviceAttribute.Product, "42i520 (MPN-01)",
                    DeviceAttribute.Version, "1.0",
                    DeviceAttribute.Capacity, String.valueOf(config.maxNetworkPacketSize),
                    DeviceAttribute.Size, String.valueOf(maxOpenPorts()),
                    DeviceAttribute.Width, String.valueOf(config.maxNetworkPacketParts));
        }
        return deviceInfo;
    }

    // ----------------------------------------------------------------------- //

    @Callback(doc = "function(port:number):boolean -- Opens the specified port. Returns true if the port was opened.")
    public synchronized Object[] open(Context context, Arguments args) throws IOException {
        int port = checkPort(args.checkInteger(0));
        if (openPorts.contains(port)) {
            return new Object[] { false };
        }
        if (openPorts.size() >= maxOpenPorts()) {
            throw new IOException(ErrorMessage.TOO_MANY_OPEN_PORTS);
        }
        return new Object[] { openPorts.add(port) };
    }

    @Callback(doc = "function([port:number]):boolean -- Closes the specified port (default: all ports). Returns true if ports were closed.")
    public synchronized Object[] close(Context context, Arguments args) {
        if (args.count() == 0) {
            boolean closed = !openPorts.isEmpty();
            openPorts.clear();
            return new Object[] { closed };
        }
        return new Object[] { openPorts.remove(checkPort(args.checkInteger(0))) };
    }

    @Callback(direct = true, doc = "function(port:number):boolean -- Whether the specified port is open.")
    public synchronized Object[] isOpen(Context context, Arguments args) {
        return new Object[] { openPorts.contains(checkPort(args.checkInteger(0))) };
    }

    @Callback(direct = true, doc = "function():boolean -- Whether this card has wireless networking capability.")
    public Object[] isWireless(Context context, Arguments args) {
        return new Object[] { false };
    }

    @Callback(direct = true, doc = "function():boolean -- Whether this card has wired networking capability.")
    public Object[] isWired(Context context, Arguments args) {
        return new Object[] { true };
    }

    @Callback(doc = "function(address:string, port:number, data...) -- Sends the specified data to the specified target.")
    public Object[] send(Context context, Arguments args) {
        String address = args.checkString(0);
        int port = checkPort(args.checkInteger(1));
        doSend(NetworkAPIImpl.INSTANCE.newPacket(node().address(), address, port, rest(args, 2)));
        networkActivity();
        return new Object[] { true };
    }

    @Callback(doc = "function(port:number, data...) -- Broadcasts the specified data on the specified port.")
    public Object[] broadcast(Context context, Arguments args) {
        int port = checkPort(args.checkInteger(0));
        doBroadcast(NetworkAPIImpl.INSTANCE.newPacket(node().address(), null, port, rest(args, 1)));
        networkActivity();
        return new Object[] { true };
    }

    @Callback(direct = true, doc = "function():number -- Gets the maximum packet size (config setting).")
    public Object[] maxPacketSize(Context context, Arguments args) {
        return new Object[] { ConfigModules.get(NetworkConfig.class).maxNetworkPacketSize };
    }

    protected static int checkPort(int port) {
        if (port < 1 || port > 0xFFFF) {
            throw new IllegalArgumentException(ErrorMessage.INVALID_PORT);
        }
        return port;
    }

    // ----------------------------------------------------------------------- //
    // Sending and receiving

    protected void doSend(Packet packet) {
        sendToNetwork(packet);
    }

    protected void doBroadcast(Packet packet) {
        sendToNetwork(packet);
    }

    private void sendToNetwork(Packet packet) {
        Node node = node();
        if (node == null) {
            return;
        }
        if (visibility == Visibility.Neighbors) {
            node.sendToNeighbors("network.message", packet);
        } else if (visibility == Visibility.Network) {
            node.sendToReachable("network.message", packet);
        }
    }

    @Override
    public void onMessage(Message message) {
        super.onMessage(message);
        Node node = node();
        if (node == null) {
            return;
        }
        if ((message.name().equals("computer.stopped") || message.name().equals("computer.started")) &&
                node.isNeighborOf(message.source())) {
            synchronized (this) {
                openPorts.clear();
            }
        }
        if (message.name().equals("network.message") && message.data().length == 1 &&
                message.data()[0] instanceof Packet packet) {
            receivePacket(packet, 0);
        }
    }

    @Override
    public void receivePacket(Packet packet) {
        receivePacket(packet, 0);
    }

    @Override
    protected synchronized boolean isPacketAccepted(Packet packet, double distance) {
        if (openPorts.contains(packet.port())) {
            networkActivity();
            return true;
        }
        return false;
    }

    /** The minimum time between activity packets sent to clients, per card, in milliseconds. */
    private static final long CLIENT_ACTIVITY_INTERVAL = 100;

    private volatile long nextClientActivity;

    /**
     * Reports activity: posts a {@link NetworkActivityEvent.Server}, and tells nearby players, which post a
     * {@link NetworkActivityEvent.Client}. Those are throttled, since cards can be busy.
     */
    protected void networkActivity() {
        Node node = node();
        Level level = host.level();
        if (node == null || level == null) {
            return;
        }
        EnvironmentHost reporter = host instanceof io.pengudev.opencomputers.api.internal.Server server &&
                server.rack() instanceof BlockEntity ? server.rack() : host;
        NetworkActivityEvent.Server event = reporter instanceof BlockEntity blockEntity ?
                new NetworkActivityEvent.Server(blockEntity, node) :
                new NetworkActivityEvent.Server(level, host.xPosition(), host.yPosition(), host.zPosition(), node);
        MinecraftForge.EVENT_BUS.post(event);
        long now = System.currentTimeMillis();
        if (now < nextClientActivity) {
            return;
        }
        nextClientActivity = now + CLIENT_ACTIVITY_INTERVAL;
        ResourceKey<Level> dimension = level.dimension();
        BlockPos pos = event.getBlockEntity() == null ? null : event.getBlockEntity().getBlockPos();
        NetworkService.sendToPlayersNearPoint(
                new PacketDistributor.TargetPoint(event.getX(), event.getY(), event.getZ(),
                        ConfigModules.get(NetworkConfig.class).maxNetworkClientEffectPacketDistance, dimension),
                new NetworkActivityPacket(event.getData() == null ? new CompoundTag() : event.getData(),
                        dimension.location(), pos, event.getX(), event.getY(), event.getZ()));
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void onDisconnect(Node node) {
        super.onDisconnect(node);
        if (node == node()) {
            synchronized (this) {
                openPorts.clear();
            }
        }
    }

    @Override
    public synchronized void load(CompoundTag nbt) {
        super.load(nbt);
        openPorts.clear();
        for (int port : nbt.getIntArray(TAG_OPEN_PORTS)) {
            openPorts.add(port);
        }
    }

    @Override
    public synchronized void save(CompoundTag nbt) {
        super.save(nbt);
        nbt.putIntArray(TAG_OPEN_PORTS, openPorts.stream().mapToInt(Integer::intValue).toArray());
    }
}
