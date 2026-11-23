package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.common.redstone.RedstoneAware;
import io.pengudev.opencomputers.common.redstone.RedstoneChangedEventArgs;
import io.pengudev.opencomputers.config.module.ComputerConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.testutil.ServerSideExtension;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerSideExtension.class)
class RedstoneCardTest {

    /** A host with settable inputs, facing south (so local sides are global ones). */
    static final class Host implements RedstoneAware {

        final int[] input = new int[6];
        final int[] output = new int[6];

        @Override
        public int getInput(Direction side) {
            return input[side.get3DDataValue()];
        }

        @Override
        public int getOutput(Direction side) {
            return output[side.get3DDataValue()];
        }

        @Override
        public boolean setOutput(Direction side, int value) {
            boolean changed = output[side.get3DDataValue()] != value;
            output[side.get3DDataValue()] = value;
            return changed;
        }

        @Override
        public BlockPos redstonePosition() {
            return BlockPos.ZERO;
        }

        @Override
        public Direction toGlobal(Direction side) {
            return side;
        }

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
    }

    private FileSystemComponentTest.Computer computer;
    private NetworkCardTest.Listener listener;
    private Host host;
    private RedstoneCard card;

    @BeforeEach
    void setUp() {
        computer = new FileSystemComponentTest.Computer();
        NetworkAPIImpl.INSTANCE.joinNewNetwork(computer.node);
        listener = new NetworkCardTest.Listener();
        computer.node.connect(listener.node);
        host = new Host();
        card = new RedstoneCard(host);
        computer.node.connect(card.node());
    }

    private Object[] call(String method, Object... args) throws Exception {
        return ((Component) card.node()).invoke(method, computer, args);
    }

    @Test
    void readsInputsBySide() throws Exception {
        host.input[Direction.SOUTH.get3DDataValue()] = 7;

        assertEquals("redstone", ((Component) card.node()).name());
        assertEquals(7, call("getInput", 3)[0], "3 is the front");
        @SuppressWarnings("unchecked")
        Map<Integer, Integer> all = (Map<Integer, Integer>) call("getInput")[0];
        assertEquals(6, all.size());
        assertEquals(7, all.get(3));
        assertThrows(IllegalArgumentException.class, () -> call("getInput", 6));
    }

    @Test
    void setsOutputsAndReturnsThePreviousValues() throws Exception {
        assertEquals(0, call("setOutput", 1, 15)[0]);
        assertEquals(15, host.output[1]);
        assertEquals(15, call("setOutput", 1, 99)[0]);
        assertEquals(15, host.output[1], "clamped to 15");

        @SuppressWarnings("unchecked")
        Map<Integer, Integer> previous = (Map<Integer, Integer>) call("setOutput", Map.of(2.0, 3.0, 4.0, 5.0))[0];
        assertEquals(15, previous.get(1));
        assertEquals(3, host.output[2]);
        assertEquals(5, host.output[4]);
        assertEquals(3, call("getOutput", 2)[0]);
    }

    @Test
    void changingOutputsPausesTheComputer() throws Exception {
        call("setOutput", 0, 1);
        assertEquals(ServerSideExtension.config(ComputerConfig.class).redstoneDelay, computer.paused, 1e-9);
        call("setOutput", 0, 1);
        assertEquals(ServerSideExtension.config(ComputerConfig.class).redstoneDelay, computer.paused, 1e-9,
                "no change, no pause");
    }

    @Test
    void inputChangesAreSignaled() {
        card.onMessage(message(new RedstoneChangedEventArgs(Direction.UP, 0, 12, -1)));

        Object[] signal = listener.messages.stream()
                .filter(m -> m.name().equals("computer.signal") && "redstone_changed".equals(m.data()[0]))
                .findFirst().orElseThrow().data();
        assertArrayEquals(new Object[] { "redstone_changed", 1, 0, 12 }, signal);
    }

    @Test
    void risingToTheWakeThresholdStartsTheComputer() throws Exception {
        card.node().connect(listener.node);
        assertEquals(0, call("setWakeThreshold", 10)[0]);

        card.onMessage(message(new RedstoneChangedEventArgs(Direction.UP, 0, 5, -1)));
        assertFalse(listener.wasStarted());
        card.onMessage(message(new RedstoneChangedEventArgs(Direction.UP, 5, 10, -1)));
        assertTrue(listener.wasStarted());
        assertEquals(10, call("getWakeThreshold")[0]);
    }

    @Test
    void theBlocksComponentWakesTheWholeNetwork() throws Exception {
        // The listener is only connected to the computer, not to the block's component.
        RedstoneCard block = new RedstoneCard(host, true);
        computer.node.connect(block.node());
        assertEquals(io.pengudev.opencomputers.api.network.Visibility.Network,
                ((Component) block.node()).visibility());
        ((Component) block.node()).invoke("setWakeThreshold", computer, 1);

        card.onMessage(message(new RedstoneChangedEventArgs(Direction.UP, 0, 1, -1)));
        assertFalse(listener.wasStarted(), "the card only wakes its neighbors");
        block.onRedstoneChanged(new RedstoneChangedEventArgs(Direction.UP, 0, 1, -1));
        assertTrue(listener.wasStarted());
    }

    private io.pengudev.opencomputers.api.network.Message message(RedstoneChangedEventArgs args) {
        return new io.pengudev.opencomputers.api.network.Message() {

            @Override
            public io.pengudev.opencomputers.api.network.Node source() {
                return computer.node;
            }

            @Override
            public String name() {
                return "redstone.changed";
            }

            @Override
            public Object[] data() {
                return new Object[] { args };
            }

            @Override
            public void abort() {}
        };
    }
}
