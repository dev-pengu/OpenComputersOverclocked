package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.util.FakePlayerFactory;

import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * A leash upgrade: puts up to 8 animals on a leash, held by the device.
 */
public class UpgradeLeash extends WorldAware implements DeviceInfo {

    public static final int MAX_LEASHED_ENTITIES = 8;

    private final Entity holder;
    private final Set<UUID> leashed = new HashSet<>();
    private boolean reacquire;

    public <T extends Entity & EnvironmentHost> UpgradeLeash(T host) {
        super(host);
        this.holder = host;
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network).withComponent("leash").create());
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return Map.of(
                DeviceAttribute.Class, DeviceClass.Generic,
                DeviceAttribute.Description, "Leash",
                DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                DeviceAttribute.Product, "FlockControl (FC-3LS)");
    }

    private AABB around(double range) {
        return new AABB(position()).inflate(range);
    }

    @Callback(doc = "function(side:number):boolean -- Tries to put an entity on the specified side of the device onto a leash.")
    public Object[] leash(Context context, Arguments args) throws Exception {
        if (leashed.size() >= MAX_LEASHED_ENTITIES) {
            return new Object[] { null, ErrorMessage.TOO_MANY_LEASHED_ENTITIES };
        }
        Direction side = checkSide(args, 0);
        AABB near = new AABB(position());
        AABB bounds = near.minmax(near.move(side.getStepX() * 2.0, side.getStepY() * 2.0, side.getStepZ() * 2.0));
        var player = FakePlayerFactory.getMinecraft((ServerLevel) level());
        Optional<Mob> mob = level().getEntitiesOfClass(Mob.class, bounds,
                entity -> !entity.isLeashed() && entity.canBeLeashed(player)).stream().findFirst();
        if (mob.isEmpty()) {
            return new Object[] { null, ErrorMessage.NO_UNLEASHED_ENTITY };
        }
        mob.get().setLeashedTo(holder, true);
        leashed.add(mob.get().getUUID());
        context.pause(0.1);
        return new Object[] { true };
    }

    @Callback(doc = "function() -- Unleashes all currently leashed entities.")
    public Object[] unleash(Context context, Arguments args) throws Exception {
        unleashAll();
        return null;
    }

    @Override
    public void onDisconnect(Node node) {
        super.onDisconnect(node);
        if (node == node()) {
            try {
                unleashAll();
            } catch (Exception ignored) {
                // No world, nothing to unleash.
            }
        }
    }

    private void unleashAll() throws Exception {
        for (Mob mob : level().getEntitiesOfClass(Mob.class, around(5))) {
            if (leashed.contains(mob.getUUID()) && mob.getLeashHolder() == holder) {
                mob.dropLeash(true, false);
            }
        }
        leashed.clear();
    }

    @Override
    public boolean canUpdate() {
        return true;
    }

    @Override
    public void update() {
        super.update();
        if (!reacquire) {
            return;
        }
        reacquire = false;
        try {
            Set<UUID> found = new HashSet<>();
            for (Mob mob : level().getEntitiesOfClass(Mob.class, around(5))) {
                if (leashed.contains(mob.getUUID())) {
                    mob.setLeashedTo(holder, true);
                    found.add(mob.getUUID());
                }
            }
            leashed.retainAll(found);
        } catch (Exception ignored) {
            // No world yet.
        }
    }

    @Override
    public void load(CompoundTag nbt) {
        super.load(nbt);
        for (Tag tag : nbt.getList("leashedEntities", Tag.TAG_STRING)) {
            leashed.add(UUID.fromString(tag.getAsString()));
        }
        reacquire = !leashed.isEmpty();
    }

    @Override
    public void save(CompoundTag nbt) {
        super.save(nbt);
        ListTag list = new ListTag();
        for (UUID id : leashed) {
            list.add(StringTag.valueOf(id.toString()));
        }
        nbt.put("leashedEntities", list);
    }
}
