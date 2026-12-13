package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.internal.Database;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.common.agent.AgentHost;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.RobotConfig;
import io.pengudev.opencomputers.server.driver.DriverRegistry;
import io.pengudev.opencomputers.util.DatabaseAccess;
import io.pengudev.opencomputers.util.WorldInventories;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.InvWrapper;

import org.jetbrains.annotations.Nullable;

/**
 * An inventory controller in an agent (a drone; robots have {@link RobotInventoryController}): the adapter's
 * inspection of the inventories around it, by the agent's sides, and more control over its own inventory and the
 * inventories around it.
 */
public class AgentInventoryController extends UpgradeInventoryController {

    protected final AgentHost agent;

    public AgentInventoryController(AgentHost agent) {
        super(agent, Visibility.Neighbors);
        this.agent = agent;
    }

    @Override
    public Direction checkSide(Arguments args, int index) {
        int side = args.checkInteger(index);
        if (side < 0 || side > 5) {
            throw new IllegalArgumentException(ErrorMessage.INVALID_SIDE);
        }
        return agent.toGlobal(Direction.from3DDataValue(side));
    }

    private int checkInternalSlot(Arguments args, int n) {
        int slot = args.checkInteger(n) - 1;
        if (slot < 0 || slot >= agent.inventory().inventorySize()) {
            throw new IllegalArgumentException(ErrorMessage.INVALID_SLOT);
        }
        return slot;
    }

    private int optInternalSlot(Arguments args, int n) {
        return args.count() > n && args.checkAny(n) != null ? checkInternalSlot(args, n) :
                agent.inventory().selectedSlot();
    }

    private static int checkDatabaseSlot(Database database, Arguments args, int n) {
        int slot = args.checkInteger(n) - 1;
        if (slot < 0 || slot >= database.size()) {
            throw new IllegalArgumentException(ErrorMessage.INVALID_SLOT);
        }
        return slot;
    }

    @Callback(doc = "function([slot:number]):table -- Get a description of the stack in the specified slot or the selected slot.")
    public Object[] getStackInInternalSlot(Context context, Arguments args) {
        if (!inspectionAllowed()) {
            return NOT_ENABLED;
        }
        ItemStack stack = agent.inventory().inventoryItem(optInternalSlot(args, 0));
        return new Object[] { stack.isEmpty() ? null : stack.copy() };
    }

    @Callback(doc = "function(otherSlot:number):boolean -- Get whether the stack in the selected slot is equivalent to the item in the specified slot (have shared item tags).")
    public Object[] isEquivalentTo(Context context, Arguments args) {
        ItemStack a = agent.inventory().inventoryItem(agent.inventory().selectedSlot());
        ItemStack b = agent.inventory().inventoryItem(checkInternalSlot(args, 0));
        return new Object[] { a.isEmpty() && b.isEmpty() || WorldInventories.areEquivalent(a, b) };
    }

    @Callback(doc = "function(slot:number, dbAddress:string, dbSlot:number):boolean -- Store an item stack description in the specified slot of the database with the specified address.")
    public Object[] storeInternal(Context context, Arguments args) throws Exception {
        ItemStack stack = agent.inventory().inventoryItem(checkInternalSlot(args, 0));
        Database database = DatabaseAccess.database(node(), args.checkString(1));
        int dbSlot = checkDatabaseSlot(database, args, 2);
        boolean nonEmpty = !database.getStackInSlot(dbSlot).isEmpty();
        database.setStackInSlot(dbSlot, stack.copy());
        return new Object[] { nonEmpty };
    }

    @Callback(doc = "function(slot:number, dbAddress:string, dbSlot:number[, checkNBT:boolean=false]):boolean -- Compare an item in the specified slot with one in the database with the specified address.")
    public Object[] compareToDatabase(Context context, Arguments args) throws Exception {
        ItemStack stack = agent.inventory().inventoryItem(checkInternalSlot(args, 0));
        Database database = DatabaseAccess.database(node(), args.checkString(1));
        int dbSlot = checkDatabaseSlot(database, args, 2);
        return new Object[] { WorldInventories.haveSameItemType(stack, database.getStackInSlot(dbSlot),
                args.optBoolean(3, false)) };
    }

    private IItemHandler checkInventory(Direction facing, Direction fromSide) {
        BlockPos pos = position().relative(facing);
        WorldInventories.Source source = WorldInventories.inventoryAt(agent.level(), pos, fromSide);
        if (source == null || !WorldInventories.mayInteract(agent.level(), Vec3.atCenterOf(position()), source,
                fromSide)) {
            throw new IllegalArgumentException(ErrorMessage.NO_INVENTORY);
        }
        return source.inventory();
    }

    private static int checkSlot(IItemHandler inventory, Arguments args, int n, boolean unused) {
        int slot = args.checkInteger(n) - 1;
        if (slot < 0 || slot >= inventory.getSlots()) {
            throw new IllegalArgumentException(ErrorMessage.INVALID_SLOT);
        }
        return slot;
    }

    private Direction optFromSide(Arguments args, int n, Direction facing) {
        if (args.count() > n && args.checkAny(n) != null) {
            int side = args.checkInteger(n);
            if (side < 0 || side > 5) {
                throw new IllegalArgumentException(ErrorMessage.INVALID_SIDE);
            }
            return Direction.from3DDataValue(side);
        }
        return facing.getOpposite();
    }

    @Callback(doc = "function(facing:number, slot:number[, count:number[, fromSide:number]]):boolean -- Drops the selected item stack into the specified slot of an inventory.")
    public Object[] dropIntoSlot(Context context, Arguments args) {
        Direction facing = checkSide(args, 0);
        int count = Math.max(0, Math.min(64, args.optInteger(2, 64)));
        Direction fromSide = optFromSide(args, 3, facing);
        int selected = agent.inventory().selectedSlot();
        ItemStack stack = agent.inventory().inventoryItem(selected);
        if (stack.isEmpty()) {
            return new Object[] { false };
        }
        IItemHandler inventory = checkInventory(facing, fromSide);
        int slot = checkSlot(inventory, args, 1, true);
        ItemStack offered = stack.copyWithCount(Math.min(count, stack.getCount()));
        ItemStack rest = inventory.insertItem(slot, offered, false);
        int moved = offered.getCount() - rest.getCount();
        if (moved <= 0) {
            return new Object[] { false, "inventory full/invalid slot" };
        }
        stack.shrink(moved);
        agent.inventory().setInventoryItem(selected, stack);
        context.pause(RobotConfig.delay(ConfigModules.get(RobotConfig.class).dropDelay));
        return new Object[] { true };
    }

    @Callback(doc = "function(facing:number, slot:number[, count:number[, fromSide:number]]):boolean -- Sucks items from the specified slot of an inventory.")
    public Object[] suckFromSlot(Context context, Arguments args) {
        Direction facing = checkSide(args, 0);
        int count = Math.max(0, Math.min(64, args.optInteger(2, 64)));
        Direction fromSide = optFromSide(args, 3, facing);
        IItemHandler inventory = checkInventory(facing, fromSide);
        int slot = checkSlot(inventory, args, 1, true);
        ItemStack taken = inventory.extractItem(slot, count, false);
        if (taken.isEmpty()) {
            return new Object[] { false };
        }
        int size = taken.getCount();
        ItemStack rest = agent.inventory().insert(taken);
        if (!rest.isEmpty()) {
            agent.spawnStack(inventory.insertItem(slot, rest, false), null);
        }
        int extracted = size - rest.getCount();
        if (extracted <= 0) {
            return new Object[] { false };
        }
        context.pause(RobotConfig.delay(ConfigModules.get(RobotConfig.class).suckDelay));
        return new Object[] { extracted };
    }

    // ----------------------------------------------------------------------- //

    /**
     * The inventory of the item in a slot of the agent's inventory: from a registered container provider (servers,
     * databases), or else the item's own item handler capability (e.g. backpacks from other mods).
     */
    private @Nullable IItemHandler itemInventory(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        Container container = DriverRegistry.INSTANCE.inventoryFor(stack, agent.player());
        if (container != null) {
            return new InvWrapper(container);
        }
        return stack.getCapability(ForgeCapabilities.ITEM_HANDLER).resolve().orElse(null);
    }

    private static int optItemCount(Arguments args, int n) {
        return args.count() > n && args.checkAny(n) != null ? Math.max(0, Math.min(64, args.checkInteger(n))) : 64;
    }

    @Callback(doc = "function(slot:number):number -- The size of an item inventory in the specified slot.")
    public Object[] getItemInventorySize(Context context, Arguments args) {
        IItemHandler inventory = itemInventory(agent.inventory().inventoryItem(checkInternalSlot(args, 0)));
        return inventory == null ? new Object[] { 0, "no item inventory" } : new Object[] { inventory.getSlots() };
    }

    @Callback(doc = "function(inventorySlot:number, slot:number[, count:number=64]):number -- Drops an item into the specified slot in the item inventory.")
    public Object[] dropIntoItemInventory(Context context, Arguments args) {
        int inventorySlot = checkInternalSlot(args, 0);
        ItemStack container = agent.inventory().inventoryItem(inventorySlot);
        IItemHandler inventory = itemInventory(container);
        if (inventory == null) {
            return new Object[] { 0, "no item inventory" };
        }
        int slot = checkSlot(inventory, args, 1, true);
        int count = optItemCount(args, 2);
        int selected = agent.inventory().selectedSlot();
        ItemStack stack = agent.inventory().inventoryItem(selected);
        if (selected == inventorySlot || stack.isEmpty() || count == 0) {
            return new Object[] { 0 };
        }
        ItemStack offered = stack.copyWithCount(Math.min(count, stack.getCount()));
        int moved = offered.getCount() - inventory.insertItem(slot, offered, false).getCount();
        if (moved > 0) {
            stack.shrink(moved);
            agent.inventory().setInventoryItem(selected, stack);
            agent.inventory().setInventoryItem(inventorySlot, container);
        }
        return new Object[] { moved };
    }

    @Callback(doc = "function(inventorySlot:number, slot:number[, count:number=64]):number -- Sucks an item out of the specified slot in the item inventory.")
    public Object[] suckFromItemInventory(Context context, Arguments args) {
        int inventorySlot = checkInternalSlot(args, 0);
        ItemStack container = agent.inventory().inventoryItem(inventorySlot);
        IItemHandler inventory = itemInventory(container);
        if (inventory == null) {
            return new Object[] { 0, "no item inventory" };
        }
        int slot = checkSlot(inventory, args, 1, true);
        int count = optItemCount(args, 2);
        if (count == 0) {
            return new Object[] { 0 };
        }
        ItemStack taken = inventory.extractItem(slot, count, false);
        if (taken.isEmpty()) {
            return new Object[] { 0 };
        }
        int size = taken.getCount();
        ItemStack rest = agent.inventory().insert(taken);
        if (!rest.isEmpty()) {
            agent.spawnStack(inventory.insertItem(slot, rest, false), null);
        }
        agent.inventory().setInventoryItem(inventorySlot, container);
        return new Object[] { size - rest.getCount() };
    }
}
