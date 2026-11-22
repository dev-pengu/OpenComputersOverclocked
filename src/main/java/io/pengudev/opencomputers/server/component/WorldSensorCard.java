package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

/**
 * The {@code world_sensor} component: reports gravity, atmosphere and wind of the world it's in.
 * <p>
 * TODO Read these from a mod's dimensions (like Ad Astra), once there is one for this version.
 */
public class WorldSensorCard extends ManagedEnvironment {

    public WorldSensorCard() {
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Neighbors)
                .withComponent("world_sensor")
                .withConnector()
                .create());
    }

    @Callback(doc = "function():number -- Get the gravity of the world the device is currently in.")
    public Object[] getGravity(Context context, Arguments args) {
        return new Object[] { 1.0 };
    }

    @Callback(doc = "function():boolean -- Get whether the world the device is currently in has a breathable atmosphere.")
    public Object[] hasBreathableAtmosphere(Context context, Arguments args) {
        return new Object[] { true };
    }

    @Callback(doc = "function(gas:string):boolean -- Get whether the world the device is currently in has the specified gas (e.g. oxygen or nitrogen).")
    public Object[] isGasPresent(Context context, Arguments args) {
        return new Object[] { true };
    }

    @Callback(doc = "function():number -- Get the wind level in the world the device is currently in.")
    public Object[] getWindLevel(Context context, Arguments args) {
        return new Object[] { 1.0 };
    }
}
