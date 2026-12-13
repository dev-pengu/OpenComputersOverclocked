package io.pengudev.opencomputers.common.blockentity;

import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.LifecycleAware;
import io.pengudev.opencomputers.api.LifecycleAware.LifecycleState;
import io.pengudev.opencomputers.api.driver.Item;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.prefab.BlockEntityEnvironment;
import io.pengudev.opencomputers.server.driver.DriverRegistry;
import io.pengudev.opencomputers.util.Reach;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public abstract class ComponentInventoryBlockEntity extends BlockEntityEnvironment implements Container,
                                                    EnvironmentHost {

    private final NonNullList<ItemStack> items;
    private final ManagedEnvironment[] components;
    private final List<ManagedEnvironment> updatingComponents = new ArrayList<>();
    private final ChangeTracker changes = new ChangeTracker(this);

    protected ComponentInventoryBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int size) {
        super(type, pos, state);
        this.items = NonNullList.withSize(size, ItemStack.EMPTY);
        this.components = new ManagedEnvironment[size];
    }

    private boolean isServer() {
        return level != null && !level.isClientSide();
    }

    /** The component in the slot, if any. */
    public @Nullable ManagedEnvironment component(int slot) {
        return slot >= 0 && slot < components.length ? components[slot] : null;
    }

    /** The slot of the component with the address, or -1. */
    public int componentSlot(String address) {
        for (int slot = 0; slot < components.length; slot++) {
            ManagedEnvironment component = components[slot];
            if (component != null && component.node() != null && address.equals(component.node().address())) {
                return slot;
            }
        }
        return -1;
    }

    /** The driver for the stack in this host, or null. */
    protected @Nullable Item driverFor(ItemStack stack) {
        return DriverRegistry.INSTANCE.driverFor(stack, getClass());
    }

    /** The driver for the stack already in this host, which host blacklists don't apply to. */
    private @Nullable Item installedDriverFor(ItemStack stack) {
        return DriverRegistry.INSTANCE.installedDriverFor(stack, getClass());
    }

    /** Whether the stack in the slot provides a component (as opposed to e.g. memory, which only has data). */
    protected boolean isComponentSlot(int slot, ItemStack stack) {
        return true;
    }

    // ----------------------------------------------------------------------- //

    /** Updates components that want to be updated. Call this from the server tick. */
    protected void updateComponents() {
        // By index: components may remove themselves or others while updating.
        for (int i = 0; i < updatingComponents.size(); i++) {
            updatingComponents.get(i).update();
        }
    }

    /** Creates the environments of all items that don't have one yet, and connects them to our node. */
    protected void connectComponents() {
        if (!isServer() || !canConnectComponents()) {
            return;
        }
        for (int slot = 0; slot < items.size(); slot++) {
            ItemStack stack = items.get(slot);
            if (!stack.isEmpty() && components[slot] == null && isComponentSlot(slot, stack)) {
                components[slot] = createComponent(stack);
            }
        }
        for (ManagedEnvironment component : components) {
            if (component != null) {
                connectComponent(component);
            }
        }
    }

    private @Nullable ManagedEnvironment createComponent(ItemStack stack) {
        Item driver = installedDriverFor(stack);
        if (driver == null) {
            return null;
        }
        ManagedEnvironment component = driver.createEnvironment(stack, this);
        if (component == null) {
            return null;
        }
        applyLifecycleState(component, LifecycleState.Constructing);
        try {
            component.load(driver.dataTag(stack));
        } catch (RuntimeException e) {
            OpenComputers.log().warn("An item component of type '{}' (provided by driver '{}') threw an error " +
                    "while loading.", component.getClass().getName(), driver.getClass().getName(), e);
        }
        if (component.canUpdate()) {
            updatingComponents.add(component);
        }
        return component;
    }

    private void connectComponent(ManagedEnvironment component) {
        if (component.node() == null || !canConnectComponents()) {
            return;
        }
        Node node = node();
        if (node != null && component.node().network() == node.network() && node.network() != null) {
            return;
        }
        applyLifecycleState(component, LifecycleState.Initializing);
        connectItemNode(component.node());
        applyLifecycleState(component, LifecycleState.Initialized);
    }

    /** Whether components can be connected now; by default, once our node exists. */
    protected boolean canConnectComponents() {
        return node() != null;
    }

    /** Connects a component's node; by default to our node. Hosts without one, like racks, wire them up. */
    protected void connectItemNode(Node node) {
        node().connect(node);
    }

    /** Removes the components' nodes, e.g. when our node leaves the network. */
    protected void disconnectComponents() {
        for (ManagedEnvironment component : components) {
            if (component != null && component.node() != null) {
                applyLifecycleState(component, LifecycleState.Disposing);
                component.node().remove();
                applyLifecycleState(component, LifecycleState.Disposed);
            }
        }
    }

    private static void applyLifecycleState(Object component, LifecycleState state) {
        if (component instanceof LifecycleAware lifecycle) {
            lifecycle.onLifecycleStateChange(state);
        }
    }

    /** Called after an item was put into the slot. Creates and connects its component. */
    protected void onItemAdded(int slot, ItemStack stack) {
        if (!isServer() || !isComponentSlot(slot, stack)) {
            return;
        }
        ManagedEnvironment component = createComponent(stack);
        components[slot] = component;
        if (component != null) {
            connectComponent(component);
            saveComponent(component, stack);
        }
    }

    /** Called after an item was taken from the slot. Removes its component and saves it to the item. */
    protected void onItemRemoved(int slot, ItemStack stack) {
        ManagedEnvironment component = components[slot];
        if (component == null) {
            return;
        }
        components[slot] = null;
        updatingComponents.remove(component);
        applyLifecycleState(component, LifecycleState.Disposing);
        if (component.node() != null) {
            component.node().remove();
        }
        saveComponent(component, stack);
        if (component.node() != null) {
            component.node().remove();
        }
        applyLifecycleState(component, LifecycleState.Disposed);
    }

    private void saveComponent(ManagedEnvironment component, ItemStack stack) {
        Item driver = installedDriverFor(stack);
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
            OpenComputers.log().warn("An item component of type '{}' (provided by driver '{}') threw an error " +
                    "while saving.", component.getClass().getName(), driver.getClass().getName(), e);
        }
    }

    public void saveAllComponents() {
        if (isServer()) {
            saveComponents();
        }
    }

    protected void saveComponents() {
        for (int slot = 0; slot < items.size(); slot++) {
            if (components[slot] != null && !items.get(slot).isEmpty()) {
                saveComponent(components[slot], items.get(slot));
            }
        }
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void onConnect(Node node) {
        super.onConnect(node);
        if (node == node()) {
            connectComponents();
        }
    }

    @Override
    public void onDisconnect(Node node) {
        super.onDisconnect(node);
        if (node == node()) {
            disconnectComponents();
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.replaceAll(stack -> ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (isServer()) {
            saveComponents();
        }
        ContainerHelper.saveAllItems(tag, items, true);
    }

    // ----------------------------------------------------------------------- //
    // EnvironmentHost

    @Override
    public Level level() {
        return level;
    }

    @Override
    public double xPosition() {
        return worldPosition.getX() + 0.5;
    }

    @Override
    public double yPosition() {
        return worldPosition.getY() + 0.5;
    }

    @Override
    public double zPosition() {
        return worldPosition.getZ() + 0.5;
    }

    @Override
    public void markDirty() {
        changes.markChanged();
    }

    @Override
    public void serverTick() {
        super.serverTick();
        changes.apply();
    }

    // ----------------------------------------------------------------------- //
    // Container

    @Override
    public int getContainerSize() {
        return items.size();
    }

    @Override
    public boolean isEmpty() {
        return items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot >= 0 && slot < items.size() ? items.get(slot) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack stack = getItem(slot);
        if (stack.isEmpty() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        // Components are single items, so taking anything takes the whole stack.
        return removeItemNoUpdate(slot);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack stack = getItem(slot);
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        items.set(slot, ItemStack.EMPTY);
        onItemRemoved(slot, stack);
        setChanged();
        return stack;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot < 0 || slot >= items.size()) {
            return;
        }
        ItemStack old = items.get(slot);
        boolean orphaned = old.isEmpty() && components[slot] != null;
        if (ItemStack.matches(old, stack) && !orphaned) {
            return;
        }
        if (!old.isEmpty() || orphaned) {
            items.set(slot, ItemStack.EMPTY);
            onItemRemoved(slot, old);
        }
        if (!stack.isEmpty() && stack.getCount() > getMaxStackSize()) {
            stack.setCount(getMaxStackSize());
        }
        items.set(slot, stack);
        if (!stack.isEmpty()) {
            onItemAdded(slot, stack);
        }
        setChanged();
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public boolean stillValid(Player player) {
        return level != null && level.getBlockEntity(worldPosition) == this && Reach.canReach(player, worldPosition);
    }

    @Override
    public void clearContent() {
        for (int slot = 0; slot < items.size(); slot++) {
            removeItemNoUpdate(slot);
        }
    }

    public NonNullList<ItemStack> items() {
        return items;
    }
}
