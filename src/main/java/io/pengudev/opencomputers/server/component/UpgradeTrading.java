package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.RobotConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** A trading upgrade: lists the trades of the villagers (and other merchants) in range, as {@link Trade} values. */
public class UpgradeTrading extends WorldAware implements DeviceInfo {

    public UpgradeTrading(EnvironmentHost host) {
        super(host);
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network).withComponent("trading").create());
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return Map.of(
                DeviceAttribute.Class, DeviceClass.Generic,
                DeviceAttribute.Description, "Ware trader",
                DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                DeviceAttribute.Product, "Capitalism H.O. 1200T");
    }

    static double maxRange() {
        return ConfigModules.get(RobotConfig.class).tradingRange;
    }

    static boolean isInRange(EnvironmentHost host, Entity merchant) {
        double range = maxRange();
        return merchant.distanceToSqr(host.xPosition(), host.yPosition(), host.zPosition()) <= range * range;
    }

    @Callback(doc = "function():table -- Returns a table of trades in range as userdata objects.")
    public Object[] getTrades(Context context, Arguments args) throws Exception {
        double range = maxRange();
        Vec3 center = new Vec3(host.xPosition(), host.yPosition(), host.zPosition());
        List<Entity> merchants = new ArrayList<>(level().getEntitiesOfClass(Entity.class,
                new AABB(center, center).inflate(range),
                entity -> entity instanceof Merchant && entity.isAlive() && isInRange(host, entity)));
        merchants.sort(Comparator.comparing(Entity::getUUID));
        List<Trade> trades = new ArrayList<>();
        for (int i = 0; i < merchants.size(); i++) {
            Merchant merchant = (Merchant) merchants.get(i);
            for (int index = 0; index < merchant.getOffers().size(); index++) {
                trades.add(new Trade(host, merchants.get(i), index, i + 1));
            }
        }
        return new Object[] { trades.toArray() };
    }
}
