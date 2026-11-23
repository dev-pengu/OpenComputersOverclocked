package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.internal.Database;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.ItemStackArrayValue;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ComputerConfig;
import io.pengudev.opencomputers.config.module.IntegrationConfig;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.integration.vanilla.FluidTankInfo;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.util.DatabaseAccess;
import io.pengudev.opencomputers.util.WorldInventories;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;

import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * The {@code transposer} component: inspects the inventories and tanks around it, and moves items and fluids
 * between them. Sides are the world's directions. As an upgrade, it's only for the computer it's in.
 */
public class Transposer extends ManagedEnvironment implements DeviceInfo {

    private static final Map<String, String> DEVICE_INFO = Map.of(
            DeviceAttribute.Class, DeviceClass.Generic,
            DeviceAttribute.Description, "Transposer",
            DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
            DeviceAttribute.Product, "TP4k-iX");

    private static final Object[] NO_INVENTORY = { null, "no inventory" };
    private static final Object[] NO_TANK = { null, "no tank" };
    private static final Object[] NOT_ENABLED = { null, "not enabled in config" };

    private final EnvironmentHost host;
    private final Runnable onTransfer;

    /**
     * @param upgrade    whether it's an upgrade, only visible to its computer
     * @param onTransfer called after each transfer, e.g. for the block's activity lights
     */
    public Transposer(EnvironmentHost host, boolean upgrade, Runnable onTransfer) {
        this.host = host;
        this.onTransfer = onTransfer;
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network)
                .withComponent("transposer", upgrade ? Visibility.Neighbors : Visibility.Network)
                .withConnector()
                .create());
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return DEVICE_INFO;
    }

    private BlockPos position() {
        return BlockPos.containing(host.xPosition(), host.yPosition(), host.zPosition());
    }

    private Level level() throws Exception {
        Level level = host.level();
        if (level == null) {
            throw new Exception("not in a world");
        }
        return level;
    }

    private static Direction checkSide(Arguments args, int index) {
        int side = args.checkInteger(index);
        if (side < 0 || side > 5) {
            throw new IllegalArgumentException("invalid side");
        }
        return Direction.from3DDataValue(side);
    }

    private static int checkSlot(IItemHandler inventory, Arguments args, int index) {
        int slot = args.checkInteger(index) - 1;
        if (slot < 0 || slot >= inventory.getSlots()) {
            throw new IllegalArgumentException("invalid slot");
        }
        return slot;
    }

    private static boolean inspectionAllowed() {
        return ConfigModules.get(IntegrationConfig.class).allowItemStackInspection;
    }

    // ----------------------------------------------------------------------- //
    // Inventories

    private @Nullable WorldInventories.Source source(Direction side) throws Exception {
        Level level = level();
        WorldInventories.Source source = WorldInventories.inventoryAt(level, position().relative(side),
                side.getOpposite());
        return source != null && WorldInventories.mayInteract(level, Vec3.atCenterOf(position()), source,
                side.getOpposite()) ? source : null;
    }

    private interface InventoryFunction {

        Object[] apply(IItemHandler inventory) throws Exception;
    }

    private Object[] withInventory(Arguments args, InventoryFunction f) throws Exception {
        WorldInventories.Source source = source(checkSide(args, 0));
        return source == null ? NO_INVENTORY : f.apply(source.inventory());
    }

    @Callback(doc = "function(side:number):number -- Get the number of slots in the inventory on the specified side of the device.")
    public Object[] getInventorySize(Context context, Arguments args) throws Exception {
        return withInventory(args, inventory -> new Object[] { inventory.getSlots() });
    }

    @Callback(doc = "function(side:number, slot:number):number -- Get number of items in the specified slot of the inventory on the specified side of the device.")
    public Object[] getSlotStackSize(Context context, Arguments args) throws Exception {
        return withInventory(args,
                inventory -> new Object[] { inventory.getStackInSlot(checkSlot(inventory, args, 1)).getCount() });
    }

    @Callback(doc = "function(side:number, slot:number):number -- Get the maximum number of items in the specified slot of the inventory on the specified side of the device.")
    public Object[] getSlotMaxStackSize(Context context, Arguments args) throws Exception {
        return withInventory(args, inventory -> {
            ItemStack stack = inventory.getStackInSlot(checkSlot(inventory, args, 1));
            return new Object[] { stack.isEmpty() ? 0 : stack.getMaxStackSize() };
        });
    }

    @Callback(doc = "function(side:number, slotA:number, slotB:number[, checkNBT:boolean=false]):boolean -- Get whether the items in the two specified slots of the inventory on the specified side of the device are of the same type.")
    public Object[] compareStacks(Context context, Arguments args) throws Exception {
        return withInventory(args, inventory -> {
            ItemStack a = inventory.getStackInSlot(checkSlot(inventory, args, 1));
            ItemStack b = inventory.getStackInSlot(checkSlot(inventory, args, 2));
            return new Object[] { a.isEmpty() && b.isEmpty() ||
                    WorldInventories.haveSameItemType(a, b, args.optBoolean(3, false)) };
        });
    }

    @Callback(doc = "function(side:number, slot:number, dbAddress:string, dbSlot:number[, checkNBT:boolean=false]):boolean -- Compare an item in the specified slot in the inventory on the specified side with one in the database with the specified address.")
    public Object[] compareStackToDatabase(Context context, Arguments args) throws Exception {
        return withInventory(args, inventory -> {
            ItemStack stack = inventory.getStackInSlot(checkSlot(inventory, args, 1));
            Database database = DatabaseAccess.database(node(), args.checkString(2));
            int dbSlot = args.checkInteger(3) - 1;
            if (dbSlot < 0 || dbSlot >= database.size()) {
                throw new IllegalArgumentException("invalid slot");
            }
            return new Object[] { WorldInventories.haveSameItemType(stack, database.getStackInSlot(dbSlot),
                    args.optBoolean(4, false)) };
        });
    }

    @Callback(doc = "function(side:number, slotA:number, slotB:number):boolean -- Get whether the items in the two specified slots of the inventory on the specified side of the device are equivalent (have shared item tags).")
    public Object[] areStacksEquivalent(Context context, Arguments args) throws Exception {
        return withInventory(args, inventory -> {
            ItemStack a = inventory.getStackInSlot(checkSlot(inventory, args, 1));
            ItemStack b = inventory.getStackInSlot(checkSlot(inventory, args, 2));
            return new Object[] { a.isEmpty() && b.isEmpty() || WorldInventories.areEquivalent(a, b) };
        });
    }

    @Callback(doc = "function(side:number, slot:number):table -- Get a description of the stack in the inventory on the specified side of the device.")
    public Object[] getStackInSlot(Context context, Arguments args) throws Exception {
        if (!inspectionAllowed()) {
            return NOT_ENABLED;
        }
        return withInventory(args, inventory -> {
            ItemStack stack = inventory.getStackInSlot(checkSlot(inventory, args, 1));
            return new Object[] { stack.isEmpty() ? null : stack.copy() };
        });
    }

    @Callback(doc = "function(side:number):userdata -- Get a description of all stacks in the inventory on the specified side of the device.")
    public Object[] getAllStacks(Context context, Arguments args) throws Exception {
        if (!inspectionAllowed()) {
            return NOT_ENABLED;
        }
        return withInventory(args, inventory -> {
            ItemStack[] stacks = new ItemStack[inventory.getSlots()];
            for (int slot = 0; slot < stacks.length; slot++) {
                stacks[slot] = inventory.getStackInSlot(slot).copy();
            }
            return new Object[] { new ItemStackArrayValue(stacks) };
        });
    }

    @Callback(doc = "function(side:number):string -- Get the the name of the inventory on the specified side of the device.")
    public Object[] getInventoryName(Context context, Arguments args) throws Exception {
        if (!inspectionAllowed()) {
            return NOT_ENABLED;
        }
        WorldInventories.Source source = source(checkSide(args, 0));
        if (source == null) {
            return NO_INVENTORY;
        }
        if (source.entity() != null) {
            return new Object[] { BuiltInRegistries.ENTITY_TYPE.getKey(source.entity().getType()).toString() };
        }
        return new Object[] { level().getBlockState(source.pos()).getBlock().getDescriptionId() };
    }

    @Callback(doc = "function(side:number, slot:number, dbAddress:string, dbSlot:number):boolean -- Store an item stack description in the specified slot of the database with the specified address.")
    public Object[] store(Context context, Arguments args) throws Exception {
        return withInventory(args, inventory -> {
            ItemStack stack = inventory.getStackInSlot(checkSlot(inventory, args, 1));
            Database database = DatabaseAccess.database(node(), args.checkString(2));
            int dbSlot = args.checkInteger(3) - 1;
            if (dbSlot < 0 || dbSlot >= database.size()) {
                throw new IllegalArgumentException("invalid slot");
            }
            boolean nonEmpty = !database.getStackInSlot(dbSlot).isEmpty();
            database.setStackInSlot(dbSlot, stack.copy());
            return new Object[] { nonEmpty };
        });
    }

    // ----------------------------------------------------------------------- //
    // Tanks

    private interface TankFunction {

        Object[] apply(IFluidHandler tank) throws Exception;
    }

    private Object[] withTank(Arguments args, TankFunction f) throws Exception {
        Direction side = checkSide(args, 0);
        IFluidHandler handler = WorldInventories.fluidHandlerAt(level(), position().relative(side),
                side.getOpposite());
        return handler == null ? NO_TANK : f.apply(handler);
    }

    private static int optTank(IFluidHandler handler, Arguments args, int index) {
        if (args.count() <= index || args.checkAny(index) == null) {
            return -1;
        }
        int tank = args.checkInteger(index) - 1;
        if (tank < 0 || tank >= handler.getTanks()) {
            throw new IllegalArgumentException("invalid tank index");
        }
        return tank;
    }

    @Callback(doc = "function(side:number [, tank:number]):number -- Get the amount of fluid in the specified tank on the specified side.")
    public Object[] getTankLevel(Context context, Arguments args) throws Exception {
        return withTank(args, tank -> {
            int index = optTank(tank, args, 1);
            if (index >= 0) {
                return new Object[] { tank.getFluidInTank(index).getAmount() };
            }
            int total = 0;
            for (int i = 0; i < tank.getTanks(); i++) {
                total += tank.getFluidInTank(i).getAmount();
            }
            return new Object[] { total };
        });
    }

    @Callback(doc = "function(side:number [, tank:number]):number -- Get the capacity of the specified tank on the specified side.")
    public Object[] getTankCapacity(Context context, Arguments args) throws Exception {
        return withTank(args, tank -> {
            int index = optTank(tank, args, 1);
            if (index >= 0) {
                return new Object[] { tank.getTankCapacity(index) };
            }
            int max = 0;
            for (int i = 0; i < tank.getTanks(); i++) {
                max = Math.max(max, tank.getTankCapacity(i));
            }
            return new Object[] { max };
        });
    }

    @Callback(doc = "function(side:number [, tank:number]):table -- Get a description of the fluid in the the specified tank on the specified side.")
    public Object[] getFluidInTank(Context context, Arguments args) throws Exception {
        if (!inspectionAllowed()) {
            return NOT_ENABLED;
        }
        return withTank(args, tank -> {
            int index = optTank(tank, args, 1);
            if (index >= 0) {
                return new Object[] { info(tank, index) };
            }
            FluidTankInfo[] tanks = new FluidTankInfo[tank.getTanks()];
            for (int i = 0; i < tanks.length; i++) {
                tanks[i] = info(tank, i);
            }
            return new Object[] { tanks };
        });
    }

    private static FluidTankInfo info(IFluidHandler tank, int index) {
        return new FluidTankInfo(tank.getFluidInTank(index).copy(), tank.getTankCapacity(index));
    }

    @Callback(doc = "function(side:number):number -- Get the number of tanks available on the specified side.")
    public Object[] getTankCount(Context context, Arguments args) throws Exception {
        return withTank(args, tank -> new Object[] { tank.getTanks() });
    }

    // ----------------------------------------------------------------------- //
    // Transfers

    /** The energy for a transfer; null if there was enough, else the error. */
    private @Nullable Object[] payForTransfer() {
        if (!((Connector) node()).tryChangeBuffer(-ConfigModules.get(PowerConfig.class).transposerCost)) {
            return new Object[] { null, "not enough energy" };
        }
        onTransfer.run();
        return null;
    }

    @Callback(doc = "function(sourceSide:number, sinkSide:number[, count:number[, sourceSlot:number[, sinkSlot:number]]]):number -- Transfer some items between two inventories.")
    public Object[] transferItem(Context context, Arguments args) throws Exception {
        Direction sourceSide = checkSide(args, 0);
        Direction sinkSide = checkSide(args, 1);
        int count = args.count() > 2 && args.checkAny(2) != null ? Math.max(0, Math.min(64, args.checkInteger(2))) :
                64;
        Object[] error = payForTransfer();
        if (error != null) {
            return error;
        }
        Level level = level();
        WorldInventories.Source source = WorldInventories.inventoryAt(level, position().relative(sourceSide),
                sourceSide.getOpposite());
        WorldInventories.Source sink = WorldInventories.inventoryAt(level, position().relative(sinkSide),
                sinkSide.getOpposite());
        if (args.count() > 3) {
            if (source == null || sink == null) {
                throw new IllegalArgumentException("no inventory");
            }
            int sourceSlot = checkSlot(source.inventory(), args, 3);
            int sinkSlot = args.count() > 4 && args.checkAny(4) != null ? checkSlot(sink.inventory(), args, 4) : -1;
            return new Object[] { WorldInventories.transfer(source.inventory(), sourceSlot, sink.inventory(),
                    sinkSlot, count) };
        }
        if (source == null || sink == null) {
            return NO_INVENTORY;
        }
        return new Object[] { WorldInventories.transfer(source.inventory(), sink.inventory(), count) };
    }

    /** Note that the source tank is a 0-based index, unlike other tank arguments, as in the original. */
    @Callback(doc = "function(sourceSide:number, sinkSide:number[, count:number [, sourceTank:number]]):boolean, number -- Transfer some fluid between two tanks. Returns operation result and filled amount")
    public Object[] transferFluid(Context context, Arguments args) throws Exception {
        Direction sourceSide = checkSide(args, 0);
        Direction sinkSide = checkSide(args, 1);
        int count = args.count() > 2 && args.checkAny(2) != null ? Math.max(0, args.checkInteger(2)) : 1000;
        int sourceTank = args.optInteger(3, -1);
        Object[] error = payForTransfer();
        if (error != null) {
            return error;
        }
        Level level = level();
        IFluidHandler source = WorldInventories.fluidHandlerAt(level, position().relative(sourceSide),
                sourceSide.getOpposite());
        IFluidHandler sink = WorldInventories.fluidHandlerAt(level, position().relative(sinkSide),
                sinkSide.getOpposite());
        int moved = source == null || sink == null ? 0 :
                WorldInventories.transferFluid(source, sink, count, sourceTank);
        if (moved > 0) {
            context.pause(moved / (double) ConfigModules.get(ComputerConfig.class).transposerFluidTransferRate);
        }
        return new Object[] { moved > 0, moved };
    }
}
