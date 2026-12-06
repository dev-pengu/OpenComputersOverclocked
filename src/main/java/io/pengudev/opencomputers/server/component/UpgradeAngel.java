package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import java.util.Map;

/** An angel upgrade: lets robots place blocks in thin air, see {@link RobotUpgradeHandlers}. No callbacks. */
public class UpgradeAngel extends ManagedEnvironment implements DeviceInfo {

    public UpgradeAngel() {
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network).withComponent("angel").create());
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return Map.of(
                DeviceAttribute.Class, DeviceClass.Generic,
                DeviceAttribute.Description, "Gravity ignorer",
                DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                DeviceAttribute.Product, "FreePlacer (TM)");
    }
}
