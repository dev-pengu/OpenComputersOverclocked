package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.common.entity.DroneEntity;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The {@code drone} component, in the drone's own network: the drone's energy buffer, and the drone API. Drones
 * don't turn, so they can act towards any side, and sides are absolute. They move by changing their target, which
 * they then fly towards. See {@link AgentComponent} for shared functionality.
 */
public class DroneComponent extends AgentComponent implements DeviceInfo {

    private final DroneEntity drone;

    public DroneComponent(DroneEntity drone) {
        super(drone);
        this.drone = drone;
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network)
                .withComponent("drone")
                .withConnector(ConfigModules.get(PowerConfig.class).droneBuffer)
                .create());
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return Map.of(
                DeviceAttribute.Class, DeviceClass.System,
                DeviceAttribute.Description, "Drone",
                DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                DeviceAttribute.Product, "Overwatcher",
                DeviceAttribute.Capacity, String.valueOf(drone.inventory().inventorySize()));
    }

    @Override
    protected Direction checkSideForAction(Arguments args, int n) {
        return checkSide(args, n, Direction.values());
    }

    @Override
    protected List<ItemEntity> suckableItems(Direction side) {
        List<ItemEntity> items = new ArrayList<>(level().getEntitiesOfClass(ItemEntity.class, new AABB(position())));
        items.addAll(super.suckableItems(side));
        return items;
    }

    @Override
    protected void onSuckCollect() {
        level().playSound(null, drone.getX(), drone.getY(), drone.getZ(), SoundEvents.ITEM_PICKUP,
                SoundSource.NEUTRAL, 0.2f,
                ((level().random.nextFloat() - level().random.nextFloat()) * 0.7f + 1) * 2);
    }

    @Override
    protected void onWorldInteraction(Context context, double duration) {
        super.onWorldInteraction(context, duration * 2);
    }

    // ----------------------------------------------------------------------- //

    @Callback(doc = "function():string -- Get the status text currently being displayed in the GUI.")
    public Object[] getStatusText(Context context, Arguments args) {
        return new Object[] { drone.statusText() };
    }

    @Callback(doc = "function(value:string):string -- Set the status text to display in the GUI, returns new value.")
    public Object[] setStatusText(Context context, Arguments args) {
        drone.setStatusText(args.checkString(0));
        context.pause(0.1);
        return new Object[] { drone.statusText() };
    }

    @Callback(doc = "function():number -- Get the current color of the flap lights as an integer encoded RGB value (0xRRGGBB).")
    public Object[] getLightColor(Context context, Arguments args) {
        return new Object[] { drone.lightColor() };
    }

    @Callback(doc = "function(value:number):number -- Set the color of the flap lights to the specified integer encoded RGB value (0xRRGGBB).")
    public Object[] setLightColor(Context context, Arguments args) {
        drone.setLightColor(args.checkInteger(0));
        context.pause(0.1);
        return new Object[] { drone.lightColor() };
    }

    // ----------------------------------------------------------------------- //

    @Callback(doc = "function(dx:number, dy:number, dz:number) -- Change the target position by the specified offset.")
    public Object[] move(Context context, Arguments args) {
        double dx = args.checkDouble(0);
        double dy = args.checkDouble(1);
        double dz = args.checkDouble(2);
        drone.setTarget(drone.getTarget().add(dx, dy, dz));
        return null;
    }

    @Callback(doc = "function():number -- Get the current distance to the target position.")
    public Object[] getOffset(Context context, Arguments args) {
        return new Object[] { drone.position().distanceTo(drone.getTarget()) };
    }

    @Callback(doc = "function():number -- Get the current velocity in m/s.")
    public Object[] getVelocity(Context context, Arguments args) {
        return new Object[] { drone.getDeltaMovement().length() * 20 };
    }

    @Callback(doc = "function():number -- Get the maximum velocity, in m/s.")
    public Object[] getMaxVelocity(Context context, Arguments args) {
        return new Object[] { DroneEntity.MAX_VELOCITY * 20 };
    }

    @Callback(doc = "function():number -- Get the currently set acceleration.")
    public Object[] getAcceleration(Context context, Arguments args) {
        return new Object[] { drone.targetAcceleration() * 20 };
    }

    @Callback(doc = "function(value:number):number -- Try to set the acceleration to the specified value and return the new acceleration.")
    public Object[] setAcceleration(Context context, Arguments args) {
        drone.setTargetAcceleration((float) (args.checkDouble(0) / 20.0));
        return new Object[] { drone.targetAcceleration() * 20 };
    }
}
