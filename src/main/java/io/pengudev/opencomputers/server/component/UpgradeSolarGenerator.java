package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import java.util.Map;

/**
 * A solar generator upgrade: generates energy for the device it's in while the sun shines on it, i.e. by day, with
 * the sky visible above, and no rain (unless in a biome without any, like deserts). Checked every 5 seconds.
 */
public class UpgradeSolarGenerator extends ManagedEnvironment implements DeviceInfo {

    private static final int CHECK_INTERVAL = 100;

    private final EnvironmentHost host;
    private int ticksUntilCheck;
    private boolean isSunShining;

    public UpgradeSolarGenerator(EnvironmentHost host) {
        this.host = host;
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network).withConnector().create());
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return Map.of(
                DeviceAttribute.Class, DeviceClass.Power,
                DeviceAttribute.Description, "Solar panel",
                DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                DeviceAttribute.Product, "Enligh10");
    }

    public boolean isSunShining() {
        return isSunShining;
    }

    @Override
    public boolean canUpdate() {
        return true;
    }

    @Override
    public void update() {
        super.update();
        if (--ticksUntilCheck <= 0) {
            ticksUntilCheck = CHECK_INTERVAL;
            isSunShining = isSunVisible();
        }
        if (isSunShining && node() instanceof Connector connector) {
            connector.changeBuffer(ConfigModules.get(PowerConfig.class).solarGeneratorEfficiency);
        }
    }

    private boolean isSunVisible() {
        Level level = host.level();
        if (level == null) {
            return false;
        }
        BlockPos pos = BlockPos.containing(host.xPosition(), host.yPosition(), host.zPosition()).above();
        return level.isDay() && level.dimensionType().hasSkyLight() && level.canSeeSky(pos) &&
                (!level.getBiome(pos).value().hasPrecipitation() || (!level.isRaining() && !level.isThundering()));
    }
}
