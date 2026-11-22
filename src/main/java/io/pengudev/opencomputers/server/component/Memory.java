package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import java.util.Map;

/**
 * A memory module in a machine. Like the {@link CPU} it has no callbacks: architectures compute the available
 * memory from the items through their driver.
 */
public class Memory extends ManagedEnvironment implements DeviceInfo {

    private final int tier;
    private Map<String, String> deviceInfo;

    /**
     * @param tier the item tier, in [0, 2]; not the memory level
     */
    public Memory(int tier) {
        this.tier = tier;
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Neighbors).create());
    }

    public int tier() {
        return tier;
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        if (deviceInfo == null) {
            deviceInfo = Map.of(
                    DeviceAttribute.Class, DeviceClass.Memory,
                    DeviceAttribute.Description, "Memory bank",
                    DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                    DeviceAttribute.Product, "Multipurpose RAM Type",
                    DeviceAttribute.Clock, CPU.clock(tier));
        }
        return deviceInfo;
    }
}
