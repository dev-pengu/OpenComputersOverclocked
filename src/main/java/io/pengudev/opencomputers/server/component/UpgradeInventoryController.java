package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import java.util.Map;

/**
 * The {@code inventory_controller} component of inventory controller upgrades in adapters: inspects the inventories
 * on the adapter's sides, like the transposer, without moving anything. Robots and drones get its inventory
 * controlling callbacks when they're ported.
 */
public class UpgradeInventoryController extends WorldInventoryAnalytics implements DeviceInfo {

    public UpgradeInventoryController(EnvironmentHost host) {
        this(host, Visibility.Network);
    }

    protected UpgradeInventoryController(EnvironmentHost host, Visibility visibility) {
        super(host);
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network)
                .withComponent("inventory_controller", visibility)
                .create());
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return Map.of(
                DeviceAttribute.Class, DeviceClass.Generic,
                DeviceAttribute.Description, "Inventory controller",
                DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                DeviceAttribute.Product, "Item Cataloguer R1");
    }
}
