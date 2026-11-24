package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import java.util.Map;

/**
 * The {@code tank_controller} component of tank controller upgrades in adapters: inspects the tanks on the adapter's
 * sides, like the transposer, without moving anything. Robots and drones get its fluid controlling callbacks when
 * they're ported.
 */
public class UpgradeTankController extends WorldAware implements WorldTankAnalytics, DeviceInfo {

    public UpgradeTankController(EnvironmentHost host) {
        super(host);
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network)
                .withComponent("tank_controller", Visibility.Network)
                .create());
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return Map.of(
                DeviceAttribute.Class, DeviceClass.Generic,
                DeviceAttribute.Description, "Tank controller",
                DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                DeviceAttribute.Product, "FlowCheckDX");
    }
}
