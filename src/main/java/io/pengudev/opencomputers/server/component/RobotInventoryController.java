package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.api.internal.Database;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.common.robot.Robot;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.RobotConfig;
import io.pengudev.opencomputers.util.DatabaseAccess;
import io.pengudev.opencomputers.util.WorldInventories;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.items.IItemHandler;

/**
 * An inventory controller in a robot: the adapter's inspection of the inventories around it, by the robot's sides
 * (below, above, in front), and more control over its own inventory and the inventories around it.
 */
public class RobotInventoryController extends UpgradeInventoryController {

    private final Robot robot;

    public RobotInventoryController(Robot robot) {
        super(robot, Visibility.Neighbors);
        this.robot = robot;
    }

    @Override
    public Direction checkSide(Arguments args, int index) {
        int side = args.checkInteger(index);
        if (side != 0 && side != 1 && side != 3) {
            throw new IllegalArgumentException("invalid side");
        }
        return robot.toGlobal(Direction.from3DDataValue(side));
    }

    private int checkInternalSlot(Arguments args, int n) {
        int slot = args.checkInteger(n) - 1;
        if (slot < 0 || slot >= robot.inventorySize()) {
            throw new IllegalArgumentException("invalid slot");
        }
        return slot;
    }

    private int optInternalSlot(Arguments args, int n) {
        return args.count() > n && args.checkAny(n) != null ? checkInternalSlot(args, n) : robot.selectedSlot();
    }

    private static int checkDatabaseSlot(Database database, Arguments args, int n) {
        int slot = args.checkInteger(n) - 1;
        if (slot < 0 || slot >= database.size()) {
            throw new IllegalArgumentException("invalid slot");
        }
        return slot;
    }

    @Callback(doc = "function([slot:number]):table -- Get a description of the stack in the specified slot or the selected slot.")
    public Object[] getStackInInternalSlot(Context context, Arguments args) {
        if (!inspectionAllowed()) {
            return NOT_ENABLED;
        }
        ItemStack stack = robot.main().get(optInternalSlot(args, 0));
        return new Object[] { stack.isEmpty() ? null : stack.copy() };
    }

    @Callback(doc = "function(otherSlot:number):boolean -- Get whether the stack in the selected slot is equivalent to the item in the specified slot (have shared item tags).")
    public Object[] isEquivalentTo(Context context, Arguments args) {
        ItemStack a = robot.main().get(robot.selectedSlot());
        ItemStack b = robot.main().get(checkInternalSlot(args, 0));
        return new Object[] { a.isEmpty() && b.isEmpty() || WorldInventories.areEquivalent(a, b) };
    }

    @Callback(doc = "function(slot:number, dbAddress:string, dbSlot:number):boolean -- Store an item stack description in the specified slot of the database with the specified address.")
    public Object[] storeInternal(Context context, Arguments args) throws Exception {
        ItemStack stack = robot.main().get(checkInternalSlot(args, 0));
        Database database = DatabaseAccess.database(node(), args.checkString(1));
        int dbSlot = checkDatabaseSlot(database, args, 2);
        boolean nonEmpty = !database.getStackInSlot(dbSlot).isEmpty();
        database.setStackInSlot(dbSlot, stack.copy());
        return new Object[] { nonEmpty };
    }

    @Callback(doc = "function(slot:number, dbAddress:string, dbSlot:number[, checkNBT:boolean=false]):boolean -- Compare an item in the specified slot with one in the database with the specified address.")
    public Object[] compareToDatabase(Context context, Arguments args) throws Exception {
        ItemStack stack = robot.main().get(checkInternalSlot(args, 0));
        Database database = DatabaseAccess.database(node(), args.checkString(1));
        int dbSlot = checkDatabaseSlot(database, args, 2);
        return new Object[] { WorldInventories.haveSameItemType(stack, database.getStackInSlot(dbSlot),
                args.optBoolean(3, false)) };
    }

    @Callback(doc = "function():boolean -- Swaps the equipped tool with the content of the currently selected inventory slot.")
    public Object[] equip(Context context, Arguments args) {
        if (robot.inventorySize() == 0) {
            return new Object[] { false };
        }
        int slot = Robot.EQUIPMENT_SLOTS + robot.selectedSlot();
        ItemStack equipped = robot.getItem(0);
        ItemStack selected = robot.getItem(slot);
        robot.setItem(0, selected);
        robot.setItem(slot, equipped);
        return new Object[] { true };
    }

    private IItemHandler checkInventory(Direction facing, Direction fromSide) {
        BlockPos pos = position().relative(facing);
        WorldInventories.Source source = WorldInventories.inventoryAt(robot.level(), pos, fromSide);
        if (source == null || !WorldInventories.mayInteract(robot.level(), Vec3.atCenterOf(position()), source,
                fromSide)) {
            throw new IllegalArgumentException("no inventory");
        }
        return source.inventory();
    }

    private static int checkSlot(IItemHandler inventory, Arguments args, int n, boolean unused) {
        int slot = args.checkInteger(n) - 1;
        if (slot < 0 || slot >= inventory.getSlots()) {
            throw new IllegalArgumentException("invalid slot");
        }
        return slot;
    }

    private Direction optFromSide(Arguments args, int n, Direction facing) {
        if (args.count() > n && args.checkAny(n) != null) {
            int side = args.checkInteger(n);
            if (side < 0 || side > 5) {
                throw new IllegalArgumentException("invalid side");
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
        int selected = robot.selectedSlot();
        ItemStack stack = robot.inventorySize() == 0 ? ItemStack.EMPTY : robot.main().get(selected);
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
        robot.setItem(Robot.EQUIPMENT_SLOTS + selected, stack.isEmpty() ? ItemStack.EMPTY : stack);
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
        ItemStack rest = robot.insert(taken);
        if (!rest.isEmpty()) {
            robot.spawnStack(inventory.insertItem(slot, rest, false), null);
        }
        int extracted = size - rest.getCount();
        if (extracted <= 0) {
            return new Object[] { false };
        }
        context.pause(RobotConfig.delay(ConfigModules.get(RobotConfig.class).suckDelay));
        return new Object[] { extracted };
    }
}
