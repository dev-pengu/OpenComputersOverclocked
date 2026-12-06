package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import java.util.Map;

/** A battery upgrade: an energy buffer for the device it's in. It has no callbacks. */
public class UpgradeBattery extends ManagedEnvironment implements DeviceInfo {

    private final int tier;

    public UpgradeBattery(int tier) {
        this.tier = tier;
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network)
                .withConnector(ConfigModules.get(PowerConfig.class).batteryUpgradeBuffer(tier))
                .create());
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return Map.of(
                DeviceAttribute.Class, DeviceClass.Power,
                DeviceAttribute.Description, "Battery",
                DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                DeviceAttribute.Product, "Unlimited Power (Almost Ed.)",
                DeviceAttribute.Capacity,
                String.valueOf((long) ConfigModules.get(PowerConfig.class).batteryUpgradeBuffer(tier)));
    }
}
