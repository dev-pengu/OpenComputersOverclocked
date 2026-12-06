package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ComputerConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import java.util.Map;

/**
 * A CPU in a machine. It has no callbacks: the machine reads its architecture and component count from the item
 * through its driver. The node only exists for the device info.
 */
public class CPU extends ManagedEnvironment implements DeviceInfo {

    private final int tier;
    private Map<String, String> deviceInfo;

    public CPU(int tier) {
        this.tier = tier;
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Neighbors).create());
    }

    public int tier() {
        return tier;
    }

    /** The clock reported in device info: the call budget per tick, times 1000. */
    static String clock(int tier) {
        return String.valueOf((int) (ConfigModules.get(ComputerConfig.class).callBudget(tier) * 1000));
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        if (deviceInfo == null) {
            deviceInfo = Map.of(
                    DeviceAttribute.Class, DeviceClass.Processor,
                    DeviceAttribute.Description, "CPU",
                    DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                    DeviceAttribute.Product, "FlexiArch " + (tier + 1) + " Processor",
                    DeviceAttribute.Clock, clock(tier));
        }
        return deviceInfo;
    }
}
