package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.internal.Agent;
import io.pengudev.opencomputers.api.internal.Robot;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ForgeHooks;

import java.util.Map;

/**
 * A generator upgrade: burns fuel from a queue (up to a stack of one kind), fed from the robot's selected slot, for
 * energy, like a furnace burns it. The queue stays in the upgrade.
 */
public class UpgradeGenerator extends ManagedEnvironment implements DeviceInfo {

    public static final String TAG_REMAINING_TICKS = "remainingTicks";

    private final Agent host;
    private ItemStack queue = ItemStack.EMPTY;
    private int remainingTicks;

    public UpgradeGenerator(Agent host) {
        this.host = host;
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network)
                .withComponent("generator", Visibility.Neighbors).withConnector().create());
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return Map.of(
                DeviceAttribute.Class, DeviceClass.Power,
                DeviceAttribute.Description, "Generator",
                DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                DeviceAttribute.Product, "Portagen 2.0 (Rev. 3)",
                DeviceAttribute.Capacity, "1");
    }

    private static int burnTime(ItemStack stack) {
        return ForgeHooks.getBurnTime(stack, null);
    }

    @Callback(doc = "function([count:number]):boolean -- Tries to insert fuel from the selected slot into the generator's queue.")
    public Object[] insert(Context context, Arguments args) {
        int count = args.optInteger(0, 64);
        Container inventory = host.mainInventory();
        int slot = host.selectedSlot();
        ItemStack stack = inventory.getItem(slot);
        if (stack.isEmpty()) {
            return new Object[] { null, ErrorMessage.SELECTED_SLOT_EMPTY };
        }
        if (burnTime(stack) <= 0) {
            return new Object[] { null, ErrorMessage.NOT_FUEL };
        }
        if (!queue.isEmpty() && !ItemStack.isSameItemSameTags(queue, stack)) {
            return new Object[] { null, ErrorMessage.DIFFERENT_FUEL_QUEUED };
        }
        int space = queue.isEmpty() ? stack.getMaxStackSize() : queue.getMaxStackSize() - queue.getCount();
        if (space <= 0) {
            return new Object[] { null, ErrorMessage.QUEUE_FULL };
        }
        int limit = Math.min(stack.getCount(), Math.min(space, count));
        if (limit <= 0) {
            return new Object[] { false, 0 };
        }
        ItemStack before = stack.copy();
        ItemStack container = stack.getCraftingRemainingItem();
        ItemStack fuel = stack.split(limit);
        inventory.setItem(slot, stack.isEmpty() ? ItemStack.EMPTY : stack);
        if (!container.isEmpty()) {
            container.setCount(fuel.getCount());
            if (!AgentInventories.insert(host, container, true).isEmpty()) {
                inventory.setItem(slot, before);
                return new Object[] { false, "no space in inventory for fuel containers" };
            }
            AgentInventories.insert(host, container, false);
        }
        if (queue.isEmpty()) {
            queue = fuel;
        } else {
            queue.grow(fuel.getCount());
        }
        return new Object[] { true, limit };
    }

    @Callback(doc = "function():number -- Get the size of the item stack in the generator's queue.")
    public Object[] count(Context context, Arguments args) {
        return queue.isEmpty() ? new Object[] { 0 } :
                new Object[] { queue.getCount(), queue.getHoverName().getString() };
    }

    @Callback(doc = "function([count:number]):boolean -- Tries to remove items from the generator's queue.")
    public Object[] remove(Context context, Arguments args) {
        int count = args.optInteger(0, Integer.MAX_VALUE);
        if (count <= 0) {
            return new Object[] { true };
        }
        if (queue.isEmpty()) {
            return new Object[] { false, "queue is empty" };
        }
        Container inventory = host.mainInventory();
        int slot = host.selectedSlot();
        ItemStack selected = inventory.getItem(slot);
        ItemStack required = queue.getCraftingRemainingItem();
        int limit = Math.min(queue.getCount(), count);
        if (!required.isEmpty()) {
            if (selected.isEmpty() || !ItemStack.isSameItemSameTags(selected, required)) {
                return new Object[] { false,
                        "removing this fuel requires the appropriate container in the selected slot" };
            }
            limit = Math.min(limit, selected.getCount());
        }
        ItemStack selectedBefore = selected.copy();
        ItemStack removed = queue.copyWithCount(limit);
        if (!required.isEmpty()) {
            inventory.removeItem(slot, limit);
        }
        ItemStack rest = AgentInventories.insert(host, removed, false);
        if (!rest.isEmpty()) {
            int moved = limit - rest.getCount();
            if (!required.isEmpty()) {
                inventory.setItem(slot, selectedBefore.copyWithCount(selectedBefore.getCount() - moved));
            }
            queue.shrink(moved);
            if (moved == 0) {
                return new Object[] { false, "no inventory space available for fuel" };
            }
            return new Object[] { true, moved };
        }
        queue.shrink(limit);
        return new Object[] { true, limit };
    }

    @Override
    public boolean canUpdate() {
        return true;
    }

    @Override
    public void update() {
        super.update();
        if (remainingTicks <= 0 && !queue.isEmpty()) {
            remainingTicks = burnTime(queue);
            if (remainingTicks > 0) {
                updateClient();
                queue.shrink(1);
            }
        }
        if (remainingTicks > 0) {
            remainingTicks--;
            if (remainingTicks == 0 && queue.isEmpty()) {
                updateClient();
            }
            if (node() instanceof Connector connector) {
                connector.changeBuffer(ConfigModules.get(PowerConfig.class).generatorEfficiency);
            }
        }
    }

    private void updateClient() {
        if (host instanceof Robot robot && node() != null) {
            robot.synchronizeSlot(robot.componentSlot(node().address()));
        }
    }

    @Override
    public void load(CompoundTag nbt) {
        super.load(nbt);
        queue = nbt.contains("inventory") ? ItemStack.of(nbt.getCompound("inventory")) : ItemStack.EMPTY;
        remainingTicks = nbt.getInt(TAG_REMAINING_TICKS);
    }

    @Override
    public void save(CompoundTag nbt) {
        super.save(nbt);
        if (!queue.isEmpty()) {
            nbt.put("inventory", queue.save(new CompoundTag()));
        }
        if (remainingTicks > 0) {
            nbt.putInt(TAG_REMAINING_TICKS, remainingTicks);
        }
    }
}
