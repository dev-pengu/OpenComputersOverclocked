package io.pengudev.opencomputers.integration.computercraft;

import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Packet;
import io.pengudev.opencomputers.common.blockentity.RelayBlockEntity;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.NetworkConfig;
import io.pengudev.opencomputers.server.driver.DriverRegistry;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.Direction;

import dan200.computercraft.api.lua.IArguments;
import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.MethodResult;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IDynamicPeripheral;
import dan200.computercraft.api.peripheral.IPeripheral;
import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * A relay as a ComputerCraft modem: CC computers next to it send and receive OC network messages through it, and
 * can use the OC components on its network like a wired modem's remote peripherals ({@code callRemote} and co.).
 * <p>
 * Messages carry the reply channel as their first value, so CC computers can talk to each other through relays,
 * and OC programs can answer: OC sees {@code modem_message(..., port, distance, replyChannel, message)}, and a
 * message from OC whose first value is a number has it taken as the reply channel.
 */
final class RelayPeripheral implements IDynamicPeripheral {

    private static final int MAX_OPEN_CHANNELS = 128;

    private static final String[] METHODS = {
            "close", "closeAll", "callRemote", "getMethodsRemote", "getNameLocal", "getNamesRemote",
            "getTypeRemote", "hasTypeRemote", "isAccessPoint", "isOpen", "isPresentRemote", "isTunnel",
            "isWireless", "maxPacketSize", "open", "transmit",
    };

    private final RelayBlockEntity relay;
    private final Map<IComputerAccess, Set<Integer>> openChannels = new ConcurrentHashMap<>();
    private final Map<IComputerAccess, Consumer<Packet>> listeners = new ConcurrentHashMap<>();

    RelayPeripheral(RelayBlockEntity relay) {
        this.relay = relay;
    }

    @Override
    public String getType() {
        return "modem";
    }

    @Override
    public Object getTarget() {
        return relay;
    }

    @Override
    public boolean equals(@Nullable IPeripheral other) {
        return other instanceof RelayPeripheral peripheral && peripheral.relay == relay;
    }

    @Override
    public void attach(IComputerAccess computer) {
        openChannels.put(computer, ConcurrentHashMap.newKeySet());
        Consumer<Packet> listener = packet -> receive(computer, packet);
        listeners.put(computer, listener);
        relay.addPacketListener(listener);
    }

    @Override
    public void detach(IComputerAccess computer) {
        openChannels.remove(computer);
        Consumer<Packet> listener = listeners.remove(computer);
        if (listener != null) {
            relay.removePacketListener(listener);
        }
    }

    @Override
    public String[] getMethodNames() {
        return METHODS;
    }

    @Override
    public MethodResult callMethod(IComputerAccess computer, ILuaContext context, int method, IArguments args)
                                                                                                               throws LuaException {
        Set<Integer> channels = openChannels.computeIfAbsent(computer, c -> ConcurrentHashMap.newKeySet());
        return switch (METHODS[method]) {
            case "open" -> {
                int channel = channel(args, 0);
                if (!channels.contains(channel) && channels.size() >= MAX_OPEN_CHANNELS) {
                    throw new LuaException("Too many open channels");
                }
                channels.add(channel);
                yield MethodResult.of();
            }
            case "isOpen" -> MethodResult.of(channels.contains(channel(args, 0)));
            case "close" -> {
                channels.remove(channel(args, 0));
                yield MethodResult.of();
            }
            case "closeAll" -> {
                channels.clear();
                yield MethodResult.of();
            }
            case "transmit" -> {
                int channel = channel(args, 0);
                int reply = channel(args, 1);
                Object payload = toPacketValue(args.get(2));
                Packet packet;
                try {
                    packet = NetworkAPIImpl.INSTANCE.newPacket(address(computer), null, channel,
                            new Object[] { (double) reply, payload });
                } catch (IllegalArgumentException e) {
                    throw new LuaException(e.getMessage());
                }
                yield context.executeMainThreadTask(() -> {
                    relay.send(packet);
                    return null;
                });
            }
            case "isWireless" -> MethodResult.of(false);
            case "getNameLocal" -> MethodResult.of();
            case "getNamesRemote" -> context.executeMainThreadTask(() -> {
                Map<Double, String> names = new LinkedHashMap<>();
                for (Component component : visibleComponents().values()) {
                    names.put((double) names.size() + 1, component.address());
                }
                return new Object[] { names };
            });
            case "isPresentRemote" -> {
                String address = args.getString(0);
                yield context.executeMainThreadTask(() -> new Object[] {
                        visibleComponents().containsKey(address) });
            }
            case "getTypeRemote" -> {
                String address = args.getString(0);
                yield context.executeMainThreadTask(() -> {
                    Component component = visibleComponents().get(address);
                    return component == null ? null : new Object[] { component.name() };
                });
            }
            case "hasTypeRemote" -> {
                String address = args.getString(0);
                String type = args.getString(1);
                yield context.executeMainThreadTask(() -> {
                    Component component = visibleComponents().get(address);
                    return component == null ? null : new Object[] { component.name().equals(type) };
                });
            }
            case "getMethodsRemote" -> {
                String address = args.getString(0);
                yield context.executeMainThreadTask(() -> {
                    Component component = visibleComponents().get(address);
                    if (component == null) {
                        return null;
                    }
                    Map<Double, String> methods = new LinkedHashMap<>();
                    component.methods().stream().sorted()
                            .forEach(name -> methods.put((double) methods.size() + 1, name));
                    return new Object[] { methods };
                });
            }
            case "callRemote" -> {
                String address = args.getString(0);
                String name = args.getString(1);
                Object[] arguments = args.drop(2).getAll();
                yield context.executeMainThreadTask(() -> {
                    Component component = visibleComponents().get(address);
                    if (component == null) {
                        throw new LuaException("No peripheral attached");
                    }
                    try {
                        Object[] result = component.invoke(name, new RemoteContext(computer), toOC(arguments));
                        return (Object[]) toCC(DriverRegistry.INSTANCE.convert(result));
                    } catch (LuaException e) {
                        throw e;
                    } catch (Exception e) {
                        throw new LuaException(e.getMessage() == null ? e.toString() : e.getMessage());
                    }
                });
            }
            case "isAccessPoint" -> MethodResult.of(relay.isWirelessEnabled());
            case "isTunnel" -> MethodResult.of(relay.isLinkedEnabled());
            case "maxPacketSize" -> MethodResult.of(ConfigModules.get(NetworkConfig.class).maxNetworkPacketSize);
            default -> throw new LuaException("No such method " + METHODS[method]);
        };
    }

    // ----------------------------------------------------------------------- //

    private static String address(IComputerAccess computer) {
        return "cc" + computer.getID() + "_" + computer.getAttachmentName();
    }

    private void receive(IComputerAccess computer, Packet packet) {
        String address = address(computer);
        Set<Integer> channels = openChannels.get(computer);
        if (channels == null || address.equals(packet.source()) ||
                packet.destination() != null && !packet.destination().equals(address) ||
                !channels.contains(packet.port())) {
            return;
        }
        Object[] data = packet.data();
        int reply = -1;
        int start = 0;
        if (data.length > 0 && data[0] instanceof Number number) {
            reply = number.intValue();
            start = 1;
        }
        Object[] values = new Object[data.length - start];
        for (int i = 0; i < values.length; i++) {
            Object value = data[start + i];
            values[i] = value instanceof byte[] bytes ? new String(bytes, StandardCharsets.ISO_8859_1) : value;
        }
        Object message;
        if (values.length == 1) {
            message = values[0];
        } else {
            Map<Double, Object> table = new HashMap<>();
            for (int i = 0; i < values.length; i++) {
                if (values[i] != null) {
                    table.put((double) i + 1, values[i]);
                }
            }
            message = table;
        }
        computer.queueEvent("modem_message", computer.getAttachmentName(), packet.port(), reply, message, 0);
    }

    private static @Nullable Object toPacketValue(@Nullable Object value) throws LuaException {
        if (value == null || value instanceof Boolean || value instanceof Number) {
            return value;
        }
        if (value instanceof String string) {
            return string.getBytes(StandardCharsets.ISO_8859_1);
        }
        throw new LuaException("unsupported message type (OpenComputers networks only carry nil, booleans, " +
                "numbers and strings)");
    }

    private static int channel(IArguments args, int index) throws LuaException {
        double value = args.getDouble(index);
        if (value < 0 || value > 65535) {
            throw new LuaException("bad argument #" + (index + 1) + " (channel out of range)");
        }
        return (int) value;
    }

    private Map<String, Component> visibleComponents() {
        Map<String, Component> components = new LinkedHashMap<>();
        for (Direction side : Direction.values()) {
            Node node = relay.sidedNode(side);
            if (node == null) {
                continue;
            }
            for (Node reachable : node.reachableNodes()) {
                if (reachable instanceof Component component && component.canBeSeenFrom(node)) {
                    components.putIfAbsent(component.address(), component);
                }
            }
        }
        return components;
    }

    private static Object[] toOC(Object[] values) {
        Object[] converted = new Object[values.length];
        for (int i = 0; i < values.length; i++) {
            converted[i] = values[i] instanceof String string ? string.getBytes(StandardCharsets.ISO_8859_1) :
                    values[i] instanceof Map<?, ?> map ? toOCMap(map) : values[i];
        }
        return converted;
    }

    private static Map<Object, Object> toOCMap(Map<?, ?> map) {
        Map<Object, Object> converted = new HashMap<>();
        map.forEach((k, v) -> converted.put(k, v instanceof Map<?, ?> inner ? toOCMap(inner) : v));
        return converted;
    }

    private static @Nullable Object toCC(@Nullable Object value) {
        if (value instanceof byte[] bytes) {
            return new String(bytes, StandardCharsets.ISO_8859_1);
        }
        if (value instanceof Object[] array) {
            return Arrays.stream(array).map(RelayPeripheral::toCC).toArray();
        }
        if (value instanceof Map<?, ?> map) {
            Map<Object, Object> converted = new HashMap<>();
            map.forEach((k, v) -> {
                Object key = toCC(k);
                Object element = toCC(v);
                if (key != null && element != null) {
                    converted.put(key, element);
                }
            });
            return converted;
        }
        if (value instanceof List<?> list) {
            List<Object> converted = new ArrayList<>();
            list.forEach(element -> converted.add(toCC(element)));
            return converted;
        }
        if (value instanceof io.pengudev.opencomputers.api.machine.Value) {
            return null;
        }
        return value;
    }

    private final class RemoteContext implements Context {

        private final IComputerAccess computer;

        RemoteContext(IComputerAccess computer) {
            this.computer = computer;
        }

        @Override
        public Node node() {
            for (Direction side : Direction.values()) {
                Node node = relay.sidedNode(side);
                if (node != null) {
                    return node;
                }
            }
            throw new IllegalStateException("relay has no network");
        }

        @Override
        public boolean canInteract(String player) {
            return true;
        }

        @Override
        public boolean isRunning() {
            return true;
        }

        @Override
        public boolean isPaused() {
            return false;
        }

        @Override
        public boolean start() {
            return false;
        }

        @Override
        public boolean pause(double seconds) {
            return false;
        }

        @Override
        public boolean stop() {
            return false;
        }

        @Override
        public void consumeCallBudget(double callCost) {}

        @Override
        public boolean signal(String name, Object... args) {
            Object[] converted = Arrays.stream(args).map(RelayPeripheral::toCC).toArray();
            computer.queueEvent(name, converted);
            return true;
        }
    }
}
