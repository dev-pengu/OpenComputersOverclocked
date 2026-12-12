package io.pengudev.opencomputers.server.navigation;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The loaded waypoints, which navigation upgrades can find. Waypoint blocks register themselves while loaded.
 */
public final class Waypoints {

    public interface Waypoint {

        Level level();

        BlockPos position();

        Direction facing();

        String label();

        int maxInput();

        String address();
    }

    private static final Set<Waypoint> WAYPOINTS = ConcurrentHashMap.newKeySet();

    private Waypoints() {}

    public static void add(Waypoint waypoint) {
        WAYPOINTS.add(waypoint);
    }

    public static void remove(Waypoint waypoint) {
        WAYPOINTS.remove(waypoint);
    }

    public static void clear() {
        WAYPOINTS.clear();
    }

    public static List<Waypoint> find(Level level, Vec3 position, double range) {
        List<Waypoint> result = new ArrayList<>();
        double rangeSq = range * range;
        for (Waypoint waypoint : WAYPOINTS) {
            if (waypoint.level() == level && Vec3.atCenterOf(waypoint.position()).distanceToSqr(position) <= rangeSq) {
                result.add(waypoint);
            }
        }
        return result;
    }
}
