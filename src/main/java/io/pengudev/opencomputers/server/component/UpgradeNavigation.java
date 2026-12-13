package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.internal.Rotatable;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.common.item.data.NavigationUpgradeData;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.NetworkConfig;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.navigation.Waypoints;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.server.tablet.TabletUse;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The {@code navigation} component of a navigation upgrade: the device's position relative to the center of the
 * map the upgrade was crafted with, while it's within the map's area, which way it faces, and waypoints nearby.
 */
public class UpgradeNavigation extends ManagedEnvironment implements DeviceInfo {

    private final EnvironmentHost host;
    private final Rotatable rotatable;
    private ItemStack map = ItemStack.EMPTY;

    public <T extends EnvironmentHost & Rotatable> UpgradeNavigation(T host) {
        this.host = host;
        this.rotatable = host;
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network)
                .withComponent("navigation", Visibility.Neighbors)
                .withConnector()
                .create());
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        MapItemSavedData data = mapData();
        return Map.of(
                DeviceAttribute.Class, DeviceClass.Generic,
                DeviceAttribute.Description, "Navigation upgrade",
                DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                DeviceAttribute.Product, "PathFinder v3",
                DeviceAttribute.Capacity, String.valueOf(data == null ? 0 : size(data)));
    }

    private @Nullable MapItemSavedData mapData() {
        Level level = host.level();
        return level == null || map.isEmpty() ? null : MapItem.getSavedData(map, level);
    }

    private MapItemSavedData checkMap() {
        MapItemSavedData data = mapData();
        if (data == null) {
            throw new IllegalArgumentException(ErrorMessage.INVALID_MAP);
        }
        return data;
    }

    private static int size(MapItemSavedData data) {
        return 128 * (1 << data.scale);
    }

    // ----------------------------------------------------------------------- //

    @Callback(doc = "function():number, number, number -- Get the current relative position of the robot.")
    public Object[] getPosition(Context context, Arguments args) {
        MapItemSavedData data = checkMap();
        int size = size(data);
        double relativeX = host.xPosition() - data.centerX;
        double relativeZ = host.zPosition() - data.centerZ;
        if (Math.abs(relativeX) <= size / 2.0 && Math.abs(relativeZ) <= size / 2.0) {
            return new Object[] { relativeX, host.yPosition(), relativeZ };
        }
        return new Object[] { null, ErrorMessage.OUT_OF_RANGE };
    }

    @Callback(doc = "function():number -- Get the current orientation of the robot.")
    public Object[] getFacing(Context context, Arguments args) {
        return new Object[] { rotatable.facing().get3DDataValue() };
    }

    @Callback(doc = "function():number -- Get the operational range of the navigation upgrade.")
    public Object[] getRange(Context context, Arguments args) {
        return new Object[] { size(checkMap()) / 2 };
    }

    @Callback(doc = "function(range:number):table -- Find waypoints in the specified range.")
    public Object[] findWaypoints(Context context, Arguments args) {
        double range = Math.max(0, Math.min(args.checkDouble(0),
                ConfigModules.get(NetworkConfig.class).maxWirelessRange(1)));
        if (range <= 0) {
            return new Object[] { new Object[0] };
        }
        double cost = range * ConfigModules.get(PowerConfig.class).wirelessCostPerRange(1) * 0.25;
        if (!(node() instanceof Connector connector) || !connector.tryChangeBuffer(-cost)) {
            return new Object[] { null, ErrorMessage.NOT_ENOUGH_ENERGY };
        }
        context.pause(0.5);
        Level level = host.level();
        Vec3 position = new Vec3(host.xPosition(), host.yPosition(), host.zPosition());
        List<Waypoints.Waypoint> waypoints = level == null ? List.of() : Waypoints.find(level, position, range);
        Object[] result = new Object[waypoints.size()];
        for (int i = 0; i < waypoints.size(); i++) {
            Waypoints.Waypoint waypoint = waypoints.get(i);
            Vec3 delta = position.subtract(Vec3.atLowerCornerOf(waypoint.position().relative(waypoint.facing())));
            Map<String, Object> entry = new HashMap<>();
            entry.put("position", new double[] { delta.x, delta.y, delta.z });
            entry.put("redstone", waypoint.maxInput());
            entry.put("label", waypoint.label());
            entry.put("address", waypoint.address());
            result[i] = entry;
        }
        return new Object[] { result };
    }

    /** A tablet held on a block: the block's position relative to the map's center, as {@code pos}. */
    @Override
    public void onMessage(io.pengudev.opencomputers.api.network.Message message) {
        super.onMessage(message);
        TabletUse use = TabletUse.of(message);
        MapItemSavedData data = use == null ? null : mapData();
        if (data != null) {
            BlockPos relative = use.pos().offset(-data.centerX, 0, -data.centerZ);
            use.data().put("pos", NbtUtils.writeBlockPos(relative));
        }
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void load(CompoundTag nbt) {
        super.load(nbt);
        map = nbt.contains(NavigationUpgradeData.TAG_MAP) ?
                ItemStack.of(nbt.getCompound(NavigationUpgradeData.TAG_MAP)) :
                ItemStack.EMPTY;
    }

    @Override
    public void save(CompoundTag nbt) {
        super.save(nbt);
        if (!map.isEmpty()) {
            nbt.put(NavigationUpgradeData.TAG_MAP, map.save(new CompoundTag()));
        }
    }
}
