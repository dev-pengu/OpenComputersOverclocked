package io.pengudev.opencomputers.server.internet;

import com.google.common.net.InetAddresses;

import java.net.InetAddress;

/** A range of IP addresses in CIDR notation, like {@code 10.0.0.0/8}. Originally by SquidDev. */
public final class InetAddressRange {

    private final byte[] min;
    private final byte[] max;

    private InetAddressRange(byte[] min, byte[] max) {
        this.min = min;
        this.max = max;
    }

    public boolean matches(InetAddress address) {
        byte[] entry = address.getAddress();
        if (entry.length != min.length) {
            return false;
        }
        for (int i = 0; i < entry.length; i++) {
            int value = 0xFF & entry[i];
            if (value < (0xFF & min[i]) || value > (0xFF & max[i])) {
                return false;
            }
        }
        return true;
    }

    /** Parses the address and the size of the prefix, e.g. {@code 10.0.0.0} and {@code 8}. */
    public static InetAddressRange parse(String address, String prefixSize) {
        int size;
        try {
            size = Integer.parseInt(prefixSize);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Malformed address range '" + address + "/" + prefixSize +
                    "': cannot read the size of the CIDR mask.");
        }
        InetAddress parsed;
        try {
            parsed = InetAddresses.forString(address);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Malformed address range '" + address + "/" + prefixSize +
                    "': cannot read the IP address.");
        }
        byte[] min = parsed.getAddress();
        byte[] max = parsed.getAddress();
        for (int i = 0; i < min.length; i++, size -= 8) {
            if (size <= 0) {
                min[i] = 0;
                max[i] = (byte) 0xFF;
            } else if (size < 8) {
                min[i] = (byte) (min[i] & 0xFF << (8 - size));
                max[i] = (byte) (max[i] | ~(0xFF << (8 - size)));
            }
        }
        return new InetAddressRange(min, max);
    }
}
