package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import java.util.Locale;

/** The {@code world_sensor} component: reports gravity, atmosphere and wind where its device is. */
public class WorldSensorCard extends ManagedEnvironment {

    private static volatile WorldConditions conditions = WorldConditions.ORDINARY;

    private final EnvironmentHost host;

    public WorldSensorCard(EnvironmentHost host) {
        this.host = host;
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Neighbors)
                .withComponent("world_sensor")
                .withConnector()
                .create());
    }

    /** Sets where the cards read the worlds' conditions from, i.e. a space mod. */
    public static void setConditions(WorldConditions conditions) {
        WorldSensorCard.conditions = conditions;
    }

    private interface Reader<T> {

        T read(WorldConditions conditions, Level level, BlockPos pos);
    }

    private <T> T read(Reader<T> reader) {
        BlockPos pos = BlockPos.containing(host.xPosition(), host.yPosition(), host.zPosition());
        Level level = host.level();
        return reader.read(level == null ? WorldConditions.ORDINARY : conditions, level, pos);
    }

    @Callback(doc = "function():number -- Get the gravity of the world the device is currently in.")
    public Object[] getGravity(Context context, Arguments args) {
        return new Object[] { read(WorldConditions::gravity) };
    }

    @Callback(doc = "function():boolean -- Get whether the world the device is currently in has a breathable atmosphere.")
    public Object[] hasBreathableAtmosphere(Context context, Arguments args) {
        return new Object[] { read(WorldConditions::hasBreathableAtmosphere) };
    }

    @Callback(doc = "function(gas:string):boolean -- Get whether the world the device is currently in has the specified gas (e.g. oxygen or nitrogen).")
    public Object[] isGasPresent(Context context, Arguments args) {
        String gas = args.checkString(0).toLowerCase(Locale.ROOT);
        return new Object[] { read((conditions, level, pos) -> conditions.isGasPresent(level, pos, gas)) };
    }

    @Callback(doc = "function():number -- Get the wind level in the world the device is currently in.")
    public Object[] getWindLevel(Context context, Arguments args) {
        return new Object[] { read(WorldConditions::windLevel) };
    }
}
