package io.pengudev.opencomputers.common.inventory;

import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.LifecycleAware;
import io.pengudev.opencomputers.api.LifecycleAware.LifecycleState;
import io.pengudev.opencomputers.api.driver.Item;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.server.driver.DriverRegistry;

import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * The components of items installed in something that isn't a block, like a server in a rack: their environments,
 * created by their drivers, connected to the host's node, updated, and saved to their items. Like the component
 * inventory of block entities. Server side only.
 */
public final class ItemComponents {

    private final EnvironmentHost host;
    private final Class<? extends EnvironmentHost> hostClass;
    private final Supplier<@Nullable Node> node;
    private final NonNullList<ItemStack> items;
    private final ManagedEnvironment[] components;
    private final List<ManagedEnvironment> updating = new ArrayList<>();

    /**
     * @param hostClass the class drivers see as the host, for host aware drivers
     * @param node      the node components connect to
     */
    public ItemComponents(EnvironmentHost host, Class<? extends EnvironmentHost> hostClass,
                          Supplier<@Nullable Node> node, int size) {
        this.host = host;
        this.hostClass = hostClass;
        this.node = node;
        items = NonNullList.withSize(size, ItemStack.EMPTY);
        components = new ManagedEnvironment[size];
    }

    public NonNullList<ItemStack> items() {
        return items;
    }

    public @Nullable ManagedEnvironment component(int slot) {
        return slot >= 0 && slot < components.length ? components[slot] : null;
    }

    public List<ManagedEnvironment> components() {
        List<ManagedEnvironment> result = new ArrayList<>();
        for (ManagedEnvironment component : components) {
            if (component != null) {
                result.add(component);
            }
        }
        return result;
    }

    public int componentSlot(String address) {
        for (int i = 0; i < components.length; i++) {
            ManagedEnvironment component = components[i];
            if (component != null && component.node() != null && address.equals(component.node().address())) {
                return i;
            }
        }
        return -1;
    }

    public @Nullable Item driverFor(ItemStack stack) {
        return DriverRegistry.INSTANCE.installedDriverFor(stack, hostClass);
    }

    public void connect() {
        for (int i = 0; i < items.size(); i++) {
            if (!items.get(i).isEmpty() && components[i] == null) {
                components[i] = create(items.get(i));
            }
            if (components[i] != null) {
                connect(components[i]);
            }
        }
    }

    public void disconnect() {
        for (ManagedEnvironment component : components) {
            if (component != null && component.node() != null) {
                lifecycle(component, LifecycleState.Disposing);
                component.node().remove();
                lifecycle(component, LifecycleState.Disposed);
            }
        }
    }

    public void update() {
        // By index: components may remove themselves or others while updating.
        for (int i = 0; i < updating.size(); i++) {
            updating.get(i).update();
        }
    }

    public @Nullable ManagedEnvironment added(int slot, ItemStack stack) {
        items.set(slot, stack);
        ManagedEnvironment component = create(stack);
        components[slot] = component;
        if (component != null) {
            connect(component);
            save(component, stack);
        }
        return component;
    }

    public void removed(int slot, ItemStack stack) {
        items.set(slot, ItemStack.EMPTY);
        ManagedEnvironment component = components[slot];
        components[slot] = null;
        if (component != null) {
            updating.remove(component);
            lifecycle(component, LifecycleState.Disposing);
            if (component.node() != null) {
                component.node().remove();
            }
            save(component, stack);
            lifecycle(component, LifecycleState.Disposed);
        }
    }

    public void saveAll() {
        for (int i = 0; i < items.size(); i++) {
            if (components[i] != null && !items.get(i).isEmpty()) {
                save(components[i], items.get(i));
            }
        }
    }

    private @Nullable ManagedEnvironment create(ItemStack stack) {
        Item driver = driverFor(stack);
        ManagedEnvironment component = driver == null ? null : driver.createEnvironment(stack, host);
        if (component == null) {
            return null;
        }
        lifecycle(component, LifecycleState.Constructing);
        try {
            component.load(driver.dataTag(stack));
        } catch (RuntimeException e) {
            OpenComputers.log().warn("An item component of type '{}' threw an error while loading.",
                    component.getClass().getName(), e);
        }
        if (component.canUpdate()) {
            updating.add(component);
        }
        return component;
    }

    private void connect(ManagedEnvironment component) {
        Node node = this.node.get();
        if (node == null || node.network() == null || component.node() == null ||
                component.node().network() == node.network()) {
            return;
        }
        lifecycle(component, LifecycleState.Initializing);
        node.connect(component.node());
        lifecycle(component, LifecycleState.Initialized);
    }

    private void save(ManagedEnvironment component, ItemStack stack) {
        Item driver = driverFor(stack);
        if (driver == null) {
            return;
        }
        try {
            CompoundTag tag = driver.getOrCreateDataTag(stack);
            for (String key : List.copyOf(tag.getAllKeys())) {
                tag.remove(key);
            }
            component.save(tag);
        } catch (RuntimeException e) {
            OpenComputers.log().warn("An item component of type '{}' threw an error while saving.",
                    component.getClass().getName(), e);
        }
    }

    private static void lifecycle(Object component, LifecycleState state) {
        if (component instanceof LifecycleAware aware) {
            aware.onLifecycleStateChange(state);
        }
    }
}
