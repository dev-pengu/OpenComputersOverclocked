package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.IntegrationConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/** Base of components that look at the world around their host, by sides (the world's directions). */
public abstract class WorldAware extends ManagedEnvironment {

    public static final Object[] NO_INVENTORY = { null, ErrorMessage.NO_INVENTORY };
    public static final Object[] NOT_ENABLED = { null, ErrorMessage.NOT_ENABLED_IN_CONFIG };

    protected final EnvironmentHost host;

    protected WorldAware(EnvironmentHost host) {
        this.host = host;
    }

    public BlockPos position() {
        return BlockPos.containing(host.xPosition(), host.yPosition(), host.zPosition());
    }

    public Level level() throws Exception {
        Level level = host.level();
        if (level == null) {
            throw new Exception("not in a world");
        }
        return level;
    }

    public Direction checkSide(Arguments args, int index) {
        int side = args.checkInteger(index);
        if (side < 0 || side > 5) {
            throw new IllegalArgumentException(ErrorMessage.INVALID_SIDE);
        }
        return Direction.from3DDataValue(side);
    }

    public static boolean inspectionAllowed() {
        return ConfigModules.get(IntegrationConfig.class).allowItemStackInspection;
    }
}
