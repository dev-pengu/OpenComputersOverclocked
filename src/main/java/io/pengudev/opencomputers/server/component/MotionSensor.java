package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ComputerConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.stream.Collectors;

/**
 * The {@code motion_sensor} component: signals {@code motion} with the relative position (and, if enabled, the
 * name) of living entities it can see within 8 blocks when they show up, or move more than its sensitivity.
 * Invisible ones go unnoticed; darkness doesn't matter, it's infrared.
 */
public class MotionSensor extends ManagedEnvironment implements DeviceInfo {

    private static final int RADIUS = 8;
    private static final double DEFAULT_SENSITIVITY = 0.4;
    private static final String TAG_SENSITIVITY = "oc:sensitivity";

    private static final Map<String, String> DEVICE_INFO = Map.of(
            DeviceAttribute.Class, DeviceClass.Generic,
            DeviceAttribute.Description, "Motion sensor",
            DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
            DeviceAttribute.Product, "Blinker M1K0",
            DeviceAttribute.Capacity, String.valueOf(RADIUS));

    private final EnvironmentHost host;
    private volatile double sensitivity = DEFAULT_SENSITIVITY;
    private final Map<LivingEntity, Vec3> tracked = new WeakHashMap<>();

    public MotionSensor(EnvironmentHost host) {
        this.host = host;
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network)
                .withComponent("motion_sensor")
                .withConnector()
                .create());
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return DEVICE_INFO;
    }

    private Vec3 origin() {
        return new Vec3(host.xPosition(), host.yPosition(), host.zPosition());
    }

    @Override
    public boolean canUpdate() {
        return host.level() != null && !host.level().isClientSide();
    }

    @Override
    public void update() {
        Level level = host.level();
        if (level == null || level.getGameTime() % 10 != 0) {
            return;
        }
        Vec3 origin = origin();
        Set<LivingEntity> visible = level.getEntitiesOfClass(LivingEntity.class, new AABB(origin, origin)
                .inflate(RADIUS))
                .stream()
                .filter(entity -> entity.isAlive() && entity.position().distanceToSqr(origin) <= RADIUS * RADIUS &&
                        isVisible(level, origin, entity))
                .collect(Collectors.toSet());
        tracked.keySet().retainAll(visible);
        double threshold = sensitivity * sensitivity * 2;
        for (LivingEntity entity : visible) {
            Vec3 previous = tracked.get(entity);
            if (previous == null || entity.position().distanceToSqr(previous) > threshold) {
                signal(entity, origin);
            }
            tracked.put(entity, entity.position());
        }
    }

    static boolean isVisible(Level level, Vec3 origin, LivingEntity entity) {
        if (entity.hasEffect(MobEffects.INVISIBILITY)) {
            return false;
        }
        Vec3 feet = entity.position();
        return isClearPath(level, origin, feet) || isClearPath(level, origin, feet.add(0, entity.getEyeHeight(), 0));
    }

    private static boolean isClearPath(Level level, Vec3 origin, Vec3 target) {
        Vec3 direction = target.subtract(origin);
        if (direction.lengthSqr() < 1) {
            return true;
        }
        Vec3 start = origin.add(direction.normalize().scale(0.9));
        return level.clip(new ClipContext(start, target, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, null))
                .getType() == HitResult.Type.MISS;
    }

    private void signal(LivingEntity entity, Vec3 origin) {
        Node node = node();
        if (node == null) {
            return;
        }
        Vec3 offset = entity.position().subtract(origin);
        if (ConfigModules.get(ComputerConfig.class).inputUsername) {
            node.sendToReachable("computer.signal", "motion", offset.x, offset.y, offset.z,
                    entity.getName().getString());
        } else {
            node.sendToReachable("computer.signal", "motion", offset.x, offset.y, offset.z);
        }
    }

    // ----------------------------------------------------------------------- //

    @Callback(direct = true, doc = "function():number -- Gets the current sensor sensitivity.")
    public Object[] getSensitivity(Context context, Arguments args) {
        return new Object[] { sensitivity };
    }

    @Callback(direct = true,
              doc = "function(value:number):number -- Sets the sensor's sensitivity. Returns the old value.")
    public synchronized Object[] setSensitivity(Context context, Arguments args) {
        double old = sensitivity;
        sensitivity = Math.max(0.2, args.checkDouble(0));
        return new Object[] { old };
    }

    @Override
    public void load(CompoundTag nbt) {
        super.load(nbt);
        sensitivity = nbt.contains(TAG_SENSITIVITY) ? Math.max(0.2, nbt.getDouble(TAG_SENSITIVITY)) :
                DEFAULT_SENSITIVITY;
    }

    @Override
    public void save(CompoundTag nbt) {
        super.save(nbt);
        nbt.putDouble(TAG_SENSITIVITY, sensitivity);
    }
}
