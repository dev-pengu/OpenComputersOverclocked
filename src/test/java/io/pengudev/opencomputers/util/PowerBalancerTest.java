package io.pengudev.opencomputers.util;

import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.Environment;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.testutil.ServerSideExtension;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerSideExtension.class)
class PowerBalancerTest {

    private static Connector connector(double buffer) {
        Environment host = new Environment() {

            @Override
            public Node node() {
                return null;
            }

            @Override
            public void onConnect(Node node) {}

            @Override
            public void onDisconnect(Node node) {}

            @Override
            public void onMessage(Message message) {}
        };
        Connector connector = (Connector) NetworkAPIImpl.INSTANCE.newNode(host, Visibility.None)
                .withConnector(buffer).create();
        NetworkAPIImpl.INSTANCE.joinNewNetwork(connector);
        return connector;
    }

    @Test
    void evensOutSeparateNetworks() {
        Connector full = connector(100);
        Connector empty = connector(300);
        full.changeBuffer(100);

        PowerBalancer.Totals totals = PowerBalancer.balance(List.of(full, empty));
        assertEquals(100, totals.buffer(), 1e-9);
        assertEquals(400, totals.size(), 1e-9);
        assertEquals(0.25, totals.ratio(), 1e-9);
        assertEquals(25, full.globalBuffer(), 1e-9);
        assertEquals(75, empty.globalBuffer(), 1e-9);
    }

    @Test
    void countsEachNetworkOnce() {
        Connector a = connector(100);
        Connector b = connector(100);
        a.connect(b);
        a.changeBuffer(100);

        PowerBalancer.Totals totals = PowerBalancer.balance(List.of(a, b));
        assertEquals(200, totals.size(), 1e-9, "one network, counted once");
        assertEquals(100, a.globalBuffer(), 1e-9, "nothing to balance");
    }
}
