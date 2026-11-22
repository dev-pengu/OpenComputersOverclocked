package io.pengudev.opencomputers.server.network;

import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.testutil.ServerSideExtension;

import net.minecraft.nbt.CompoundTag;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerSideExtension.class)
class ComponentTest {

    private final NetworkAPIImpl api = NetworkAPIImpl.INSTANCE;

    public static class Calculator extends TestHost {

        Calculator(String label) {
            super(label);
        }

        @Callback(doc = "function(a:number, b:number):number -- Adds two numbers.")
        public Object[] add(Context context, Arguments args) {
            return new Object[] { args.checkInteger(0) + args.checkInteger(1) };
        }

        @Callback("renamed")
        public Object[] other(Context context, Arguments args) {
            return new Object[] { "hi" };
        }
    }

    /** A host that tracks the components it can see, like a machine. */
    static class Tracker extends TestHost implements ComponentAwareHost {

        final List<String> added = new ArrayList<>();
        final List<String> removed = new ArrayList<>();

        Tracker(String label) {
            super(label);
        }

        @Override
        public void addComponent(Component component) {
            added.add(component.name());
        }

        @Override
        public void removeComponent(Component component) {
            removed.add(component.name());
        }
    }

    private Component component(TestHost host, Visibility reachability, String name, Visibility visibility) {
        host.node = api.newNode(host, reachability).withComponent(name, visibility).create();
        return (Component) host.node;
    }

    @Test
    void exposesCallbacks() throws Exception {
        Component calc = component(new Calculator("calc"), Visibility.Network, "calc", Visibility.Network);

        assertEquals(Set.of("add", "renamed"), Set.copyOf(calc.methods()));
        assertEquals(5, ((Number) calc.invoke("add", null, 2, 3.0)[0]).intValue());
        assertEquals("hi", calc.invoke("renamed", null)[0]);
        assertTrue(calc.annotation("add").doc().startsWith("function"));
        assertNull(calc.annotation("missing"));
        assertThrows(NoSuchMethodException.class, () -> calc.invoke("missing", null));
    }

    @Test
    void callbackArgumentErrorsPropagate() {
        Component calc = component(new Calculator("calc"), Visibility.Network, "calc", Visibility.Network);

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> calc.invoke("add", null, "x", 1));
        assertEquals("bad argument #1 (integer expected, got string)", e.getMessage());
    }

    @Test
    void visibilityCannotExceedReachability() {
        Component component = component(new TestHost("c"), Visibility.Neighbors, "c", Visibility.Neighbors);

        assertThrows(IllegalArgumentException.class, () -> component.setVisibility(Visibility.Network));
        assertThrows(IllegalArgumentException.class,
                () -> api.newNode(new TestHost("d"), Visibility.None).withComponent("d", Visibility.Network).create());
    }

    @Test
    void visibilityDecidesWhoCanSeeTheComponent() {
        TestHost hub = TestHost.withNode("hub", Visibility.Network);
        TestHost far = TestHost.withNode("far", Visibility.Network);
        Component card = component(new TestHost("card"), Visibility.Network, "card", Visibility.Neighbors);
        api.joinNewNetwork(hub.node);
        hub.node.connect(card);
        hub.node.connect(far.node);

        assertTrue(card.canBeSeenFrom(hub.node));
        assertFalse(card.canBeSeenFrom(far.node));
        assertTrue(card.canBeReachedFrom(far.node), "reachability is independent of visibility");

        card.setVisibility(Visibility.None);
        assertFalse(card.canBeSeenFrom(hub.node));

        card.setVisibility(Visibility.Network);
        assertTrue(card.canBeSeenFrom(far.node));
    }

    @Test
    void sendToVisibleOnlyReachesVisibleComponents() {
        TestHost source = TestHost.withNode("src", Visibility.Network);
        TestHost hidden = new TestHost("hidden");
        component(hidden, Visibility.Network, "hidden", Visibility.None);
        TestHost shown = new TestHost("shown");
        component(shown, Visibility.Network, "shown", Visibility.Network);
        TestHost plain = TestHost.withNode("plain", Visibility.Network);
        api.joinNewNetwork(source.node);
        source.node.connect(hidden.node);
        source.node.connect(shown.node);
        source.node.connect(plain.node);

        source.node.sendToVisible("hello");

        assertTrue(shown.messages.contains("hello"));
        assertFalse(hidden.messages.contains("hello"));
        assertFalse(plain.messages.contains("hello"), "plain nodes are not components");
    }

    @Test
    void visibilityChangesNotifyTrackingHosts() {
        Tracker machine = new Tracker("machine");
        machine.node = api.newNode(machine, Visibility.Network).create();
        TestHost cable = TestHost.withNode("cable", Visibility.Network);
        Component card = component(new TestHost("card"), Visibility.Network, "card", Visibility.None);
        api.joinNewNetwork(machine.node);
        machine.node.connect(cable.node);
        cable.node.connect(card);

        card.setVisibility(Visibility.Network);
        assertEquals(List.of("card"), machine.added);

        card.setVisibility(Visibility.Neighbors);
        assertEquals(List.of("card"), machine.removed, "machine is not a neighbor of the card");

        machine.removed.clear();
        card.setVisibility(Visibility.None);
        assertTrue(machine.removed.isEmpty(), "only neighbors are told when hiding a Neighbors component");
    }

    @Test
    void visibilityIsPersisted() {
        Component card = component(new TestHost("card"), Visibility.Network, "card", Visibility.Network);
        card.setVisibility(Visibility.Neighbors);
        CompoundTag tag = new CompoundTag();
        card.save(tag);

        Component restored = component(new TestHost("restored"), Visibility.Network, "card", Visibility.None);
        restored.load(tag);

        assertEquals(Visibility.Neighbors, restored.visibility());
    }
}
