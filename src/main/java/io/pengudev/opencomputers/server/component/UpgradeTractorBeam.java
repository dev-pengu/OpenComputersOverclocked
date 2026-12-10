package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.common.agent.AgentHost;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The {@code tractor_beam} component of tractor beam upgrades: picks up a random item within 3 blocks of the device.
 * In tablets, into the inventory of the player holding it; in robots and drones, into their inventory.
 */
public class UpgradeTractorBeam extends ManagedEnvironment implements DeviceInfo {

    private static final int PICKUP_RADIUS = 3;
    private static final double SUCK_DELAY = 0.44;

    private final EnvironmentHost host;
    private final Consumer<ItemEntity> collector;

    public UpgradeTractorBeam(EnvironmentHost host, Supplier<Player> player) {
        this(host, item -> item.playerTouch(player.get()));
    }

    public UpgradeTractorBeam(AgentHost agent) {
        this(agent, item -> {
            ItemStack rest = agent.inventory().insert(item.getItem());
            if (rest.isEmpty()) {
                item.discard();
            } else {
                item.setItem(rest);
            }
        });
    }

    public UpgradeTractorBeam(EnvironmentHost host, Consumer<ItemEntity> collector) {
        this.host = host;
        this.collector = collector;
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network).withComponent("tractor_beam").create());
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return Map.of(
                DeviceAttribute.Class, DeviceClass.Generic,
                DeviceAttribute.Description, "Tractor beam",
                DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                DeviceAttribute.Product, "T313-K1N.3515");
    }

    @Callback(doc = "function():boolean -- Tries to pick up a random item in the robots' vicinity.")
    public Object[] suck(Context context, Arguments args) {
        Level level = host.level();
        if (level == null) {
            return new Object[] { false };
        }
        BlockPos pos = BlockPos.containing(host.xPosition(), host.yPosition(), host.zPosition());
        List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(PICKUP_RADIUS),
                item -> item.isAlive() && !item.hasPickUpDelay());
        if (items.isEmpty()) {
            return new Object[] { false };
        }
        ItemEntity item = items.get(level.random.nextInt(items.size()));
        int size = item.getItem().getCount();
        BlockPos itemPos = item.blockPosition();
        collector.accept(item);
        if (item.getItem().getCount() < size || !item.isAlive()) {
            context.pause(SUCK_DELAY);
            level.levelEvent(2003, itemPos, 0);
            return new Object[] { true };
        }
        return new Object[] { false };
    }
}
