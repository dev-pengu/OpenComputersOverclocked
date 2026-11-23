package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.testutil.ServerSideExtension;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.*;

/** What can be tested without a world; the transfers themselves need one. */
@ExtendWith(ServerSideExtension.class)
class TransposerTest {

    private static Component connect(Transposer transposer, FileSystemComponentTest.Computer computer) {
        NetworkAPIImpl.INSTANCE.joinNewNetwork(computer.node);
        computer.node.connect(transposer.node());
        return (Component) transposer.node();
    }

    @Test
    void theBlockIsForTheNetworkAndTheUpgradeForItsComputer() {
        FileSystemComponentTest.Computer computer = new FileSystemComponentTest.Computer();
        assertEquals(Visibility.Network,
                connect(new Transposer(new RedstoneCardTest.Host(), false, () -> {}), computer).visibility());
        assertEquals(Visibility.Neighbors,
                connect(new Transposer(new RedstoneCardTest.Host(), true, () -> {}), computer).visibility());
    }

    @Test
    void transfersCostEnergyAndShowActivity() throws Exception {
        FileSystemComponentTest.Computer computer = new FileSystemComponentTest.Computer();
        int[] activity = { 0 };
        Component transposer = connect(new Transposer(new RedstoneCardTest.Host(), false, () -> activity[0]++),
                computer);

        assertArrayEquals(new Object[] { null, "not enough energy" },
                transposer.invoke("transferItem", computer, 0, 1));
        assertEquals(0, activity[0]);

        ServerSideExtension.config(PowerConfig.class).ignorePower = true;
        try {
            // Paid for, but the host isn't in a world.
            assertThrows(Exception.class, () -> transposer.invoke("transferItem", computer, 0, 1));
            assertEquals(1, activity[0]);
            assertThrows(IllegalArgumentException.class, () -> transposer.invoke("transferItem", computer, 6, 1));
        } finally {
            ServerSideExtension.config(PowerConfig.class).ignorePower = false;
        }
    }
}
