package io.pengudev.opencomputers.server.machine;

import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.testutil.ServerSideExtension;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerSideExtension.class)
class MachineSupportTest {

    private static final String TAG = "oc:computer";

    private final TestMachine.Host host = new TestMachine.Host();

    private MachineSupport support() {
        return new MachineSupport(host, TAG, created -> new TestMachine((TestMachine.Host) created));
    }

    /** Saved machine state with a user, which loading restores, so it shows whether state was loaded. */
    private static CompoundTag savedWithUser(String user) {
        CompoundTag state = new CompoundTag();
        ListTag users = new ListTag();
        users.add(StringTag.valueOf(user));
        state.put("users", users);
        CompoundTag tag = new CompoundTag();
        tag.put(TAG, state);
        return tag;
    }

    // ----------------------------------------------------------------------- //
    // Creating, loading and saving

    @Test
    void stateLoadedBeforeTheMachineExistsIsLoadedIntoIt() {
        MachineSupport support = support();

        support.load(savedWithUser("alice"));
        assertNull(support.machine(), "loading doesn't create the machine");
        TestMachine machine = (TestMachine) support.create();

        assertArrayEquals(new String[] { "alice" }, machine.users());
    }

    @Test
    void stateLoadedBeforeTheMachineExistsIsSavedUnchanged() {
        MachineSupport support = support();
        CompoundTag loaded = savedWithUser("alice");
        support.load(loaded);

        CompoundTag saved = new CompoundTag();
        support.save(saved);

        assertEquals(loaded.getCompound(TAG), saved.getCompound(TAG),
                "e.g. a block entity saved before its first tick");
    }

    @Test
    void nothingToSaveWithoutMachineOrLoadedState() {
        CompoundTag saved = new CompoundTag();

        support().save(saved);

        assertFalse(saved.contains(TAG));
    }

    @Test
    void savedStateRoundTripsThroughAnotherHost() {
        MachineSupport first = support();
        first.load(savedWithUser("alice"));
        first.create();
        first.joinNetwork(); // As hosts do before saving: the saved state includes the node's address.
        CompoundTag saved = new CompoundTag();
        first.save(saved);

        TestMachine.Host otherHost = new TestMachine.Host();
        MachineSupport second = new MachineSupport(otherHost, TAG,
                created -> new TestMachine((TestMachine.Host) created));
        second.create();
        second.load(saved);

        assertArrayEquals(new String[] { "alice" }, second.machine().users());
    }

    @Test
    void createIsIdempotent() {
        MachineSupport support = support();

        assertSame(support.create(), support.create());
    }

    @Test
    void costPerTickComesFromTheConfig() {
        MachineSupport support = support().costPerTick(power -> power.robotCost);

        double expected = ConfigModules.get(PowerConfig.class).robotCost;
        assertEquals(expected, support.create().getCostPerTick(), 1e-9);
    }

    @Test
    void withoutCostTheMachineKeepsTheDefault() {
        double expected = ConfigModules.get(PowerConfig.class).computerCost;

        assertEquals(expected, support().create().getCostPerTick(), 1e-9);
    }

    // ----------------------------------------------------------------------- //
    // Reporting state changes

    @Test
    void updateReportsTheFirstStateThenOnlyChanges() {
        MachineSupport support = support();
        TestMachine machine = (TestMachine) support.create();
        support.joinNetwork();
        machine.connector().changeBuffer(500);

        assertTrue(support.update(), "the first update reports, even though nothing changed");
        assertFalse(support.isRunning());
        assertFalse(support.update(), "then nothing until something changes");

        assertTrue(machine.start());
        assertTrue(support.update(), "starting is reported");
        assertTrue(support.isRunning());
        assertFalse(support.update());

        machine.crash("boom");
        machine.tick(2);
        assertTrue(support.update(), "crashing is reported");
        assertTrue(support.hasErrored());
        assertFalse(support.isRunning());
    }

    @Test
    void loadingAndRequestsMakeTheNextUpdateReport() {
        MachineSupport support = support();
        support.create();
        support.update();
        assertFalse(support.update());

        support.reportOnNextUpdate();
        assertTrue(support.update());

        support.load(savedWithUser("alice"));
        assertTrue(support.update(), "the loaded state may differ from what clients were told");
    }

    @Test
    void updateWithoutMachineDoesNothing() {
        MachineSupport support = support();

        assertFalse(support.update());
        assertFalse(support.isRunning());
        assertFalse(support.hasErrored());
    }

    // ----------------------------------------------------------------------- //
    // Network

    @Test
    void onlyTheMachinesNodeIsTheMachineNode() {
        MachineSupport support = support();
        assertFalse(support.isMachineNode(null));
        Node machineNode = support.create().node();
        Node other = new MachineTest.Listener().node;

        assertTrue(support.isMachineNode(machineNode));
        assertFalse(support.isMachineNode(other));
        assertFalse(support.onMachineConnect(other), "other nodes aren't prepared or connected to");
    }

    @Test
    void ownsNoEnergyEmptiesTheMachinesBufferWhenItConnects() {
        MachineSupport support = support().ownsNoEnergy();
        Connector node = (Connector) support.create().node();
        support.joinNetwork();
        assertTrue(node.localBufferSize() > 0, "machines come with a buffer");

        assertTrue(support.onMachineConnect(node));

        assertEquals(0, node.localBufferSize());
    }

    @Test
    void machinesOwnTheirEnergyByDefault() {
        MachineSupport support = support();
        Connector node = (Connector) support.create().node();
        support.joinNetwork();
        double size = node.localBufferSize();

        assertTrue(support.onMachineConnect(node));

        assertEquals(size, node.localBufferSize());
    }

    @Test
    void joinNetworkJoinsOnce() {
        MachineSupport support = support();
        assertFalse(support.joinNetwork(), "no machine, no network");
        support.create();

        assertTrue(support.joinNetwork());
        assertNotNull(support.node().network());
        assertFalse(support.joinNetwork(), "already in one");
    }

    @Test
    void removeNetworkRemovesEveryNodeInIt() {
        MachineSupport support = support();
        support.create();
        support.joinNetwork();
        Node other = new MachineTest.Listener().node;
        support.node().connect(other);

        support.removeNetwork();

        assertNull(support.node().network());
        assertNull(other.network());
        assertDoesNotThrow(support::removeNetwork, "nothing left to remove");
    }

    @Test
    void removeNetworkWithoutMachineDoesNothing() {
        assertDoesNotThrow(() -> support().removeNetwork());
    }
}
