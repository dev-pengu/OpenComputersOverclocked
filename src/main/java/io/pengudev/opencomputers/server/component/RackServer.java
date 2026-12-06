package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.StateAware;
import io.pengudev.opencomputers.api.component.RackBusConnectable;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.internal.Server;
import io.pengudev.opencomputers.api.machine.Machine;
import io.pengudev.opencomputers.api.network.Analyzable;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.common.blockentity.RackBlockEntity;
import io.pengudev.opencomputers.common.inventory.InventorySlots;
import io.pengudev.opencomputers.common.inventory.ItemComponents;
import io.pengudev.opencomputers.common.inventory.ServerItemInventory;
import io.pengudev.opencomputers.common.item.ServerItem;
import io.pengudev.opencomputers.common.menu.ServerMenu;
import io.pengudev.opencomputers.common.redstone.RedstoneAware;
import io.pengudev.opencomputers.server.driver.item.DriverRedstoneCard;
import io.pengudev.opencomputers.server.machine.MachineAPIImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;

/**
 * A server in a rack: a computer, with the components installed in its item, like a case's. Its network cards can be
 * connected to the rack's sides as buses, see {@link RackBlockEntity}. Server side only.
 */
public class RackServer implements Server, RedstoneAware, Analyzable, DeviceInfo, Container {

    private static final String TAG_MACHINE = "machine";

    private final RackBlockEntity rack;
    private final int slot;
    private final int tier;
    private final Machine machine;
    private final ItemComponents slots;
    private final NonNullList<ItemStack> items;
    private final Map<String, String> deviceInfo;

    private boolean wasRunning;
    private boolean hadErrored;
    public volatile long lastFileSystemAccess;
    public volatile long lastNetworkActivity;

    public RackServer(RackBlockEntity rack, int slot, ItemStack stack) {
        this.rack = rack;
        this.slot = slot;
        this.tier = ServerItem.tier(stack);
        machine = MachineAPIImpl.INSTANCE.create(this);
        slots = new ItemComponents(this, Server.class, machine::node, InventorySlots.server(tier).size());
        items = slots.items();
        ServerItemInventory.load(stack, items);
        deviceInfo = Map.of(
                DeviceAttribute.Class, DeviceClass.System,
                DeviceAttribute.Description, "Server",
                DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                DeviceAttribute.Product, "Blader",
                DeviceAttribute.Capacity, String.valueOf(items.size()));
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return deviceInfo;
    }

    private ItemStack stack() {
        return rack.getItem(slot);
    }

    // ----------------------------------------------------------------------- //
    // Server

    @Override
    public RackBlockEntity rack() {
        return rack;
    }

    @Override
    public int slot() {
        return slot;
    }

    @Override
    public int tier() {
        return tier;
    }

    @Override
    public Machine machine() {
        return machine;
    }

    public boolean isCreative() {
        return tier == 3;
    }

    // ----------------------------------------------------------------------- //
    // ManagedEnvironment

    @Override
    public Node node() {
        return machine.node();
    }

    @Override
    public boolean canUpdate() {
        return true;
    }

    @Override
    public void update() {
        if (isCreative() && node() instanceof Connector connector) {
            connector.changeBuffer(Double.POSITIVE_INFINITY);
        }
        machine.update();
        boolean running = machine.isRunning();
        boolean errored = machine.lastError() != null;
        if (running != wasRunning || errored != hadErrored) {
            wasRunning = running;
            hadErrored = errored;
            rack.markChanged(slot);
        }
        slots.update();
    }

    @Override
    public void onConnect(Node node) {}

    @Override
    public void onDisconnect(Node node) {}

    @Override
    public void onMessage(Message message) {}

    @Override
    public void load(CompoundTag nbt) {
        ServerItemInventory.load(stack(), items);
        machine.load(nbt.getCompound(TAG_MACHINE));
        wasRunning = machine.isRunning();
    }

    @Override
    public void save(CompoundTag nbt) {
        slots.saveAll();
        ServerItemInventory.save(stack(), items);
        CompoundTag machineNbt = new CompoundTag();
        machine.save(machineNbt);
        nbt.put(TAG_MACHINE, machineNbt);
    }

    public void dispose() {
        machine.stop();
    }

    // ----------------------------------------------------------------------- //
    // MachineHost

    @Override
    public Iterable<ItemStack> internalComponents() {
        List<ItemStack> result = new ArrayList<>();
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) {
                result.add(stack);
            }
        }
        return result;
    }

    @Override
    public int componentSlot(String address) {
        return slots.componentSlot(address);
    }

    @Override
    public void onMachineConnect(Node node) {
        if (node == machine.node()) {
            slots.connect();
        }
    }

    @Override
    public void onMachineDisconnect(Node node) {
        if (node == machine.node()) {
            slots.disconnect();
        }
    }

    // ----------------------------------------------------------------------- //
    // Components, like in cases

    private void onItemAdded(int index, ItemStack stack) {
        slots.added(index, stack);
        onInventoryChanged();
    }

    private void onItemRemoved(int index, ItemStack stack) {
        slots.removed(index, stack);
        if (InventorySlots.server(tier).get(index).slot() == Slot.OCSlot.CPU) {
            machine.stop();
        }
        onInventoryChanged();
    }

    private void onInventoryChanged() {
        ServerItemInventory.save(stack(), items);
        machine.onHostChanged();
        rack.markChanged(slot);
    }

    public boolean hasRedstoneCard() {
        return items.stream().anyMatch(DriverRedstoneCard.INSTANCE::worksWith);
    }

    // ----------------------------------------------------------------------- //
    // Container, for the server's GUI

    @Override
    public int getContainerSize() {
        return items.size();
    }

    @Override
    public boolean isEmpty() {
        return items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int index) {
        return index >= 0 && index < items.size() ? items.get(index) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int index, int amount) {
        return removeItemNoUpdate(index);
    }

    @Override
    public ItemStack removeItemNoUpdate(int index) {
        ItemStack stack = getItem(index);
        if (!stack.isEmpty()) {
            onItemRemoved(index, stack);
        }
        return stack;
    }

    @Override
    public void setItem(int index, ItemStack stack) {
        if (index < 0 || index >= items.size()) {
            return;
        }
        ItemStack old = items.get(index);
        if (!old.isEmpty()) {
            onItemRemoved(index, old);
        }
        if (!stack.isEmpty()) {
            onItemAdded(index, stack);
        }
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public boolean canPlaceItem(int index, ItemStack stack) {
        return ServerItemInventory.canPlace(tier, index, stack);
    }

    @Override
    public void setChanged() {
        rack.setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return rack.stillValid(player) && rack.getMountable(slot) == this &&
                machine.canInteract(player.getName().getString());
    }

    @Override
    public void clearContent() {
        for (int i = 0; i < items.size(); i++) {
            removeItemNoUpdate(i);
        }
    }

    // ----------------------------------------------------------------------- //
    // RackMountable

    @Override
    public CompoundTag getData() {
        CompoundTag nbt = new CompoundTag();
        nbt.putBoolean("isRunning", wasRunning);
        nbt.putBoolean("hasErrored", hadErrored);
        nbt.putLong("lastFileSystemAccess", lastFileSystemAccess);
        nbt.putLong("lastNetworkActivity", lastNetworkActivity);
        return nbt;
    }

    private List<RackBusConnectable> connectables() {
        List<RackBusConnectable> result = new ArrayList<>();
        for (ManagedEnvironment component : slots.components()) {
            if (component instanceof RackBusConnectable connectable) {
                result.add(connectable);
            }
        }
        return result;
    }

    @Override
    public int getConnectableCount() {
        return connectables().size();
    }

    @Override
    public RackBusConnectable getConnectableAt(int index) {
        List<RackBusConnectable> connectables = connectables();
        return index >= 0 && index < connectables.size() ? connectables.get(index) : null;
    }

    @Override
    public boolean onActivate(Player player, float hitX, float hitY) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return true;
        }
        if (player.isShiftKeyDown()) {
            if (!machine.isRunning() && stillValid(player)) {
                wasRunning = false;
                hadErrored = false;
                machine.start();
            }
        } else if (stillValid(player)) {
            BlockPos pos = rack.getBlockPos();
            NetworkHooks.openScreen(serverPlayer, new SimpleMenuProvider(
                    (id, inventory, p) -> new ServerMenu(id, inventory, this), stack().getHoverName()), buffer -> {
                        buffer.writeBoolean(true);
                        buffer.writeBlockPos(pos);
                        buffer.writeVarInt(slot);
                        buffer.writeVarInt(tier);
                    });
        }
        return true;
    }

    @Override
    public EnumSet<State> getCurrentState() {
        return machine.isRunning() ? EnumSet.of(StateAware.State.Working) : EnumSet.noneOf(StateAware.State.class);
    }

    // ----------------------------------------------------------------------- //
    // EnvironmentHost

    @Override
    public Level level() {
        return rack.getLevel();
    }

    @Override
    public double xPosition() {
        return rack.xPosition();
    }

    @Override
    public double yPosition() {
        return rack.yPosition();
    }

    @Override
    public double zPosition() {
        return rack.zPosition();
    }

    @Override
    public void markDirty() {
        rack.markDirty();
    }

    // ----------------------------------------------------------------------- //
    // RedstoneAware, through the rack, with its sides

    @Override
    public int getInput(Direction side) {
        return rack.redstone().getInput(side);
    }

    @Override
    public int getOutput(Direction side) {
        return rack.redstone().getOutput(side);
    }

    @Override
    public boolean setOutput(Direction side, int value) {
        return rack.redstone().setOutput(side, value);
    }

    @Override
    public int getBundledInput(Direction side, int color) {
        return rack.redstone().getBundledInput(side, color);
    }

    @Override
    public int getBundledOutput(Direction side, int color) {
        return rack.redstone().getBundledOutput(side, color);
    }

    @Override
    public boolean setBundledOutput(Direction side, int[] values) {
        return rack.redstone().setBundledOutput(side, values);
    }

    @Override
    public BlockPos redstonePosition() {
        return rack.getBlockPos();
    }

    @Override
    public Direction toGlobal(Direction side) {
        return rack.toGlobal(side);
    }

    // ----------------------------------------------------------------------- //

    @Override
    public Node[] onAnalyze(ItemStack analyzer, UseOnContext context) {
        return new Node[] { machine.node() };
    }
}
