package io.pengudev.opencomputers.server.machine;

import io.pengudev.opencomputers.api.driver.MethodWhitelist;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.FilteredEnvironment;
import io.pengudev.opencomputers.api.network.ManagedPeripheral;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class CallbacksTest {

    public static class Base {

        @Callback(doc = "base")
        public Object[] inherited(Context context, Arguments args) {
            return new Object[] { "base" };
        }

        @Callback
        public Object[] overridden(Context context, Arguments args) {
            return new Object[] { "base" };
        }
    }

    public static class Derived extends Base {

        @Override
        @Callback(doc = "derived")
        public Object[] overridden(Context context, Arguments args) {
            return new Object[] { "derived" };
        }

        @Callback(value = "custom", direct = true, limit = 5)
        public Object[] named(Context context, Arguments args) {
            return new Object[] { "custom" };
        }

        // Invalid declarations, all of which must be skipped.
        @Callback
        public Object[] noContext(Arguments args) {
            return null;
        }

        @Callback
        public String wrongReturn(Context context, Arguments args) {
            return null;
        }

        @Callback
        Object[] notPublic(Context context, Arguments args) {
            return null;
        }

        @Callback
        public static Object[] isStatic(Context context, Arguments args) {
            return null;
        }

        public Object[] notAnnotated(Context context, Arguments args) {
            return null;
        }
    }

    public static class Peripheral implements ManagedPeripheral {

        @Override
        public String[] methods() {
            return new String[] { "dynamic" };
        }

        @Override
        public Object[] invoke(String method, Context context, Arguments args) {
            return new Object[] { "invoked " + method };
        }

        @Callback
        public Object[] annotated(Context context, Arguments args) {
            return new Object[] { "annotated" };
        }
    }

    public static class Whitelisted extends Derived implements MethodWhitelist {

        @Override
        public String[] whitelistedMethods() {
            return new String[] { "custom" };
        }
    }

    public static class Filtered extends Derived implements FilteredEnvironment {

        boolean allowCustom = false;

        @Override
        public boolean isCallbackEnabled(String name) {
            return allowCustom || !name.equals("custom");
        }
    }

    /** A group of callbacks, like the original's Scala traits. */
    public interface Trait {

        @Callback(doc = "trait")
        default Object[] fromTrait(Context context, Arguments args) {
            return new Object[] { "trait" };
        }

        @Callback(doc = "trait")
        default Object[] shadowed(Context context, Arguments args) {
            return new Object[] { "trait" };
        }
    }

    public static class WithTrait extends Base implements Trait {

        @Override
        @Callback(doc = "class")
        public Object[] shadowed(Context context, Arguments args) {
            return new Object[] { "class" };
        }
    }

    @Test
    void findsCallbacksOfInterfaces() throws Exception {
        WithTrait host = new WithTrait();
        var callbacks = Callbacks.of(host);

        assertEquals(Set.of("inherited", "overridden", "fromTrait", "shadowed"), callbacks.keySet());
        assertEquals("trait", callbacks.get("fromTrait").apply(host, null, new ArgumentsImpl())[0]);
    }

    @Test
    void classDeclarationWinsOverInterface() throws Exception {
        WithTrait host = new WithTrait();
        var callbacks = Callbacks.of(host);

        assertEquals("class", callbacks.get("shadowed").annotation().doc());
        assertEquals("class", callbacks.get("shadowed").apply(host, null, new ArgumentsImpl())[0]);
    }

    @Test
    void findsValidCallbacksIncludingInherited() {
        var callbacks = Callbacks.of(new Derived());

        assertEquals(Set.of("inherited", "overridden", "custom"), callbacks.keySet());
    }

    @Test
    void subclassDeclarationWins() throws Exception {
        var callbacks = Callbacks.of(new Derived());

        assertEquals("derived", callbacks.get("overridden").annotation().doc());
        assertEquals("derived", callbacks.get("overridden").apply(new Derived(), null, new ArgumentsImpl())[0]);
    }

    @Test
    void annotationValuesAreExposed() {
        Callback annotation = Callbacks.of(new Derived()).get("custom").annotation();

        assertTrue(annotation.direct());
        assertEquals(5, annotation.limit());
    }

    @Test
    void peripheralMethodsAreIncluded() throws Exception {
        Peripheral peripheral = new Peripheral();
        var callbacks = Callbacks.of(peripheral);

        assertEquals(Set.of("dynamic", "annotated"), callbacks.keySet());
        assertEquals("invoked dynamic", callbacks.get("dynamic").apply(peripheral, null, new ArgumentsImpl())[0]);
        assertTrue(callbacks.get("dynamic").annotation().direct());
    }

    @Test
    void whitelistRestrictsCallbacks() {
        assertEquals(Set.of("custom"), Callbacks.of(new Whitelisted()).keySet());
    }

    @Test
    void filterIsEvaluatedPerInstance() {
        Filtered blocked = new Filtered();
        Filtered allowed = new Filtered();
        allowed.allowCustom = true;

        assertFalse(Callbacks.of(blocked).containsKey("custom"));
        assertTrue(Callbacks.of(allowed).containsKey("custom"));
    }

    @Test
    void fromClassAnalyzesWithoutInstance() {
        assertEquals(Set.of("inherited", "overridden", "custom"), Callbacks.fromClass(Derived.class).keySet());
    }

    @Test
    void exceptionsFromCallbacksPropagateUnwrapped() {
        Object host = new Object() {

            @Callback
            public Object[] fail(Context context, Arguments args) {
                throw new IllegalStateException("expected by test");
            }
        };
        var callback = Callbacks.of(host).get("fail");

        assertThrows(IllegalStateException.class, () -> callback.apply(host, null, new ArgumentsImpl()));
    }
}
