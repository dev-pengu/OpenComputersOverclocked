package io.pengudev.opencomputers.server.driver;

import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.driver.ContainerProvider;
import io.pengudev.opencomputers.api.driver.Converter;
import io.pengudev.opencomputers.api.driver.EnvironmentProvider;
import io.pengudev.opencomputers.api.driver.Item;
import io.pengudev.opencomputers.api.driver.SidedBlock;
import io.pengudev.opencomputers.api.driver.item.HostAware;
import io.pengudev.opencomputers.api.machine.Value;
import io.pengudev.opencomputers.api.module.DriverAPI;
import io.pengudev.opencomputers.api.network.EnvironmentHost;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Keeps track of registered drivers, converters and providers. Everything must be registered while the game
 * loads; the registry is {@link #lock() locked} once loading completes.
 * <p>
 * Also converts values passed from Java to computers (callback results, signal arguments) into types
 * architectures understand, using the registered {@link Converter}s for anything else.
 */
public final class DriverRegistry implements DriverAPI {

    public static final DriverRegistry INSTANCE = new DriverRegistry();

    private final List<SidedBlock> blocks = new CopyOnWriteArrayList<>();
    private final List<Item> items = new CopyOnWriteArrayList<>();
    private final List<Converter> converters = new CopyOnWriteArrayList<>();
    private final List<EnvironmentProvider> environmentProviders = new CopyOnWriteArrayList<>();
    private final List<ContainerProvider> containerProviders = new CopyOnWriteArrayList<>();
    /** Items that don't work in some kinds of hosts, even if their drivers would accept them. */
    private final Map<Class<? extends EnvironmentHost>, Set<net.minecraft.world.item.Item>> hostBlacklist = new java.util.concurrent.ConcurrentHashMap<>();

    private volatile boolean locked;

    // Package-private for tests, which need fresh instances.
    DriverRegistry() {}

    /** Prevents further registrations. Called when the game finished loading. */
    public void lock() {
        locked = true;
    }

    private void checkUnlocked(String what) {
        if (locked) {
            throw new IllegalStateException("Please register all " + what + " while the game is loading.");
        }
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void add(SidedBlock driver) {
        checkUnlocked("drivers");
        if (!blocks.contains(driver)) {
            OpenComputers.log().debug("Registering block driver {}.", driver.getClass().getName());
            blocks.add(driver);
        }
    }

    @Override
    public void add(Item driver) {
        checkUnlocked("drivers");
        if (!items.contains(driver)) {
            OpenComputers.log().debug("Registering item driver {}.", driver.getClass().getName());
            items.add(driver);
        }
    }

    @Override
    public void add(Converter converter) {
        checkUnlocked("converters");
        if (!converters.contains(converter)) {
            OpenComputers.log().debug("Registering converter {}.", converter.getClass().getName());
            converters.add(converter);
        }
    }

    @Override
    public void add(EnvironmentProvider provider) {
        checkUnlocked("environment providers");
        if (!environmentProviders.contains(provider)) {
            OpenComputers.log().debug("Registering environment provider {}.", provider.getClass().getName());
            environmentProviders.add(provider);
        }
    }

    @Override
    public void add(ContainerProvider provider) {
        checkUnlocked("container providers");
        if (!containerProviders.contains(provider)) {
            OpenComputers.log().debug("Registering container provider {}.", provider.getClass().getName());
            containerProviders.add(provider);
        }
    }

    // ----------------------------------------------------------------------- //

    /**
     * A driver combining all block drivers that work with the block at the position, or null if there are none.
     */
    @Override
    public @Nullable SidedBlock driverFor(Level level, BlockPos pos, Direction side) {
        List<SidedBlock> matching = new ArrayList<>();
        for (SidedBlock driver : blocks) {
            if (driver.worksWith(level, pos, side)) {
                matching.add(driver);
            }
        }
        return matching.isEmpty() ? null : new CompoundBlockDriver(matching);
    }

    /** Keeps the items from working in hosts of the type (and its subtypes), like the original's IMC blacklist. */
    public void blacklistHost(Class<? extends EnvironmentHost> host, net.minecraft.world.level.ItemLike... items) {
        Set<net.minecraft.world.item.Item> blacklist = hostBlacklist.computeIfAbsent(host,
                key -> java.util.concurrent.ConcurrentHashMap.newKeySet());
        for (net.minecraft.world.level.ItemLike item : items) {
            blacklist.add(item.asItem());
        }
    }

    private boolean isBlacklisted(ItemStack stack, Class<? extends EnvironmentHost> host) {
        for (Map.Entry<Class<? extends EnvironmentHost>, Set<net.minecraft.world.item.Item>> entry : hostBlacklist
                .entrySet()) {
            if (entry.getKey().isAssignableFrom(host) && entry.getValue().contains(stack.getItem())) {
                return true;
            }
        }
        return false;
    }

    /**
     * The driver for the item in the specified host. If any {@link HostAware} driver works with the item, only
     * those are considered, and the first that accepts the host wins.
     */
    @Override
    public @Nullable Item driverFor(ItemStack stack, Class<? extends EnvironmentHost> host) {
        if (stack == null || stack.isEmpty() || isBlacklisted(stack, host)) {
            return null;
        }
        boolean anyHostAware = false;
        for (Item driver : items) {
            if (driver instanceof HostAware hostAware && driver.worksWith(stack)) {
                anyHostAware = true;
                if (hostAware.worksWith(stack, host)) {
                    return driver;
                }
            }
        }
        return anyHostAware ? null : driverFor(stack);
    }

    @Override
    public @Nullable Item driverFor(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        for (Item driver : items) {
            if (driver.worksWith(stack)) {
                return driver;
            }
        }
        return null;
    }

    @Override
    public Set<Class<?>> environmentsFor(ItemStack stack) {
        Set<Class<?>> result = new LinkedHashSet<>();
        for (EnvironmentProvider provider : environmentProviders) {
            Class<?> environment = provider.getEnvironment(stack);
            if (environment != null) {
                result.add(environment);
            }
        }
        return result;
    }

    @Override
    public @Nullable Container inventoryFor(ItemStack stack, Player player) {
        for (ContainerProvider provider : containerProviders) {
            if (provider.worksWith(stack, player)) {
                return provider.getContainer(stack, player);
            }
        }
        return null;
    }

    @Override
    public Collection<Item> itemDrivers() {
        return Collections.unmodifiableList(items);
    }

    public Collection<SidedBlock> blockDrivers() {
        return Collections.unmodifiableList(blocks);
    }

    // ----------------------------------------------------------------------- //
    // Value conversion

    /**
     * Converts values for passing them to a computer: primitives, strings, primitive arrays and {@link Value}s
     * are kept; other arrays, collections and maps are converted recursively (to {@code Object[]} and
     * {@code Map}); anything else is passed to the registered converters, falling back to its string
     * representation if none produced anything.
     */
    public @Nullable Object[] convert(@Nullable Object[] values) {
        if (values == null) {
            return null;
        }
        IdentityHashMap<Object, Object> memo = new IdentityHashMap<>();
        Object[] result = new Object[values.length];
        for (int i = 0; i < values.length; i++) {
            result[i] = convertRecursively(values[i], memo, false);
        }
        return result;
    }

    /** Converts a single value; see {@link #convert(Object[])}. */
    public @Nullable Object convert(@Nullable Object value) {
        return convertRecursively(value, new IdentityHashMap<>(), false);
    }

    private @Nullable Object convertRecursively(@Nullable Object value, IdentityHashMap<Object, Object> memo,
                                                boolean force) {
        if (value == null) {
            return null;
        }
        if (!force && memo.containsKey(value)) {
            return memo.get(value);
        }
        if (value instanceof Boolean || value instanceof Byte || value instanceof Character ||
                value instanceof Short || value instanceof Integer || value instanceof Long ||
                value instanceof Float || value instanceof Double || value instanceof String) {
            return value;
        }
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        if (isPassThroughArray(value) || value instanceof Value) {
            return value;
        }
        if (value instanceof Object[] array) {
            return convertList(value, Arrays.asList(array), memo);
        }
        if (value instanceof Map<?, ?> map) {
            return convertMap(value, map, memo);
        }
        if (value instanceof Iterable<?> iterable) {
            return convertList(value, iterable, memo);
        }
        return convertWithConverters(value, memo);
    }

    private static boolean isPassThroughArray(Object value) {
        return value instanceof boolean[] || value instanceof byte[] || value instanceof char[] ||
                value instanceof short[] || value instanceof int[] || value instanceof long[] ||
                value instanceof float[] || value instanceof double[] || value instanceof String[] ||
                value instanceof Boolean[] || value instanceof Byte[] || value instanceof Character[] ||
                value instanceof Short[] || value instanceof Integer[] || value instanceof Long[] ||
                value instanceof Float[] || value instanceof Double[];
    }

    private Object convertWithConverters(Object value, IdentityHashMap<Object, Object> memo) {
        Map<Object, Object> converted = new HashMap<>();
        // Register before converting the result, so values referring back to this one terminate.
        memo.put(value, converted);
        for (Converter converter : converters) {
            try {
                Map<Object, Object> result = converter.convert(value);
                if (result != null) {
                    converted.putAll(result);
                }
            } catch (Throwable t) {
                OpenComputers.log().warn("Type converter {} threw an exception.", converter.getClass().getName(), t);
            }
        }
        if (converted.isEmpty()) {
            String string = value.toString();
            memo.put(value, string);
            return string;
        }
        // Convert the contents in place, so references to `converted` made while doing so stay valid.
        memo.put(converted, converted);
        convertRecursively(converted, memo, true);
        memo.remove(converted);
        if (converted.size() == 1 && converted.containsKey("oc:flatten")) {
            Object flattened = converted.get("oc:flatten");
            memo.put(value, flattened);
            return flattened;
        }
        return converted;
    }

    private Object[] convertList(Object source, Iterable<?> values, IdentityHashMap<Object, Object> memo) {
        List<Object> converted = new ArrayList<>();
        // Cyclic references resolve to the list being built; it's turned into an array once complete.
        memo.put(source, converted);
        for (Object value : values) {
            converted.add(convertRecursively(value, memo, false));
        }
        Object[] array = converted.toArray();
        memo.put(source, array);
        // Replace self references (which point to the list) with the final array.
        for (int i = 0; i < array.length; i++) {
            if (array[i] == converted) {
                array[i] = array;
            }
        }
        return array;
    }

    @SuppressWarnings("unchecked")
    private Map<Object, Object> convertMap(Object source, Map<?, ?> map, IdentityHashMap<Object, Object> memo) {
        Map<Object, Object> converted;
        Object existing = memo.get(source);
        if (existing instanceof Map<?, ?> reuse) {
            // Converting a converter's output in place; see convertWithConverters.
            converted = (Map<Object, Object>) reuse;
        } else {
            converted = new HashMap<>();
            memo.put(source, converted);
        }
        // Copy first: when converting in place, `map` and `converted` are the same instance.
        List<Map.Entry<?, ?>> entries = new ArrayList<>(map.entrySet());
        if (converted == map) {
            converted.clear();
        }
        for (Map.Entry<?, ?> entry : entries) {
            if (entry.getKey() != null && entry.getValue() != null) {
                converted.put(convertRecursively(entry.getKey(), memo, false),
                        convertRecursively(entry.getValue(), memo, false));
            }
        }
        return converted;
    }
}
