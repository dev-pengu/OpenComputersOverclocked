package io.pengudev.opencomputers.server.network;

import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.network.Packet;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.NetworkConfig;

import net.minecraft.nbt.*;

import java.util.Arrays;

/**
 * A packet sent by network cards and relayed by switches and access points. Only simple values can be carried:
 * nil, booleans, numbers, strings and byte arrays.
 */
final class NetworkPacket implements Packet {

    static final int DEFAULT_TTL = 5;

    private final String source;
    private final String destination;
    private final int port;
    private final Object[] data;
    private final int ttl;
    private final int size;

    NetworkPacket(String source, String destination, int port, Object[] data, int ttl) {
        this.source = source;
        this.destination = destination;
        this.port = port;
        this.data = data == null ? new Object[0] : data;
        this.ttl = ttl;
        this.size = computeSize(this.data);
    }

    private static int computeSize(Object[] values) {
        if (values.length > ConfigModules.get(NetworkConfig.class).maxNetworkPacketParts) {
            throw new IllegalArgumentException("packet has too many parts");
        }
        int size = values.length * 2;
        for (Object value : values) {
            if (value == null || value instanceof Boolean) {
                size += 1;
            } else if (value instanceof Byte || value instanceof Short) {
                size += 2; // Bytes are sent as shorts.
            } else if (value instanceof Integer || value instanceof Float) {
                size += 4;
            } else if (value instanceof Long || value instanceof Double) {
                size += 8;
            } else if (value instanceof String s) {
                size += Math.max(s.length(), 1);
            } else if (value instanceof byte[] bytes) {
                size += Math.max(bytes.length, 1);
            } else {
                throw new IllegalArgumentException("unsupported data type");
            }
        }
        return size;
    }

    @Override
    public String source() {
        return source;
    }

    @Override
    public String destination() {
        return destination;
    }

    @Override
    public int port() {
        return port;
    }

    @Override
    public Object[] data() {
        return data;
    }

    @Override
    public int size() {
        return size;
    }

    @Override
    public int ttl() {
        return ttl;
    }

    @Override
    public Packet hop() {
        return new NetworkPacket(source, destination, port, data, ttl - 1);
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void save(CompoundTag nbt) {
        nbt.putString("source", source);
        if (destination != null && !destination.isEmpty()) {
            nbt.putString("dest", destination);
        }
        nbt.putInt("port", port);
        nbt.putInt("ttl", ttl);
        nbt.putInt("dataLength", data.length);
        for (int i = 0; i < data.length; i++) {
            String key = "data" + i;
            Object value = data[i];
            if (value == null) {
                continue;
            }
            if (value instanceof Boolean b) nbt.putBoolean(key, b);
            else if (value instanceof Byte b) nbt.putShort(key, b);
            else if (value instanceof Short s) nbt.putShort(key, s);
            else if (value instanceof Integer n) nbt.putInt(key, n);
            else if (value instanceof Long l) nbt.putLong(key, l);
            else if (value instanceof Float f) nbt.putFloat(key, f);
            else if (value instanceof Double d) nbt.putDouble(key, d);
            else if (value instanceof String s) nbt.putString(key, s);
            else if (value instanceof byte[] bytes) nbt.putByteArray(key, bytes);
            else OpenComputers.log().warn("Unexpected type while saving network packet: {}",
                    value.getClass().getName());
        }
    }

    static NetworkPacket load(CompoundTag nbt) {
        String source = nbt.getString("source");
        // A missing destination means the packet is a broadcast.
        String destination = nbt.contains("dest", Tag.TAG_STRING) ? nbt.getString("dest") : null;
        int port = nbt.getInt("port");
        int ttl = nbt.getInt("ttl");
        Object[] data = new Object[nbt.getInt("dataLength")];
        for (int i = 0; i < data.length; i++) {
            data[i] = fromTag(nbt.get("data" + i));
        }
        return new NetworkPacket(source, destination, port, data, ttl);
    }

    private static Object fromTag(Tag tag) {
        // Booleans are saved as bytes; bytes themselves are saved as shorts, so a byte tag is always a boolean.
        if (tag instanceof ByteTag b) return b.getAsByte() == 1;
        if (tag instanceof ShortTag s) return s.getAsShort();
        if (tag instanceof IntTag n) return n.getAsInt();
        if (tag instanceof LongTag l) return l.getAsLong();
        if (tag instanceof FloatTag f) return f.getAsFloat();
        if (tag instanceof DoubleTag d) return d.getAsDouble();
        if (tag instanceof StringTag s) return s.getAsString();
        if (tag instanceof ByteArrayTag bytes) return bytes.getAsByteArray();
        return null;
    }

    @Override
    public String toString() {
        return "{source = " + source + ", destination = " + destination + ", port = " + port + ", data = " +
                Arrays.deepToString(data) + "}";
    }
}
