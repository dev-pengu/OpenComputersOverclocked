package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.testutil.ServerSideExtension;

import net.minecraft.world.level.Level;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerSideExtension.class)
class WorldSensorCardTest {

    @Test
    void reportsAnEarthLikeWorld() throws Exception {
        FileSystemComponentTest.Computer computer = new FileSystemComponentTest.Computer();
        NetworkAPIImpl.INSTANCE.joinNewNetwork(computer.node);
        // No world (and no space mod): ordinary conditions.
        WorldSensorCard card = new WorldSensorCard(new EnvironmentHost() {

            @Override
            public Level level() {
                return null;
            }

            @Override
            public double xPosition() {
                return 0;
            }

            @Override
            public double yPosition() {
                return 0;
            }

            @Override
            public double zPosition() {
                return 0;
            }

            @Override
            public void markDirty() {}
        });
        computer.node.connect(card.node());
        Component component = (Component) card.node();

        assertEquals("world_sensor", component.name());
        assertEquals(1.0, component.invoke("getGravity", computer)[0]);
        assertEquals(true, component.invoke("hasBreathableAtmosphere", computer)[0]);
        assertEquals(true, component.invoke("isGasPresent", computer, "oxygen")[0]);
        assertEquals(1.0, component.invoke("getWindLevel", computer)[0]);
    }
}
