package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.internal.Database;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.prefab.ItemStackArrayValue;
import io.pengudev.opencomputers.util.DatabaseAccess;
import io.pengudev.opencomputers.util.WorldInventories;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.items.IItemHandler;

import org.jetbrains.annotations.Nullable;

/**
 * Base of components that inspect the inventories around their host: the transposer and the
 * inventory controller. Sides are the world's directions, unless {@link #checkSide} says otherwise.
 */
public abstract class WorldInventoryAnalytics extends WorldAware {

    protected WorldInventoryAnalytics(EnvironmentHost host) {
        super(host);
    }

    protected static int checkSlot(IItemHandler inventory, Arguments args, int index) {
        int slot = args.checkInteger(index) - 1;
        if (slot < 0 || slot >= inventory.getSlots()) {
            throw new IllegalArgumentException(ErrorMessage.INVALID_SLOT);
        }
        return slot;
    }

    // ----------------------------------------------------------------------- //
    // Inventories

    protected @Nullable WorldInventories.Source source(Direction side) throws Exception {
        Level level = level();
        WorldInventories.Source source = WorldInventories.inventoryAt(level, position().relative(side),
                side.getOpposite());
        return source != null && WorldInventories.mayInteract(
                level, Vec3.atCenterOf(position()), source, side.getOpposite()) ? source : null;
    }

    protected interface InventoryFunction {

        Object[] apply(IItemHandler inventory) throws Exception;
    }

    protected Object[] withInventory(Arguments args, InventoryFunction f) throws Exception {
        WorldInventories.Source source = source(checkSide(args, 0));
        return source == null ? NO_INVENTORY : f.apply(source.inventory());
    }

    @Callback(
              doc = "function(side:number):number -- Get the number of slots in the inventory on the specified side of the device.")
    public Object[] getInventorySize(Context context, Arguments args) throws Exception {
        return withInventory(args, inventory -> new Object[] { inventory.getSlots() });
    }

    @Callback(
              doc = "function(side:number, slot:number):number -- Get number of items in the specified slot of the inventory on the specified side of the device.")
    public Object[] getSlotStackSize(Context context, Arguments args) throws Exception {
        return withInventory(
                args,
                inventory -> new Object[] { inventory.getStackInSlot(checkSlot(inventory, args, 1)).getCount() });
    }

    @Callback(
              doc = "function(side:number, slot:number):number -- Get the maximum number of items in the specified slot of the inventory on the specified side of the device.")
    public Object[] getSlotMaxStackSize(Context context, Arguments args) throws Exception {
        return withInventory(
                args,
                inventory -> {
                    ItemStack stack = inventory.getStackInSlot(checkSlot(inventory, args, 1));
                    return new Object[] { stack.isEmpty() ? 0 : stack.getMaxStackSize() };
                });
    }

    @Callback(
              doc = "function(side:number, slotA:number, slotB:number[, checkNBT:boolean=false]):boolean -- Get whether the items in the two specified slots of the inventory on the specified side of the device are of the same type.")
    public Object[] compareStacks(Context context, Arguments args) throws Exception {
        return withInventory(
                args,
                inventory -> {
                    ItemStack a = inventory.getStackInSlot(checkSlot(inventory, args, 1));
                    ItemStack b = inventory.getStackInSlot(checkSlot(inventory, args, 2));
                    return new Object[] {
                            a.isEmpty() && b.isEmpty() ||
                                    WorldInventories.haveSameItemType(a, b, args.optBoolean(3, false))
                    };
                });
    }

    @Callback(
              doc = "function(side:number, slot:number, dbAddress:string, dbSlot:number[, checkNBT:boolean=false]):boolean -- Compare an item in the specified slot in the inventory on the specified side with one in the database with the specified address.")
    public Object[] compareStackToDatabase(Context context, Arguments args) throws Exception {
        return withInventory(
                args,
                inventory -> {
                    ItemStack stack = inventory.getStackInSlot(checkSlot(inventory, args, 1));
                    Database database = DatabaseAccess.database(node(), args.checkString(2));
                    int dbSlot = args.checkInteger(3) - 1;
                    if (dbSlot < 0 || dbSlot >= database.size()) {
                        throw new IllegalArgumentException(ErrorMessage.INVALID_SLOT);
                    }
                    return new Object[] {
                            WorldInventories.haveSameItemType(
                                    stack, database.getStackInSlot(dbSlot), args.optBoolean(4, false))
                    };
                });
    }

    @Callback(
              doc = "function(side:number, slotA:number, slotB:number):boolean -- Get whether the items in the two specified slots of the inventory on the specified side of the device are equivalent (have shared item tags).")
    public Object[] areStacksEquivalent(Context context, Arguments args) throws Exception {
        return withInventory(
                args,
                inventory -> {
                    ItemStack a = inventory.getStackInSlot(checkSlot(inventory, args, 1));
                    ItemStack b = inventory.getStackInSlot(checkSlot(inventory, args, 2));
                    return new Object[] { a.isEmpty() && b.isEmpty() || WorldInventories.areEquivalent(a, b) };
                });
    }

    @Callback(
              doc = "function(side:number, slot:number):table -- Get a description of the stack in the inventory on the specified side of the device.")
    public Object[] getStackInSlot(Context context, Arguments args) throws Exception {
        if (!inspectionAllowed()) {
            return NOT_ENABLED;
        }
        return withInventory(
                args,
                inventory -> {
                    ItemStack stack = inventory.getStackInSlot(checkSlot(inventory, args, 1));
                    return new Object[] { stack.isEmpty() ? null : stack.copy() };
                });
    }

    @Callback(
              doc = "function(side:number):userdata -- Get a description of all stacks in the inventory on the specified side of the device.")
    public Object[] getAllStacks(Context context, Arguments args) throws Exception {
        if (!inspectionAllowed()) {
            return NOT_ENABLED;
        }
        return withInventory(
                args,
                inventory -> {
                    ItemStack[] stacks = new ItemStack[inventory.getSlots()];
                    for (int slot = 0; slot < stacks.length; slot++) {
                        stacks[slot] = inventory.getStackInSlot(slot).copy();
                    }
                    return new Object[] { new ItemStackArrayValue(stacks) };
                });
    }

    @Callback(
              doc = "function(side:number):string -- Get the the name of the inventory on the specified side of the device.")
    public Object[] getInventoryName(Context context, Arguments args) throws Exception {
        if (!inspectionAllowed()) {
            return NOT_ENABLED;
        }
        WorldInventories.Source source = source(checkSide(args, 0));
        if (source == null) {
            return NO_INVENTORY;
        }
        if (source.entity() != null) {
            return new Object[] {
                    BuiltInRegistries.ENTITY_TYPE.getKey(source.entity().getType()).toString()
            };
        }
        return new Object[] { level().getBlockState(source.pos()).getBlock().getDescriptionId() };
    }

    @Callback(
              doc = "function(side:number, slot:number, dbAddress:string, dbSlot:number):boolean -- Store an item stack description in the specified slot of the database with the specified address.")
    public Object[] store(Context context, Arguments args) throws Exception {
        return withInventory(
                args,
                inventory -> {
                    ItemStack stack = inventory.getStackInSlot(checkSlot(inventory, args, 1));
                    Database database = DatabaseAccess.database(node(), args.checkString(2));
                    int dbSlot = args.checkInteger(3) - 1;
                    if (dbSlot < 0 || dbSlot >= database.size()) {
                        throw new IllegalArgumentException(ErrorMessage.INVALID_SLOT);
                    }
                    boolean nonEmpty = !database.getStackInSlot(dbSlot).isEmpty();
                    database.setStackInSlot(dbSlot, stack.copy());
                    return new Object[] { nonEmpty };
                });
    }
}
