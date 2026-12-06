package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.api.event.GeolyzerEvent;
import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.testutil.ServerSideExtension;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerSideExtension.class)
class GeolyzerTest {

    private FileSystemComponentTest.Computer computer;
    private Geolyzer geolyzer;
    private final List<GeolyzerEvent.Scan> scans = new ArrayList<>();
    private boolean cancel;
    private final Consumer<GeolyzerEvent> poster = e -> {
        if (e instanceof GeolyzerEvent.Scan scan) {
            scans.add(scan);
        }
        if (cancel) {
            e.setCanceled(true);
        }
    };
    private Consumer<GeolyzerEvent> oldPoster;

    @BeforeEach
    void setUp() {
        ServerSideExtension.config(PowerConfig.class).ignorePower = true;
        computer = new FileSystemComponentTest.Computer();
        NetworkAPIImpl.INSTANCE.joinNewNetwork(computer.node);
        geolyzer = new Geolyzer(new RedstoneCardTest.Host());
        computer.node.connect(geolyzer.node());
        oldPoster = Geolyzer.eventPoster;
        Geolyzer.eventPoster = poster;
    }

    @AfterEach
    void tearDown() {
        Geolyzer.eventPoster = oldPoster;
        ServerSideExtension.config(PowerConfig.class).ignorePower = false;
    }

    private Object[] call(String method, Object... args) throws Exception {
        return ((Component) geolyzer.node()).invoke(method, computer, args);
    }

    @Test
    void scansAColumnByDefault() throws Exception {
        assertEquals("geolyzer", ((Component) geolyzer.node()).name());
        Object[] result = call("scan", 1, -2);

        GeolyzerEvent.Scan scan = scans.get(0);
        assertEquals(1, scan.minX);
        assertEquals(1, scan.maxX);
        assertEquals(-2, scan.minZ);
        assertEquals(-32, scan.minY);
        assertEquals(31, scan.maxY);
        assertSame(scan.data, result[0]);
        assertEquals(true, scan.options.isEmpty());
    }

    @Test
    void scansVolumesWithNegativeSizes() throws Exception {
        call("scan", 0, 0, 0, -2, 2, 4, true);

        GeolyzerEvent.Scan scan = scans.get(0);
        assertEquals(-3, scan.minX, "x + w - 1");
        assertEquals(0, scan.maxX);
        assertEquals(1, scan.maxZ);
        assertEquals(3, scan.maxY);
        assertEquals(false, scan.options.get("includeReplaceable"), "true means ignore replaceable blocks");
    }

    @Test
    void limitsVolumeAndRange() {
        assertThrows(IllegalArgumentException.class, () -> call("scan", 0, 0, 0, 4, 4, 5));
        assertThrows(IllegalArgumentException.class, () -> call("scan", 33, 0));
        assertTrue(scans.isEmpty());
    }

    @Test
    void canceledScansReturnAnError() throws Exception {
        cancel = true;
        assertArrayEquals(new Object[] { null, "scan was canceled" }, call("scan", 0, 0));
    }

    @Test
    void scansCostEnergy() throws Exception {
        ServerSideExtension.config(PowerConfig.class).ignorePower = false;
        assertArrayEquals(new Object[] { null, "not enough energy" }, call("scan", 0, 0));
        assertTrue(scans.isEmpty());
    }
}
