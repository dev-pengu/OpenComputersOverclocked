package io.pengudev.opencomputers.server.network;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.network.WirelessEndpoint;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.*;

/** Registry of wireless endpoints (wireless network cards, access points, ...) per dimension. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@Mod.EventBusSubscriber(modid = Constants.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WirelessNetwork {

    private static final Map<ResourceKey<Level>, Set<WirelessEndpoint>> DIMENSIONS = new HashMap<>();

    @SubscribeEvent
    public static void onLevelLoad(LevelEvent.Load e) {
        if (e.getLevel() instanceof Level level && !level.isClientSide()) {
            removeDimension(level.dimension());
        }
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload e) {
        if (e.getLevel() instanceof Level level && !level.isClientSide()) {
            removeDimension(level.dimension());
        }
    }

    // Safety clean up, in case some block entities didn't properly leave the network.
    @SubscribeEvent
    public static void onChunkUnload(ChunkEvent.Unload e) {
        LevelAccessor level = e.getLevel();
        if (level == null || level.isClientSide() || !(e.getChunk() instanceof LevelChunk chunk)) {
            return;
        }
        for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
            if (blockEntity instanceof WirelessEndpoint endpoint) {
                remove(endpoint);
            }
        }
    }

    // ----------------------------------------------------------------------- //

    public static synchronized void add(WirelessEndpoint endpoint) {
        DIMENSIONS
                .computeIfAbsent(endpoint.level().dimension(), key -> new LinkedHashSet<>())
                .add(endpoint);
    }

    /**
     * Called when an endpoint moved. Positions are read live when sending, so within a dimension
     * there is nothing to update. A registered endpoint that changed dimensions is moved to its new
     * dimension; endpoints that aren't registered stay unregistered.
     */
    public static synchronized void update(WirelessEndpoint endpoint) {
        ResourceKey<Level> dimension = endpoint.level().dimension();
        Set<WirelessEndpoint> current = DIMENSIONS.get(dimension);
        if (current != null && current.contains(endpoint)) {
            return;
        }
        boolean wasRegistered = false;
        for (Set<WirelessEndpoint> endpoints : DIMENSIONS.values()) {
            wasRegistered |= endpoints.remove(endpoint);
        }
        if (wasRegistered) {
            add(endpoint);
        }
    }

    public static synchronized boolean remove(
                                              WirelessEndpoint endpoint, ResourceKey<Level> dimension) {
        Set<WirelessEndpoint> endpoints = DIMENSIONS.get(dimension);
        return endpoints != null && endpoints.remove(endpoint);
    }

    public static synchronized boolean remove(WirelessEndpoint endpoint) {
        Level level = endpoint.level();
        return level != null && remove(endpoint, level.dimension());
    }

    private static synchronized void removeDimension(ResourceKey<Level> dimension) {
        DIMENSIONS.remove(dimension);
    }

    // ----------------------------------------------------------------------- //

    /**
     * The endpoints a packet sent from the specified endpoint with the specified signal strength
     * reaches. Blocks between the endpoints weaken the signal by their hardness.
     */
    public static List<WirelessEndpoint> computeReachableFrom(
                                                              WirelessEndpoint source, double strength) {
        if (strength <= 0) {
            return List.of();
        }
        List<WirelessEndpoint> candidates;
        synchronized (WirelessNetwork.class) {
            Set<WirelessEndpoint> endpoints = DIMENSIONS.get(source.level().dimension());
            if (endpoints == null) {
                return List.of();
            }
            candidates = new ArrayList<>(endpoints);
        }

        double range = strength + 1;
        List<WirelessEndpoint> result = new ArrayList<>();
        for (WirelessEndpoint endpoint : candidates) {
            if (endpoint == source) {
                continue;
            }
            double dx = endpoint.x() - source.x();
            double dy = endpoint.y() - source.y();
            double dz = endpoint.z() - source.z();
            double squaredDistance = dx * dx + dy * dy + dz * dz;
            if (squaredDistance <= range * range &&
                    isUnobstructed(source, endpoint, Math.sqrt(squaredDistance), strength)) {
                result.add(endpoint);
            }
        }
        return result;
    }

    public static synchronized List<WirelessEndpoint> endpoints(ResourceKey<Level> dimension) {
        Set<WirelessEndpoint> endpoints = DIMENSIONS.get(dimension);
        return endpoints == null ? List.of() : new ArrayList<>(endpoints);
    }

    public static List<WirelessEndpoint> computeWithin(WirelessEndpoint source, Vec3 from, double distance) {
        List<WirelessEndpoint> candidates;
        synchronized (WirelessNetwork.class) {
            Set<WirelessEndpoint> endpoints = DIMENSIONS.get(source.level().dimension());
            if (endpoints == null) {
                return List.of();
            }
            candidates = new ArrayList<>(endpoints);
        }
        double squared = distance * distance;
        List<WirelessEndpoint> result = new ArrayList<>();
        for (WirelessEndpoint endpoint : candidates) {
            if (endpoint != source &&
                    from.distanceToSqr(endpoint.x() + 0.5, endpoint.y() + 0.5, endpoint.z() + 0.5) <= squared) {
                result.add(endpoint);
            }
        }
        return result;
    }

    private static boolean isUnobstructed(
                                          WirelessEndpoint reference, WirelessEndpoint endpoint, double distance,
                                          double strength) {
        double gap = distance - 1;
        if (gap <= 0) {
            return true;
        }
        // If there's some space between the two endpoints, figure out whether the signal is obstructed
        // by taking
        // a few samples (more the further apart they are) and summing the hardness of the blocks hit.
        // If the
        // strength left after crossing the distance doesn't suffice to get through them, the packet is
        // blocked.
        Level level = endpoint.level();
        RandomSource random = level.getRandom();

        Vec3 origin = new Vec3(reference.x(), reference.y(), reference.z());
        Vec3 target = new Vec3(endpoint.x(), endpoint.y(), endpoint.z());

        // Direction from the sender to the receiver, and two vectors orthogonal to it.
        Vec3 v = target.subtract(origin).normalize();
        Vec3 up = v.x == 0 && v.z == 0 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 side = v.cross(up);
        Vec3 top = v.cross(side);

        double hardness = 0;
        int samples = Math.max(1, (int) Math.sqrt(gap));
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < samples; i++) {
            double rGap = random.nextDouble() * gap;
            // Jitter, so we don't only test the perfect line between two endpoints that are diagonal to
            // each other.
            int rSide = random.nextInt(3) - 1;
            int rTop = random.nextInt(3) - 1;
            pos.set(
                    origin.x + v.x * rGap + side.x * rSide + top.x * rTop,
                    origin.y + v.y * rGap + side.y * rSide + top.y * rTop,
                    origin.z + v.z * rGap + side.z * rSide + top.z * rTop);
            if (level.isLoaded(pos)) {
                hardness += level.getBlockState(pos).getDestroySpeed(level, pos);
            }
        }

        // Normalize and scale the obstructions.
        hardness *= gap / samples;

        // See if we have enough power to overcome the obstructions.
        return strength - gap > hardness;
    }
}
