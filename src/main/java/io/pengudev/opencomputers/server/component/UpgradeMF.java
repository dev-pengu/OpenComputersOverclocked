package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.driver.SidedBlock;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.Environment;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.SidedEnvironment;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.common.item.MfuItem;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.NetworkConfig;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.driver.DriverRegistry;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * An MFU in an adapter: the adapter's view of the side of a block it's bound to, while that's in range. Like an
 * adapter's side: a component block's node is connected directly, other blocks get the environment of their driver,
 * whose state is kept. Costs energy by the distance while connected. Checked for changes every second.
 */
public class UpgradeMF extends ManagedEnvironment implements DeviceInfo {

    private static final String TAG_BLOCK = "oc:adapter.block";
    private static final int CHECK_INTERVAL = 20;

    private record BlockData(String name, CompoundTag data) {}

    private final EnvironmentHost host;
    private final MfuItem.Binding binding;

    private @Nullable Node otherNode;
    private @Nullable io.pengudev.opencomputers.api.network.ManagedEnvironment otherEnvironment;
    private @Nullable SidedBlock otherDriver;
    private @Nullable BlockData blockData;
    private int ticksUntilCheck;

    public UpgradeMF(EnvironmentHost host, MfuItem.Binding binding) {
        this.host = host;
        this.binding = binding;
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.None).withConnector().create());
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return Map.of(
                DeviceAttribute.Class, DeviceClass.Bus,
                DeviceAttribute.Description, "Remote Adapter",
                DeviceAttribute.Vendor, Constants.DeviceInfo.SCUMMTECH,
                DeviceAttribute.Product, "ERR NAME NOT FOUND");
    }

    private double distance() {
        return Vec3.atCenterOf(binding.pos()).distanceTo(new Vec3(host.xPosition(), host.yPosition(),
                host.zPosition()));
    }

    private boolean isInRange(Level level) {
        return level.dimension() == binding.dimension() &&
                distance() <= ConfigModules.get(NetworkConfig.class).mfuRange;
    }

    // ----------------------------------------------------------------------- //

    @Override
    public boolean canUpdate() {
        return true;
    }

    @Override
    public void update() {
        super.update();
        if (otherEnvironment != null && otherEnvironment.canUpdate()) {
            try {
                otherEnvironment.update();
            } catch (RuntimeException e) {
                OpenComputers.log().warn("Error updating the environment of a block bound to an MFU.", e);
            }
        }
        Level level = host.level();
        if (level == null) {
            return;
        }
        PowerConfig power = ConfigModules.get(PowerConfig.class);
        if (isConnected() && level.getGameTime() % (long) power.tickFrequency == 0 &&
                (!(node() instanceof Connector connector) ||
                        !connector.tryChangeBuffer(-power.mfuCost * power.tickFrequency * distance()))) {
            disconnect();
        }
        if (--ticksUntilCheck <= 0) {
            ticksUntilCheck = CHECK_INTERVAL;
            updateBoundState();
        }
    }

    private boolean isConnected() {
        return otherNode != null || otherEnvironment != null;
    }

    private void updateBoundState() {
        Node node = node();
        Level level = host.level();
        if (node == null || node.network() == null || level == null || !isInRange(level) ||
                !level.isLoaded(binding.pos())) {
            disconnect();
            return;
        }
        BlockEntity blockEntity = level.getBlockEntity(binding.pos());
        if (blockEntity instanceof Environment || blockEntity instanceof SidedEnvironment) {
            Node found = NetworkAPIImpl.getNetworkNode(blockEntity, binding.side());
            if (found == otherNode && otherEnvironment == null) {
                return;
            }
            disconnect();
            if (found != null) {
                otherNode = found;
                node.connect(found);
            }
            return;
        }
        if (otherNode != null) {
            node.disconnect(otherNode);
            otherNode = null;
        }
        SidedBlock driver = DriverRegistry.INSTANCE.driverFor(level, binding.pos(), binding.side());
        if (driver != null && driver.equals(otherDriver) && otherEnvironment != null) {
            return;
        }
        if (otherEnvironment != null) {
            removeEnvironment(driver == null);
            if (driver != null) {
                blockData = null;
            }
        }
        if (driver == null) {
            return;
        }
        io.pengudev.opencomputers.api.network.ManagedEnvironment environment = driver.createEnvironment(level,
                binding.pos(), binding.side());
        if (environment == null) {
            return;
        }
        String name = environment.getClass().getName();
        if (blockData != null && blockData.name().equals(name)) {
            environment.load(blockData.data());
        }
        otherEnvironment = environment;
        otherDriver = driver;
        blockData = new BlockData(name, new CompoundTag());
        node.connect(environment.node());
    }

    private void removeEnvironment(boolean keepState) {
        io.pengudev.opencomputers.api.network.ManagedEnvironment environment = otherEnvironment;
        otherEnvironment = null;
        otherDriver = null;
        if (environment != null && environment.node() != null) {
            if (node() != null) {
                node().disconnect(environment.node());
            }
            if (keepState && blockData != null) {
                environment.save(blockData.data());
            }
            environment.node().remove();
        }
    }

    private void disconnect() {
        if (otherNode != null && node() != null) {
            node().disconnect(otherNode);
        }
        otherNode = null;
        if (otherEnvironment != null) {
            removeEnvironment(true);
        }
    }

    @Override
    public void onConnect(Node node) {
        super.onConnect(node);
        if (node == node()) {
            ticksUntilCheck = 0;
        }
    }

    @Override
    public void onDisconnect(Node node) {
        super.onDisconnect(node);
        if (node == node()) {
            disconnect();
        } else if (node == otherNode) {
            otherNode = null;
        }
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void load(CompoundTag nbt) {
        super.load(nbt);
        CompoundTag block = nbt.getCompound(TAG_BLOCK);
        blockData = block.contains("name") && block.contains("data") ?
                new BlockData(block.getString("name"), block.getCompound("data")) : null;
    }

    @Override
    public void save(CompoundTag nbt) {
        super.save(nbt);
        CompoundTag block = new CompoundTag();
        if (blockData != null) {
            if (otherEnvironment != null) {
                otherEnvironment.save(blockData.data());
            }
            block.putString("name", blockData.name());
            block.put("data", blockData.data());
        }
        nbt.put(TAG_BLOCK, block);
    }
}
