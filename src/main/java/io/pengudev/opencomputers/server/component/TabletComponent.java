package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.internal.Tablet;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import java.util.Map;

/** The {@code tablet} component: the tablet's battery, and where its holder is looking. */
public class TabletComponent extends ManagedEnvironment implements DeviceInfo {

    private final Tablet tablet;

    public TabletComponent(Tablet tablet) {
        this.tablet = tablet;
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network)
                .withComponent("tablet")
                .withConnector(ConfigModules.get(PowerConfig.class).tabletBuffer)
                .create());
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return Map.of(
                DeviceAttribute.Class, DeviceClass.System,
                DeviceAttribute.Description, "Tablet",
                DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                DeviceAttribute.Product, "Jogger");
    }

    @Callback(doc = "function():number -- Gets the pitch of the player holding the tablet.")
    public Object[] getPitch(Context context, Arguments args) {
        return new Object[] { tablet.player().getXRot() };
    }

    @Callback(doc = "function():number -- Gets the yaw of the player holding the tablet.")
    public Object[] getYaw(Context context, Arguments args) {
        return new Object[] { tablet.player().getYRot() };
    }
}
