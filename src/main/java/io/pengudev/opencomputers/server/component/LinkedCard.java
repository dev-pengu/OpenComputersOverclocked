package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Packet;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.NetworkConfig;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.server.network.QuantumNetwork;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

import java.util.Map;

/**
 * The {@code tunnel} component of a linked card: sends data to the other cards on its tunnel (normally its
 * partner, crafted with it), at any distance and across dimensions. Messages arrive as {@code modem_message}
 * signals, on port 0, with distance 0.
 */
public class LinkedCard extends WakeMessageAware implements QuantumNetwork.QuantumNode, DeviceInfo {

    public static final String DEFAULT_TUNNEL = "creative";
    public static final String TAG_TUNNEL = "oc:tunnel";

    private String tunnel = DEFAULT_TUNNEL;
    private boolean inNetwork;

    private Map<String, String> deviceInfo;

    public LinkedCard() {
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network)
                .withComponent("tunnel", Visibility.Neighbors)
                .withConnector()
                .create());
    }

    @Override
    public synchronized String tunnel() {
        return tunnel;
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        if (deviceInfo == null) {
            NetworkConfig config = ConfigModules.get(NetworkConfig.class);
            deviceInfo = Map.of(
                    DeviceAttribute.Class, DeviceClass.Network,
                    DeviceAttribute.Description, "Quantumnet controller",
                    DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                    DeviceAttribute.Product, "HyperLink IV: Ender Edition",
                    DeviceAttribute.Capacity, String.valueOf(config.maxNetworkPacketSize),
                    DeviceAttribute.Width, String.valueOf(config.maxNetworkPacketParts));
        }
        return deviceInfo;
    }

    // ----------------------------------------------------------------------- //

    @Callback(doc = "function(data...) -- Sends the specified data to the card this one is linked to.")
    public Object[] send(Context context, Arguments args) {
        Packet packet = NetworkAPIImpl.INSTANCE.newPacket(node().address(), null, 0, rest(args, 0));
        NetworkConfig network = ConfigModules.get(NetworkConfig.class);
        double cost = packet.size() / 32.0 +
                ConfigModules.get(PowerConfig.class).wirelessCostPerRange(1) * network.maxWirelessRange(1) * 5;
        if (node() instanceof Connector connector && !connector.tryChangeBuffer(-cost)) {
            return new Object[] { null, ErrorMessage.NOT_ENOUGH_ENERGY };
        }
        for (QuantumNetwork.QuantumNode endpoint : QuantumNetwork.endpoints(tunnel())) {
            if (endpoint != this) {
                endpoint.receivePacket(packet);
            }
        }
        return new Object[] { true };
    }

    @Callback(direct = true, doc = "function():number -- Gets the maximum packet size (config setting).")
    public Object[] maxPacketSize(Context context, Arguments args) {
        return new Object[] { ConfigModules.get(NetworkConfig.class).maxNetworkPacketSize };
    }

    @Callback(direct = true, doc = "function():string -- Gets this link card's shared channel address")
    public Object[] getChannel(Context context, Arguments args) {
        return new Object[] { tunnel() };
    }

    @Override
    public void receivePacket(Packet packet) {
        receivePacket(packet, 0);
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void onConnect(Node node) {
        super.onConnect(node);
        if (node == node()) {
            synchronized (this) {
                inNetwork = true;
                QuantumNetwork.add(this);
            }
        }
    }

    @Override
    public void onDisconnect(Node node) {
        super.onDisconnect(node);
        if (node == node()) {
            synchronized (this) {
                inNetwork = false;
                QuantumNetwork.remove(this);
            }
        }
    }

    @Override
    public synchronized void load(CompoundTag nbt) {
        super.load(nbt);
        if (nbt.contains(TAG_TUNNEL, Tag.TAG_STRING)) {
            if (inNetwork) {
                QuantumNetwork.remove(this);
            }
            tunnel = nbt.getString(TAG_TUNNEL);
            if (inNetwork) {
                QuantumNetwork.add(this);
            }
        }
    }

    @Override
    public synchronized void save(CompoundTag nbt) {
        super.save(nbt);
        nbt.putString(TAG_TUNNEL, tunnel);
    }
}
