package io.pengudev.opencomputers.util;

import io.pengudev.opencomputers.api.network.Connector;

import java.util.ArrayList;
import java.util.List;

/**
 * Evens out the energy of separate networks: each ends up as full, relative to its capacity, as all
 * of them together. Used by blocks with a node per side, like racks and power distributors.
 */
public final class PowerBalancer {

    public record Totals(double buffer, double size) {

        public double ratio() {
            return size > 0 ? buffer / size : 0;
        }
    }

    private PowerBalancer() {}

    public static Totals balance(Iterable<Connector> connectors) {
        double sumBuffer = 0;
        double sumSize = 0;
        List<Connector> primaries = new ArrayList<>();
        for (Connector connector : connectors) {
            if (connector.network() != null &&
                    primaries.stream().noneMatch(other -> other.network() == connector.network())) {
                primaries.add(connector);
                sumBuffer += connector.globalBuffer();
                sumSize += connector.globalBufferSize();
            }
        }
        if (primaries.size() > 1 && sumSize > 0) {
            double ratio = sumBuffer / sumSize;
            for (Connector connector : primaries) {
                connector.changeBuffer(connector.globalBufferSize() * ratio - connector.globalBuffer());
            }
        }
        return new Totals(sumBuffer, sumSize);
    }
}
