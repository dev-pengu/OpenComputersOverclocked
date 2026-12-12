package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ComputerConfig;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.chunkloading.ChunkloaderTickets;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Map;
import java.util.UUID;

/**
 * The {@code chunkloader} component of chunkloader upgrades: while active, keeps the 3x3 chunks around the device
 * loaded, following it as it moves, for energy. It's active while its computer runs, unless turned off, and only
 * where the config allows it.
 */
public class UpgradeChunkloader extends ManagedEnvironment implements DeviceInfo {

    private final EnvironmentHost host;
    private @Nullable LongSet forced;
    private @Nullable ServerLevel forcedLevel;
    private @Nullable ChunkPos center;
    private volatile @Nullable Boolean requested;

    public UpgradeChunkloader(EnvironmentHost host) {
        this.host = host;
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network)
                .withComponent("chunkloader")
                .withConnector()
                .create());
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return Map.of(
                DeviceAttribute.Class, DeviceClass.Generic,
                DeviceAttribute.Description, "World stabilizer",
                DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                DeviceAttribute.Product, "Realizer9001-CL");
    }

    private @Nullable UUID owner() {
        Node node = node();
        try {
            return node == null || node.address() == null ? null : UUID.fromString(node.address());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private boolean isActive() {
        return forced != null;
    }

    // ----------------------------------------------------------------------- //

    @Override
    public boolean canUpdate() {
        return true;
    }

    @Override
    public void update() {
        super.update();
        Boolean request = requested;
        if (request != null) {
            requested = null;
            setActive(request, false);
        }
        PowerConfig power = ConfigModules.get(PowerConfig.class);
        if (!isActive() || host.level() == null || host.level().getGameTime() % (long) power.tickFrequency != 0) {
            return;
        }
        if (!(node() instanceof Connector connector) ||
                !connector.tryChangeBuffer(-power.chunkloaderCost * power.tickFrequency)) {
            setActive(false, false);
            return;
        }
        updateLoadedChunks();
    }

    @Callback(doc = "function():boolean -- Gets whether the chunkloader is currently active.")
    public Object[] isActive(Context context, Arguments args) {
        return new Object[] { isActive() };
    }

    /** Not direct, so on the server thread. */
    @Callback(doc = "function(enabled:boolean):boolean -- Enables or disables the chunkloader, returns true if active changed")
    public Object[] setActive(Context context, Arguments args) {
        return new Object[] { setActive(args.checkBoolean(0), true) };
    }

    @Override
    public void onConnect(Node node) {
        super.onConnect(node);
        UUID owner = owner();
        if (node != node() || owner == null || !(host.level() instanceof ServerLevel level)) {
            return;
        }
        ChunkloaderTickets.Restored restored = ChunkloaderTickets.reclaim(owner);
        if (restored == null) {
            return;
        }
        if (restored.dimension() != level.dimension() || !isDimensionAllowed(level)) {
            ServerLevel restoredLevel = level.getServer().getLevel(restored.dimension());
            if (restoredLevel != null) {
                for (long chunk : restored.chunks()) {
                    ChunkloaderTickets.force(restoredLevel, owner, chunk, false);
                }
            }
            OpenComputers.log().info("Releasing chunkloader upgrade chunks for {}.", owner);
            return;
        }
        OpenComputers.log().info("Reclaiming chunkloader upgrade chunks for {} in {}.", owner,
                level.dimension().location());
        forced = new LongOpenHashSet(restored.chunks());
        forcedLevel = level;
        updateLoadedChunks();
    }

    @Override
    public void onDisconnect(Node node) {
        super.onDisconnect(node);
        if (node == node()) {
            setActive(false, false);
        }
    }

    @Override
    public void onMessage(Message message) {
        super.onMessage(message);
        if (message.name().equals("computer.stopped")) {
            requested = false;
        } else if (message.name().equals("computer.started")) {
            requested = true;
        }
    }

    // ----------------------------------------------------------------------- //

    private boolean setActive(boolean enabled, boolean throwIfBlocked) {
        if (enabled && !isActive()) {
            if (!(host.level() instanceof ServerLevel level) || owner() == null) {
                return false;
            }
            if (!isDimensionAllowed(level)) {
                if (throwIfBlocked) {
                    throw new IllegalStateException(ErrorMessage.DIMENSION_BLACKLISTED);
                }
                return false;
            }
            forced = new LongOpenHashSet();
            forcedLevel = level;
            center = null;
            updateLoadedChunks();
            return true;
        }
        if (!enabled && isActive()) {
            release();
            return true;
        }
        return false;
    }

    private void release() {
        UUID owner = owner();
        if (forced != null && forcedLevel != null && owner != null) {
            for (long chunk : forced) {
                ChunkloaderTickets.force(forcedLevel, owner, chunk, false);
            }
        }
        forced = null;
        forcedLevel = null;
        center = null;
    }

    private void updateLoadedChunks() {
        UUID owner = owner();
        if (forced == null || forcedLevel == null || owner == null) {
            return;
        }
        if (host.level() != forcedLevel) {
            release();
            setActive(true, false);
            return;
        }
        ChunkPos now = new ChunkPos(BlockPos.containing(host.xPosition(), host.yPosition(), host.zPosition()));
        if (now.equals(center)) {
            return;
        }
        center = now;
        LongSet wanted = new LongOpenHashSet();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                wanted.add(ChunkPos.asLong(now.x + dx, now.z + dz));
            }
        }
        for (long chunk : forced) {
            if (!wanted.contains(chunk)) {
                ChunkloaderTickets.force(forcedLevel, owner, chunk, false);
            }
        }
        for (long chunk : wanted) {
            if (!forced.contains(chunk)) {
                ChunkloaderTickets.force(forcedLevel, owner, chunk, true);
            }
        }
        forced = wanted;
    }

    private static boolean isDimensionAllowed(ServerLevel level) {
        ComputerConfig config = ConfigModules.get(ComputerConfig.class);
        String id = level.dimension().location().toString();
        if (config.chunkloaderDimensionWhitelist.length > 0 &&
                !Arrays.asList(config.chunkloaderDimensionWhitelist).contains(id)) {
            return false;
        }
        return !Arrays.asList(config.chunkloaderDimensionBlacklist).contains(id);
    }
}
