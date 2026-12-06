package io.pengudev.opencomputers.integration.computercraft;

import io.pengudev.opencomputers.api.driver.NamedBlock;
import io.pengudev.opencomputers.api.fs.FileSystem;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.api.network.ManagedPeripheral;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.server.fs.FileSystemAPIImpl;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import dan200.computercraft.api.filesystem.Mount;
import dan200.computercraft.api.filesystem.WritableMount;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.peripheral.WorkMonitor;
import dan200.computercraft.core.methods.PeripheralMethod;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * A ComputerCraft peripheral as a component, for adapters: its methods as the component's, named after its type.
 * Each OC computer on the network is attached to it like a CC computer would be, so it can send it events and mount
 * file systems on it.
 */
final class PeripheralEnvironment extends io.pengudev.opencomputers.api.prefab.ManagedEnvironment
                                  implements ManagedPeripheral, NamedBlock {

    private final IPeripheral peripheral;
    private final Map<String, PeripheralMethod> methods;
    private final EnvironmentHost host;
    private final Map<String, Access> accesses = new ConcurrentHashMap<>();

    PeripheralEnvironment(IPeripheral peripheral, ServerLevel level, BlockPos pos) {
        this.peripheral = peripheral;
        this.methods = new TreeMap<>(CCInternals.peripheralMethods(level.getServer(), peripheral));
        this.host = new Host(level, pos);
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network).create());
    }

    @Override
    public String preferredName() {
        return peripheral.getType();
    }

    @Override
    public String[] methods() {
        return methods.keySet().toArray(String[]::new);
    }

    @Override
    public Object[] invoke(String method, Context context, Arguments args) throws Exception {
        PeripheralMethod peripheralMethod = methods.get(method);
        if (peripheralMethod == null) {
            throw new NoSuchMethodException(method);
        }
        String address = context.node() == null ? null : context.node().address();
        Access access = address == null ? null : accesses.get(address);
        Access computer = access != null ? access : new Access(context);
        return LuaCalls.call(lua -> peripheralMethod.apply(peripheral, lua, computer, LuaCalls.arguments(args)));
    }

    @Override
    public void onConnect(Node node) {
        super.onConnect(node);
        if (node.host() instanceof Context context && !accesses.containsKey(node.address())) {
            Access access = new Access(context);
            accesses.put(node.address(), access);
            peripheral.attach(access);
        }
    }

    @Override
    public void onDisconnect(Node node) {
        super.onDisconnect(node);
        if (node.host() instanceof Context) {
            Access access = accesses.remove(node.address());
            if (access != null) {
                peripheral.detach(access);
                access.close();
            }
        } else if (node == node()) {
            for (Access access : accesses.values()) {
                peripheral.detach(access);
                access.close();
            }
            accesses.clear();
        }
    }

    private final class Access implements IComputerAccess {

        private final Context context;
        private final Map<String, ManagedEnvironment> fileSystems = new HashMap<>();

        Access(Context context) {
            this.context = context;
        }

        synchronized void close() {
            fileSystems.values().forEach(fileSystem -> fileSystem.node().remove());
            fileSystems.clear();
        }

        @Override
        public @Nullable String mount(String desiredLocation, Mount mount, String driveName) {
            return mount(desiredLocation, FileSystemAPIImpl.INSTANCE.fromComputerCraft(mount), driveName);
        }

        @Override
        public @Nullable String mountWritable(String desiredLocation, WritableMount mount, String driveName) {
            return mount(desiredLocation, FileSystemAPIImpl.INSTANCE.fromComputerCraft(mount), driveName);
        }

        private synchronized @Nullable String mount(String location, @Nullable FileSystem fileSystem, String label) {
            if (fileSystem == null || fileSystems.containsKey(location)) {
                return null;
            }
            ManagedEnvironment environment = FileSystemAPIImpl.INSTANCE.asManagedEnvironment(fileSystem, label,
                    host, null, 1);
            if (environment == null) {
                return null;
            }
            fileSystems.put(location, environment);
            context.node().connect(environment.node());
            return location;
        }

        @Override
        public synchronized void unmount(@Nullable String location) {
            ManagedEnvironment fileSystem = location == null ? null : fileSystems.remove(location);
            if (fileSystem != null) {
                fileSystem.node().remove();
            }
        }

        @Override
        public int getID() {
            return context.node().address().hashCode();
        }

        @Override
        public void queueEvent(String event, @Nullable Object... arguments) {
            Object[] converted = arguments == null ? new Object[0] : arguments;
            for (int i = 0; i < converted.length; i++) {
                if (converted[i] != null) {
                    converted[i] = LuaCalls.toOC(converted[i], new java.util.IdentityHashMap<>());
                }
            }
            context.signal(event, converted);
        }

        @Override
        public String getAttachmentName() {
            return node().address();
        }

        @Override
        public Map<String, IPeripheral> getAvailablePeripherals() {
            return Map.of();
        }

        @Override
        public @Nullable IPeripheral getAvailablePeripheral(String name) {
            return null;
        }

        @Override
        public WorkMonitor getMainThreadMonitor() {
            return UnlimitedWork.INSTANCE;
        }
    }

    private enum UnlimitedWork implements WorkMonitor {

        INSTANCE;

        @Override
        public boolean canWork() {
            return true;
        }

        @Override
        public boolean shouldWork() {
            return true;
        }

        @Override
        public void trackWork(long time, TimeUnit unit) {}
    }

    private record Host(ServerLevel level, BlockPos pos) implements EnvironmentHost {

        @Override
        public double xPosition() {
            return pos.getX() + 0.5;
        }

        @Override
        public double yPosition() {
            return pos.getY() + 0.5;
        }

        @Override
        public double zPosition() {
            return pos.getZ() + 0.5;
        }

        @Override
        public void markDirty() {}
    }
}
