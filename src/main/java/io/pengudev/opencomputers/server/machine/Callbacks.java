package io.pengudev.opencomputers.server.machine;

import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.driver.MethodWhitelist;
import io.pengudev.opencomputers.api.driver.NamedBlock;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.FilteredEnvironment;
import io.pengudev.opencomputers.api.network.ManagedPeripheral;
import io.pengudev.opencomputers.server.driver.CompoundBlockEnvironment;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * Discovers the methods a component exposes to computers: every public {@code Object[] m(Context, Arguments)}
 * method annotated with {@link Callback}, plus the dynamic methods of a {@link ManagedPeripheral}.
 * <p>
 * Results are cached per class, except for hosts whose method set can differ per instance (peripherals and
 * filtered environments).
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class Callbacks {

    private static final MethodType CALL_TYPE = MethodType.methodType(Object[].class, Object.class, Context.class,
            Arguments.class);

    private static final Map<Class<?>, Map<String, CallbackHandle>> CACHE = new ConcurrentHashMap<>();

    /** All callbacks of the specified host, keyed by the name they are exposed under. */
    public static Map<String, CallbackHandle> of(Object host) {
        if (host instanceof CompoundBlockEnvironment compound) {
            return analyze(compound.environments());
        }
        if (host instanceof ManagedPeripheral || host instanceof FilteredEnvironment) {
            return analyze(List.of(host));
        }
        return CACHE.computeIfAbsent(host.getClass(), c -> analyze(List.of(host)));
    }

    /**
     * The object a callback of the host has to be invoked on. That's the host itself, except for compound block
     * environments, where it's the wrapped environment declaring the method. Null if there is none.
     */
    public static @Nullable Object targetFor(Object host, CallbackHandle callback) {
        if (!(host instanceof CompoundBlockEnvironment compound)) {
            return host;
        }
        for (Object environment : compound.environments()) {
            if (callback instanceof ComponentCallback component &&
                    component.method().getDeclaringClass().isInstance(environment)) {
                return environment;
            }
            if (callback instanceof PeripheralCallback peripheral && environment instanceof ManagedPeripheral managed &&
                    managed.methods() != null && List.of(managed.methods()).contains(peripheral.name)) {
                return environment;
            }
        }
        return null;
    }

    /**
     * Callbacks declared on the specified class, without any instance specific information. Used for
     * documentation, e.g. listing the methods of an environment class without an instance at hand.
     */
    public static Map<String, CallbackHandle> fromClass(Class<?> environment) {
        Map<String, CallbackHandle> callbacks = new LinkedHashMap<>();
        staticAnalyze(environment, name -> !callbacks.containsKey(name), callbacks);
        return Collections.unmodifiableMap(callbacks);
    }

    /**
     * Clears the cache. Done when the server stops, so config changes influencing which callbacks are enabled
     * get picked up.
     */
    public static void clear() {
        CACHE.clear();
    }

    /**
     * Collects the callbacks of a list of environments that act as one component (a single environment, or the
     * environments of a compound block driver). Environments with a higher {@link NamedBlock#priority()} win
     * when names collide, and the method whitelists of all environments are intersected.
     */
    static Map<String, CallbackHandle> analyze(List<?> environments) {
        Map<String, CallbackHandle> callbacks = new LinkedHashMap<>();

        Set<String> whitelist = null;
        for (Object environment : environments) {
            if (environment instanceof MethodWhitelist list) {
                String[] names = list.whitelistedMethods();
                Set<String> set = names == null ? Set.of() : Set.of(names);
                if (whitelist == null) {
                    whitelist = new HashSet<>(set);
                } else {
                    whitelist.retainAll(set);
                }
            }
        }
        Set<String> finalWhitelist = whitelist == null ? Set.of() : whitelist;
        Predicate<String> shouldAdd = name -> !callbacks.containsKey(name) &&
                (finalWhitelist.isEmpty() || finalWhitelist.contains(name));

        List<?> sorted = environments.stream()
                .sorted(Comparator.comparingInt(env -> env instanceof NamedBlock named ? -named.priority() : 0))
                .toList();
        for (Object environment : sorted) {
            Predicate<String> filter = environment instanceof FilteredEnvironment filtered ?
                    shouldAdd.and(filtered::isCallbackEnabled) : shouldAdd;
            if (environment instanceof ManagedPeripheral peripheral) {
                String[] methods = peripheral.methods();
                if (methods != null) {
                    for (String name : methods) {
                        if (filter.test(name)) {
                            callbacks.put(name, new PeripheralCallback(name));
                        }
                    }
                }
            }
            staticAnalyze(environment.getClass(), filter, callbacks);
        }

        return Collections.unmodifiableMap(callbacks);
    }

    /**
     * The callbacks of the class and its superclasses, then of the interfaces they implement.
     * Those of subclasses come first.
     */
    private static void staticAnalyze(Class<?> seed, Predicate<String> shouldAdd,
                                      Map<String, CallbackHandle> callbacks) {
        java.util.List<Class<?>> types = new java.util.ArrayList<>();
        for (Class<?> c = seed; c != null && c != Object.class; c = c.getSuperclass()) {
            types.add(c);
        }
        java.util.Set<Class<?>> interfaces = new java.util.LinkedHashSet<>();
        for (int i = 0, n = types.size(); i < n; i++) {
            collectInterfaces(types.get(i), interfaces);
        }
        types.addAll(interfaces);
        for (Class<?> c : types) {
            for (Method m : c.getDeclaredMethods()) {
                Callback annotation = m.getAnnotation(Callback.class);
                if (annotation == null) {
                    continue;
                }
                String where = m.getDeclaringClass().getName() + "." + m.getName();
                Class<?>[] params = m.getParameterTypes();
                if (params.length != 2 || params[0] != Context.class || params[1] != Arguments.class) {
                    OpenComputers.log().error(
                            "Invalid use of Callback annotation on {}: invalid argument types or count.",
                            where);
                } else if (m.getReturnType() != Object[].class) {
                    OpenComputers.log().error("Invalid use of Callback annotation on {}: invalid return type.", where);
                } else if (!Modifier.isPublic(m.getModifiers())) {
                    OpenComputers.log().error("Invalid use of Callback annotation on {}: method must be public.",
                            where);
                } else if (Modifier.isStatic(m.getModifiers())) {
                    OpenComputers.log().error("Invalid use of Callback annotation on {}: method must not be static.",
                            where);
                } else {
                    String name = annotation.value() != null && !annotation.value().isBlank() ? annotation.value() :
                            m.getName();
                    if (shouldAdd.test(name)) {
                        try {
                            callbacks.putIfAbsent(name, new ComponentCallback(m, annotation));
                        } catch (IllegalAccessException e) {
                            OpenComputers.log().error("Callback {} is not accessible.", where, e);
                        }
                    }
                }
            }
        }
    }

    private static void collectInterfaces(Class<?> type, java.util.Set<Class<?>> into) {
        for (Class<?> i : type.getInterfaces()) {
            if (into.add(i)) {
                collectInterfaces(i, into);
            }
        }
    }

    // ----------------------------------------------------------------------- //

    /** A method callable on a component. */
    public abstract static class CallbackHandle {

        private final Callback annotation;

        protected CallbackHandle(Callback annotation) {
            this.annotation = annotation;
        }

        public Callback annotation() {
            return annotation;
        }

        public abstract Object[] apply(Object instance, Context context, Arguments args) throws Exception;
    }

    /** A {@link Callback} annotated Java method, invoked through a method handle. */
    public static final class ComponentCallback extends CallbackHandle {

        private final Method method;
        private final MethodHandle handle;

        ComponentCallback(Method method, Callback annotation) throws IllegalAccessException {
            super(annotation);
            this.method = method;
            // The method is public, but its class may not be (e.g. a private nested environment).
            method.setAccessible(true);
            this.handle = MethodHandles.lookup().unreflect(method).asType(CALL_TYPE);
        }

        /** The Java method backing this callback. */
        public Method method() {
            return method;
        }

        @Override
        public Object[] apply(Object instance, Context context, Arguments args) throws Exception {
            try {
                return (Object[]) handle.invokeExact(instance, context, args);
            } catch (Exception | Error e) {
                throw e;
            } catch (Throwable t) {
                throw new RuntimeException(t);
            }
        }
    }

    /** A method of a {@link ManagedPeripheral}. */
    public static final class PeripheralCallback extends CallbackHandle {

        private final String name;

        PeripheralCallback(String name) {
            super(new PeripheralAnnotation(name));
            this.name = name;
        }

        @Override
        public Object[] apply(Object instance, Context context, Arguments args) throws Exception {
            if (instance instanceof ManagedPeripheral peripheral) {
                return peripheral.invoke(name, context, args);
            }
            throw new NoSuchMethodException(name);
        }
    }
}
