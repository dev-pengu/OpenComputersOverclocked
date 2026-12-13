package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Packet;
import io.pengudev.opencomputers.api.network.WirelessEndpoint;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.NetworkConfig;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.Level;

import java.util.Map;

/**
 * The {@code modem} component of a wireless network card: sends packets to the wireless cards in range, with a
 * signal strength (range) that costs energy. Tier 1 cards are wireless only; tier 2 cards also send and receive
 * over cables, like wired cards.
 */
public abstract class WirelessNetworkCard extends NetworkCard implements WirelessEndpoint {

    private static final String TAG_STRENGTH = "strength";

    protected final int tier;
    protected double strength;
    private int ticksUntilUpdate;

    /**
     * @param tier the tier, 0 or 1
     */
    protected WirelessNetworkCard(EnvironmentHost host, int tier) {
        super(host, true);
        this.tier = tier;
        this.strength = maxWirelessRange();
    }

    protected double maxWirelessRange() {
        return ConfigModules.get(NetworkConfig.class).maxWirelessRange(tier);
    }

    protected double wirelessCostPerRange() {
        return ConfigModules.get(PowerConfig.class).wirelessCostPerRange(tier);
    }

    /** Whether the card also sends and receives over cables. */
    protected abstract boolean shouldSendWiredTraffic();

    @Override
    protected int maxOpenPorts() {
        return ConfigModules.get(NetworkConfig.class).maxOpenPorts(tier + 1);
    }

    // ----------------------------------------------------------------------- //
    // WirelessEndpoint

    private BlockPos position() {
        return BlockPos.containing(host.xPosition(), host.yPosition(), host.zPosition());
    }

    @Override
    public int x() {
        return position().getX();
    }

    @Override
    public int y() {
        return position().getY();
    }

    @Override
    public int z() {
        return position().getZ();
    }

    @Override
    public Level level() {
        return host.level();
    }

    @Override
    public void receivePacket(Packet packet, WirelessEndpoint sender) {
        double dx = sender.x() + 0.5 - host.xPosition();
        double dy = sender.y() + 0.5 - host.yPosition();
        double dz = sender.z() + 0.5 - host.zPosition();
        receivePacket(packet, Math.sqrt(dx * dx + dy * dy + dz * dz));
    }

    // ----------------------------------------------------------------------- //

    @Callback(direct = true, doc = "function():number -- Get the signal strength (range) used when sending messages.")
    public synchronized Object[] getStrength(Context context, Arguments args) {
        return new Object[] { strength };
    }

    @Callback(doc = "function(strength:number):number -- Set the signal strength (range) used when sending messages.")
    public synchronized Object[] setStrength(Context context, Arguments args) {
        strength = Math.max(0, Math.min(args.checkDouble(0), maxWirelessRange()));
        return new Object[] { strength };
    }

    @Override
    public Object[] isWireless(Context context, Arguments args) {
        return new Object[] { true };
    }

    @Override
    public Object[] isWired(Context context, Arguments args) {
        return new Object[] { shouldSendWiredTraffic() };
    }

    @Override
    protected void doSend(Packet packet) {
        sendWireless(packet);
        if (shouldSendWiredTraffic()) {
            super.doSend(packet);
        }
    }

    @Override
    protected void doBroadcast(Packet packet) {
        sendWireless(packet);
        if (shouldSendWiredTraffic()) {
            super.doBroadcast(packet);
        }
    }

    private void sendWireless(Packet packet) {
        double strength;
        synchronized (this) {
            strength = this.strength;
        }
        if (strength <= 0) {
            return;
        }
        double cost = wirelessCostPerRange() * strength;
        if (cost > 0 && node() instanceof Connector connector && !connector.tryChangeBuffer(-cost)) {
            throw new IllegalStateException(ErrorMessage.NOT_ENOUGH_ENERGY);
        }
        if (level() != null) {
            NetworkAPIImpl.INSTANCE.sendWirelessPacket(this, strength, packet);
        }
    }

    @Override
    protected synchronized boolean isPacketAccepted(Packet packet, double distance) {
        return distance <= maxWirelessRange() && (distance > 0 || shouldSendWiredTraffic()) &&
                super.isPacketAccepted(packet, distance);
    }

    // ----------------------------------------------------------------------- //

    @Override
    public boolean canUpdate() {
        return true;
    }

    @Override
    public void update() {
        super.update();
        if (--ticksUntilUpdate <= 0 && level() != null) {
            ticksUntilUpdate = 20;
            NetworkAPIImpl.INSTANCE.updateWirelessNetwork(this);
        }
    }

    @Override
    public void onConnect(Node node) {
        super.onConnect(node);
        if (node == node() && level() != null) {
            NetworkAPIImpl.INSTANCE.joinWirelessNetwork(this);
        }
    }

    @Override
    public void onDisconnect(Node node) {
        super.onDisconnect(node);
        if (node == node()) {
            NetworkAPIImpl.INSTANCE.leaveWirelessNetwork(this);
        }
    }

    @Override
    public synchronized void load(CompoundTag nbt) {
        super.load(nbt);
        if (nbt.contains(TAG_STRENGTH, Tag.TAG_DOUBLE)) {
            strength = Math.max(0, Math.min(maxWirelessRange(), nbt.getDouble(TAG_STRENGTH)));
        }
    }

    @Override
    public synchronized void save(CompoundTag nbt) {
        super.save(nbt);
        nbt.putDouble(TAG_STRENGTH, strength);
    }

    // ----------------------------------------------------------------------- //

    private static Map<String, String> deviceInfo(String product, String version, int ports, double range) {
        NetworkConfig config = ConfigModules.get(NetworkConfig.class);
        return Map.of(
                DeviceAttribute.Class, DeviceClass.Network,
                DeviceAttribute.Description, "Wireless ethernet controller",
                DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                DeviceAttribute.Product, product,
                DeviceAttribute.Version, version,
                DeviceAttribute.Capacity, String.valueOf(config.maxNetworkPacketSize),
                DeviceAttribute.Size, String.valueOf(ports),
                DeviceAttribute.Width, String.valueOf(range));
    }

    public static class Tier1 extends WirelessNetworkCard {

        public Tier1(EnvironmentHost host) {
            super(host, 0);
        }

        protected Tier1(EnvironmentHost host, int tier) {
            super(host, tier);
        }

        @Override
        protected boolean shouldSendWiredTraffic() {
            return false;
        }

        @Override
        public Map<String, String> getDeviceInfo() {
            return deviceInfo("39i110 (LPPW-01)", "1.0", maxOpenPorts(), maxWirelessRange());
        }
    }

    public static class Tier2 extends Tier1 {

        public Tier2(EnvironmentHost host) {
            super(host, 1);
        }

        @Override
        protected boolean shouldSendWiredTraffic() {
            return true;
        }

        @Override
        public Map<String, String> getDeviceInfo() {
            return deviceInfo("62i230 (MPW-01)", "2.0", maxOpenPorts(), maxWirelessRange());
        }
    }
}
