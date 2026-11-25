package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.event.RobotPlaceInAirEvent;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Packet;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.common.robot.Robot;
import io.pengudev.opencomputers.common.robot.RobotPlayer;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.config.module.RobotConfig;
import io.pengudev.opencomputers.server.fs.FileSystemAPIImpl;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.util.WorldInventories;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidTank;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * The {@code robot} component, in the robot's own network: the robot's energy buffer, and the robot API.
 * Sides are relative to the robot: 0 below, 1 above, 2 back, 3 front. It also brings the robot's ROM, with the
 * {@code robot} library.
 */
public class RobotComponent extends ManagedEnvironment implements DeviceInfo {

    private final Robot robot;
    private final @Nullable io.pengudev.opencomputers.api.network.ManagedEnvironment rom;

    public RobotComponent(Robot robot) {
        this.robot = robot;
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network)
                .withComponent("robot")
                .withConnector(ConfigModules.get(PowerConfig.class).robotBuffer)
                .create());
        var fileSystem = FileSystemAPIImpl.INSTANCE.fromClass(OpenComputers.class, Constants.MOD_ID,
                "lua/component/robot");
        rom = fileSystem == null ? null :
                FileSystemAPIImpl.INSTANCE.asManagedEnvironment(fileSystem, "robot", robot, null, 5);
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return Map.of(
                DeviceAttribute.Class, DeviceClass.System,
                DeviceAttribute.Description, "Robot",
                DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                DeviceAttribute.Product, "Caterpillar",
                DeviceAttribute.Capacity, String.valueOf(Robot.SIZE));
    }

    public void connectTo(Node machineNode) {
        if (node() == null) {
            return;
        }
        machineNode.connect(node());
        if (rom != null && rom.node() != null) {
            if (rom.node() instanceof Component component) {
                component.setVisibility(Visibility.Network);
            }
            node().connect(rom.node());
        }
    }

    public void disconnect() {
        if (rom != null && rom.node() != null) {
            rom.node().remove();
        }
        if (node() != null) {
            node().remove();
        }
    }

    private Connector connector() {
        return (Connector) node();
    }

    private RobotConfig config() {
        return ConfigModules.get(RobotConfig.class);
    }

    private Level level() {
        return robot.level();
    }

    private BlockPos position() {
        return robot.pos();
    }

    // ----------------------------------------------------------------------- //
    // Sides

    private static Direction checkSide(Arguments args, int n, Direction... allowed) {
        int value = args.checkInteger(n);
        if (value >= 0 && value < 6) {
            Direction side = Direction.from3DDataValue(value);
            for (Direction direction : allowed) {
                if (direction == side) {
                    return side;
                }
            }
        }
        throw new IllegalArgumentException("invalid side");
    }

    private Direction checkSideForAction(Arguments args, int n) {
        return robot.toGlobal(checkSide(args, n, Direction.SOUTH, Direction.UP, Direction.DOWN));
    }

    private Direction checkSideForMovement(Arguments args, int n) {
        return robot.toGlobal(checkSide(args, n, Direction.SOUTH, Direction.NORTH, Direction.UP, Direction.DOWN));
    }

    private Direction checkSideForFace(Arguments args, int n, Direction facing) {
        Direction local = robot.toLocal(facing);
        List<Direction> allowed = new ArrayList<>();
        for (Direction direction : Direction.values()) {
            if (direction != local.getOpposite()) {
                allowed.add(direction);
            }
        }
        return robot.toGlobal(checkSide(args, n, allowed.toArray(Direction[]::new)));
    }

    private List<Direction> sidesFor(Arguments args, Direction facing) {
        List<Direction> sides = new ArrayList<>();
        if (args.isInteger(1)) {
            sides.add(checkSideForFace(args, 1, facing));
        } else {
            sides.add(facing);
            for (Direction side : Direction.values()) {
                if (side != facing && side != facing.getOpposite()) {
                    sides.add(side);
                }
            }
        }
        return sides;
    }

    private RobotPlayer rotatedPlayer(Direction facing, Direction side) {
        RobotPlayer player = (RobotPlayer) robot.player();
        player.updatePosition(facing, side);
        return player;
    }

    private void onWorldInteraction(Context context, double duration) {
        context.pause(duration);
        robot.animateSwing(duration);
    }

    // ----------------------------------------------------------------------- //
    // What's around

    private @Nullable Entity closestEntity(Direction side, Class<? extends Entity> type) {
        BlockPos pos = position().relative(side);
        Vec3 center = Vec3.atCenterOf(position());
        return level().getEntitiesOfClass(type, new AABB(pos), Entity::isAlive).stream()
                .min(Comparator.comparingDouble(entity -> entity.distanceToSqr(center))).orElse(null);
    }

    private @Nullable Entity closestBlockingEntity(Direction side) {
        Entity entity = closestEntity(side, Entity.class);
        return entity instanceof LivingEntity || entity instanceof AbstractMinecart ? entity : null;
    }

    private boolean isBreakCanceled(BlockPos pos, BlockState state) {
        return MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level(), pos, state, robot.player()));
    }

    private Object[] blockContent(Direction side) {
        if (closestBlockingEntity(side) != null) {
            return new Object[] { true, "entity" };
        }
        BlockPos pos = position().relative(side);
        BlockState state = level().getBlockState(pos);
        if (state.isAir()) {
            return new Object[] { false, "air" };
        }
        if (!state.getFluidState().isEmpty() && state.getCollisionShape(level(), pos).isEmpty()) {
            return new Object[] { isBreakCanceled(pos, state), "liquid" };
        }
        if (state.canBeReplaced()) {
            return new Object[] { isBreakCanceled(pos, state), "replaceable" };
        }
        if (state.getCollisionShape(level(), pos).isEmpty()) {
            return new Object[] { true, "passable" };
        }
        return new Object[] { true, "solid" };
    }

    private @Nullable HitResult pick(RobotPlayer player, double range) {
        Direction facing = player.facing();
        Direction side = player.side();
        Vec3 origin = Vec3.atCenterOf(position()).add(facing.getStepX() * 0.5, facing.getStepY() * 0.5,
                facing.getStepZ() * 0.5);
        Vec3 blockCenter = origin.add(facing.getStepX() * 0.51, facing.getStepY() * 0.51, facing.getStepZ() * 0.51);
        Vec3 target = blockCenter.add(side.getStepX() * range, side.getStepY() * range, side.getStepZ() * range);
        BlockHitResult hit = level().clip(new ClipContext(origin, target, ClipContext.Block.OUTLINE,
                ClipContext.Fluid.NONE, player));
        Entity entity = closestEntity(facing, Entity.class);
        if (entity instanceof LivingEntity || entity instanceof AbstractMinecart) {
            if (hit.getType() == HitResult.Type.MISS ||
                    player.position().distanceTo(hit.getLocation()) > player.distanceTo(entity)) {
                return new net.minecraft.world.phys.EntityHitResult(entity);
            }
        }
        return hit.getType() == HitResult.Type.MISS ? null : hit;
    }

    private boolean canPlaceInAir() {
        RobotPlaceInAirEvent event = new RobotPlaceInAirEvent(robot);
        MinecraftForge.EVENT_BUS.post(event);
        return event.isAllowed();
    }

    // ----------------------------------------------------------------------- //
    // Robot

    @Callback(doc = "function():string -- Get the name of the agent.")
    public Object[] name(Context context, Arguments args) {
        return new Object[] { robot.name() };
    }

    @Callback(doc = "function():number -- Get the current color of the activity light as an integer encoded RGB value (0xRRGGBB).")
    public Object[] getLightColor(Context context, Arguments args) {
        return new Object[] { robot.data().lightColor };
    }

    @Callback(doc = "function(value:number):number -- Set the color of the activity light to the specified integer encoded RGB value (0xRRGGBB).")
    public Object[] setLightColor(Context context, Arguments args) {
        robot.setLightColor(args.checkInteger(0));
        context.pause(0.1);
        return new Object[] { robot.data().lightColor };
    }

    @Callback(doc = "function():number -- Get the durability of the currently equipped tool.")
    public Object[] durability(Context context, Arguments args) {
        ItemStack tool = robot.equipment().get(0);
        if (tool.isEmpty()) {
            return new Object[] { null, "no tool equipped" };
        }
        if (!tool.isDamageableItem()) {
            return new Object[] { null, "tool cannot be damaged" };
        }
        return new Object[] { (tool.getMaxDamage() - tool.getDamageValue()) / (double) tool.getMaxDamage() };
    }

    @Callback(doc = "function(direction:number):boolean -- Move in the specified direction.")
    public Object[] move(Context context, Arguments args) {
        Direction direction = checkSideForMovement(args, 0);
        if (robot.animation().isMoving()) {
            return new Object[] { null, "already moving" };
        }
        Object[] content = blockContent(direction);
        if ((Boolean) content[0]) {
            context.pause(0.4);
            crit(direction);
            return new Object[] { null, content[1] };
        }
        double cost = ConfigModules.get(PowerConfig.class).robotMoveCost;
        if (!connector().tryChangeBuffer(-cost)) {
            return new Object[] { null, "not enough energy" };
        }
        if (robot.move(direction)) {
            context.pause(RobotConfig.delay(config().moveDelay));
            return new Object[] { true };
        }
        connector().changeBuffer(cost);
        context.pause(0.4);
        crit(direction);
        return new Object[] { null, "impossible move" };
    }

    private void crit(Direction direction) {
        if (level() instanceof ServerLevel level) {
            Vec3 at = Vec3.atCenterOf(position()).add(direction.getStepX() * 0.5, direction.getStepY() * 0.5,
                    direction.getStepZ() * 0.5);
            level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 8, 0.25, 0.25, 0.25, 0);
        }
    }

    @Callback(doc = "function(clockwise:boolean):boolean -- Rotate in the specified direction.")
    public Object[] turn(Context context, Arguments args) {
        boolean clockwise = args.checkBoolean(0);
        if (!connector().tryChangeBuffer(-ConfigModules.get(PowerConfig.class).robotTurnCost)) {
            return new Object[] { null, "not enough energy" };
        }
        robot.turn(clockwise);
        context.pause(RobotConfig.delay(config().turnDelay));
        return new Object[] { true };
    }

    // ----------------------------------------------------------------------- //
    // World

    @Callback(doc = "function(side:number):boolean, string -- Checks the contents of the block on the specified sides and returns the findings.")
    public Object[] detect(Context context, Arguments args) {
        return blockContent(checkSideForAction(args, 0));
    }

    @Callback(doc = "function(side:number[, face:number=side[, sneaky:boolean=false]]):boolean, string -- Perform a 'left click' towards the specified side. The `face' allows a more precise click calibration, and is relative to the targeted blockspace.")
    public Object[] swing(Context context, Arguments args) {
        Direction facing = checkSideForAction(args, 0);
        boolean sneaky = args.isBoolean(2) && args.checkBoolean(2);
        double swingDelay = RobotConfig.delay(config().swingDelay);
        String reason = null;
        for (Direction side : sidesFor(args, facing)) {
            RobotPlayer player = rotatedPlayer(facing, side);
            player.setShiftKeyDown(sneaky);
            Object[] result;
            HitResult hit = pick(player, config().swingRange);
            if (hit instanceof net.minecraft.world.phys.EntityHitResult entityHit) {
                player.attackWithTool(entityHit.getEntity());
                onWorldInteraction(context, swingDelay);
                result = new Object[] { true, "entity" };
            } else if (hit instanceof BlockHitResult blockHit) {
                double time = player.clickBlock(blockHit.getBlockPos(), blockHit.getDirection());
                if (time > 0) {
                    onWorldInteraction(context, time);
                }
                result = new Object[] { time > 0, "block" };
            } else {
                Entity entity = closestEntity(facing, LivingEntity.class);
                if (entity != null) {
                    player.attackWithTool(entity);
                    onWorldInteraction(context, swingDelay);
                    result = new Object[] { true, "entity" };
                } else if (extinguishFire(facing)) {
                    onWorldInteraction(context, swingDelay);
                    result = new Object[] { true, "fire" };
                } else {
                    result = new Object[] { false, "air" };
                }
            }
            player.setShiftKeyDown(false);
            if ((Boolean) result[0]) {
                return result;
            }
            if (reason == null) {
                reason = (String) result[1];
            }
        }
        if ((Boolean) blockContent(facing)[0]) {
            BlockPos pos = position().relative(facing);
            RobotPlayer player = rotatedPlayer(facing, facing);
            player.setShiftKeyDown(sneaky);
            double time = player.clickBlock(pos, facing.getOpposite());
            player.setShiftKeyDown(false);
            if (time > 0) {
                onWorldInteraction(context, time);
            }
            return new Object[] { time > 0, "block" };
        }
        return new Object[] { false, reason };
    }

    private boolean extinguishFire(Direction side) {
        BlockPos pos = position().relative(side);
        if (level().getBlockState(pos).is(BlockTags.FIRE)) {
            level().removeBlock(pos, false);
            return true;
        }
        return false;
    }

    @Callback(doc = "function(side:number[, face:number=side[, sneaky:boolean=false[, duration:number=0]]]):boolean, string -- Perform a 'right click' towards the specified side. The `face' allows a more precise click calibration, and is relative to the targeted blockspace.")
    public Object[] use(Context context, Arguments args) {
        Direction facing = checkSideForAction(args, 0);
        boolean sneaky = args.isBoolean(2) && args.checkBoolean(2);
        double duration = args.isDouble(3) ? args.checkDouble(3) : 0;
        double useDelay = RobotConfig.delay(config().useDelay);
        for (Direction side : sidesFor(args, facing)) {
            RobotPlayer player = rotatedPlayer(facing, side);
            player.setShiftKeyDown(sneaky);
            Object[] result = null;
            HitResult hit = pick(player, config().useAndPlaceRange);
            if (hit instanceof net.minecraft.world.phys.EntityHitResult entityHit &&
                    player.interactWith(entityHit.getEntity())) {
                result = new Object[] { true, "item_interacted" };
            } else if (hit instanceof BlockHitResult blockHit) {
                result = activationResult(player.activateBlockOrUseItem(blockHit, duration));
            } else {
                RobotPlayer.Activation activation = RobotPlayer.Activation.NONE;
                if (canPlaceInAir()) {
                    activation = player.activateBlockOrUseItem(placeHit(facing), duration);
                }
                if (activation == RobotPlayer.Activation.NONE) {
                    result = player.useEquippedItem(duration) ? new Object[] { true, "item_used" } :
                            new Object[] { false, "air" };
                } else {
                    result = activationResult(activation);
                }
            }
            player.setShiftKeyDown(false);
            if (result != null && (Boolean) result[0]) {
                onWorldInteraction(context, useDelay);
                return result;
            }
        }
        return new Object[] { false };
    }

    private static Object[] activationResult(RobotPlayer.Activation activation) {
        return switch (activation) {
            case BLOCK_ACTIVATED -> new Object[] { true, "block_activated" };
            case ITEM_PLACED -> new Object[] { true, "item_placed" };
            case ITEM_USED -> new Object[] { true, "item_used" };
            default -> new Object[] { false, "" };
        };
    }

    /** Clicking the robot's own block, towards the side: placing there, in the air. */
    private BlockHitResult placeHit(Direction facing) {
        Vec3 at = Vec3.atCenterOf(position()).add(facing.getStepX() * 0.5, facing.getStepY() * 0.5,
                facing.getStepZ() * 0.5);
        return new BlockHitResult(at, facing, position(), false);
    }

    @Callback(doc = "function(side:number[, face:number=side[, sneaky:boolean=false]]):boolean -- Place a block towards the specified side. The `face' allows a more precise click calibration, and is relative to the targeted blockspace.")
    public Object[] place(Context context, Arguments args) {
        Direction facing = checkSideForAction(args, 0);
        boolean sneaky = args.isBoolean(2) && args.checkBoolean(2);
        int slot = robot.selectedSlot();
        if (robot.inventorySize() == 0 || robot.main().get(slot).isEmpty()) {
            return new Object[] { null, "nothing selected" };
        }
        for (Direction side : sidesFor(args, facing)) {
            RobotPlayer player = rotatedPlayer(facing, side);
            player.setShiftKeyDown(sneaky);
            HitResult hit = pick(player, config().useAndPlaceRange);
            boolean placed = false;
            if (hit instanceof BlockHitResult blockHit) {
                placed = player.placeBlock(slot, blockHit);
            } else if (hit == null && canPlaceInAir() && closestEntity(facing, Entity.class) == null) {
                placed = player.placeBlock(slot, placeHit(facing));
            }
            player.setShiftKeyDown(false);
            if (placed) {
                onWorldInteraction(context, RobotConfig.delay(config().placeDelay));
                return new Object[] { true };
            }
        }
        return new Object[] { false };
    }

    // ----------------------------------------------------------------------- //
    // Inventory

    private int checkSlot(Arguments args, int n) {
        int slot = args.checkInteger(n) - 1;
        if (slot < 0 || slot >= robot.inventorySize()) {
            throw new IllegalArgumentException("invalid slot");
        }
        return slot;
    }

    private int optSlot(Arguments args, int n) {
        return args.count() > n && args.checkAny(n) != null ? checkSlot(args, n) : robot.selectedSlot();
    }

    private static int optItemCount(Arguments args, int n) {
        int count = args.optInteger(n, 64);
        if (count < 0 || count > 64) {
            throw new IllegalArgumentException("invalid count");
        }
        return count;
    }

    private ItemStack stackIn(int slot) {
        return slot >= 0 && slot < robot.inventorySize() ? robot.main().get(slot) : ItemStack.EMPTY;
    }

    private void setStack(int slot, ItemStack stack) {
        robot.setItem(Robot.EQUIPMENT_SLOTS + slot, stack.isEmpty() ? ItemStack.EMPTY : stack);
    }

    @Callback(doc = "function():number -- The size of this device's internal inventory.")
    public Object[] inventorySize(Context context, Arguments args) {
        return new Object[] { robot.inventorySize() };
    }

    @Callback(doc = "function([slot:number]):number -- Get the currently selected slot; set the selected slot if specified.")
    public Object[] select(Context context, Arguments args) {
        if (robot.inventorySize() == 0) {
            return new Object[] { 0 };
        }
        robot.setSelectedSlot(optSlot(args, 0));
        return new Object[] { robot.selectedSlot() + 1 };
    }

    @Callback(direct = true,
              doc = "function([slot:number]):number -- Get the number of items in the specified slot, otherwise in the selected slot.")
    public Object[] count(Context context, Arguments args) {
        return new Object[] { stackIn(optSlot(args, 0)).getCount() };
    }

    @Callback(direct = true,
              doc = "function([slot:number]):number -- Get the remaining space in the specified slot, otherwise in the selected slot.")
    public Object[] space(Context context, Arguments args) {
        ItemStack stack = stackIn(optSlot(args, 0));
        return new Object[] { stack.isEmpty() ? 64 : Math.min(64, stack.getMaxStackSize()) - stack.getCount() };
    }

    @Callback(doc = "function(otherSlot:number[, checkNBT:boolean=false]):boolean -- Compare the contents of the selected slot to the contents of the specified slot.")
    public Object[] compareTo(Context context, Arguments args) {
        ItemStack a = stackIn(robot.selectedSlot());
        ItemStack b = stackIn(checkSlot(args, 0));
        return new Object[] { a.isEmpty() && b.isEmpty() ||
                !a.isEmpty() && !b.isEmpty() && WorldInventories.haveSameItemType(a, b, args.optBoolean(1, false)) };
    }

    @Callback(doc = "function(toSlot:number[, amount:number]):boolean -- Move up to the specified amount of items from the selected slot into the specified slot.")
    public Object[] transferTo(Context context, Arguments args) {
        int slot = checkSlot(args, 0);
        int count = optItemCount(args, 1);
        int selected = robot.selectedSlot();
        if (slot == selected || count == 0) {
            return new Object[] { true };
        }
        ItemStack from = stackIn(selected);
        ItemStack to = stackIn(slot);
        if (from.isEmpty()) {
            return new Object[] { false };
        }
        if (to.isEmpty()) {
            setStack(slot, from.split(Math.min(count, from.getCount())));
            setStack(selected, from);
            return new Object[] { true };
        }
        if (WorldInventories.haveSameItemType(from, to, true)) {
            int amount = Math.min(count, Math.min(Math.min(64, to.getMaxStackSize()) - to.getCount(), from.getCount()));
            if (amount <= 0) {
                return new Object[] { false };
            }
            from.shrink(amount);
            to.grow(amount);
            setStack(selected, from);
            setStack(slot, to);
            return new Object[] { true };
        }
        if (count >= from.getCount()) {
            setStack(slot, from);
            setStack(selected, to);
            return new Object[] { true };
        }
        return new Object[] { false };
    }

    // ----------------------------------------------------------------------- //
    // Inventory and world

    @Callback(doc = "function(side:number[, fuzzy:boolean=false]):boolean -- Compare the block on the specified side with the one in the selected slot. Returns true if equal.")
    public Object[] compare(Context context, Arguments args) {
        Direction side = checkSideForAction(args, 0);
        ItemStack stack = stackIn(robot.selectedSlot());
        return new Object[] { stack.getItem() instanceof BlockItem item &&
                level().getBlockState(position().relative(side)).is(item.getBlock()) };
    }

    private @Nullable IItemHandler inventoryOn(Direction side) {
        BlockPos pos = position().relative(side);
        WorldInventories.Source source = WorldInventories.inventoryAt(level(), pos, side.getOpposite());
        return source != null && WorldInventories.mayInteract(level(), Vec3.atCenterOf(position()), source,
                side.getOpposite()) ? source.inventory() : null;
    }

    @Callback(doc = "function(side:number[, count:number=64]):boolean -- Drops items from the selected slot towards the specified side.")
    public Object[] drop(Context context, Arguments args) {
        Direction facing = checkSideForAction(args, 0);
        int count = optItemCount(args, 1);
        int selected = robot.selectedSlot();
        ItemStack stack = stackIn(selected);
        if (stack.isEmpty()) {
            return new Object[] { false };
        }
        IItemHandler inventory = inventoryOn(facing);
        if (inventory != null) {
            ItemStack offered = stack.copyWithCount(Math.min(count, stack.getCount()));
            ItemStack rest = ItemHandlerHelper.insertItemStacked(inventory, offered, false);
            int moved = offered.getCount() - rest.getCount();
            if (moved <= 0) {
                return new Object[] { false, "inventory full" };
            }
            stack.shrink(moved);
            setStack(selected, stack);
        } else {
            ItemStack dropped = stack.split(Math.min(count, stack.getCount()));
            setStack(selected, stack);
            robot.spawnStack(dropped, facing);
        }
        context.pause(RobotConfig.delay(config().dropDelay));
        return new Object[] { true };
    }

    @Callback(doc = "function(side:number[, count:number=64]):boolean -- Suck up items from the specified side.")
    public Object[] suck(Context context, Arguments args) {
        Direction facing = checkSideForAction(args, 0);
        int count = optItemCount(args, 1);
        int extracted = 0;
        IItemHandler inventory = inventoryOn(facing);
        if (inventory != null) {
            for (int slot = 0; slot < inventory.getSlots() && extracted == 0; slot++) {
                ItemStack taken = inventory.extractItem(slot, count, false);
                if (taken.isEmpty()) {
                    continue;
                }
                int size = taken.getCount();
                ItemStack rest = robot.insert(taken);
                if (!rest.isEmpty()) {
                    robot.spawnStack(inventory.insertItem(slot, rest, false), null);
                }
                extracted = size - rest.getCount();
            }
        }
        if (extracted <= 0) {
            BlockPos pos = position().relative(facing);
            for (ItemEntity item : level().getEntitiesOfClass(ItemEntity.class, new AABB(pos))) {
                if (!item.isAlive() || item.hasPickUpDelay()) {
                    continue;
                }
                int size = item.getItem().getCount();
                ItemStack rest = robot.insert(item.getItem().copy());
                if (rest.isEmpty()) {
                    item.discard();
                } else {
                    item.setItem(rest);
                }
                extracted = size - rest.getCount();
                if (extracted > 0) {
                    break;
                }
            }
        }
        if (extracted <= 0) {
            return new Object[] { false };
        }
        context.pause(RobotConfig.delay(config().suckDelay));
        return new Object[] { extracted };
    }

    // ----------------------------------------------------------------------- //
    // Tanks

    private int checkTank(Arguments args, int n) {
        int tank = args.checkInteger(n) - 1;
        if (tank < 0 || tank >= robot.tank().tankCount()) {
            throw new IllegalArgumentException("invalid tank index");
        }
        return tank;
    }

    private int optTank(Arguments args, int n) {
        return args.count() > n && args.checkAny(n) != null ? checkTank(args, n) : robot.selectedTank();
    }

    private static int optFluidCount(Arguments args, int n) {
        return Math.max(0, args.optInteger(n, 1000));
    }

    private @Nullable IFluidTank tank(int index) {
        return robot.tank().getFluidTank(index);
    }

    private FluidStack fluidIn(int index) {
        IFluidTank tank = tank(index);
        return tank == null ? FluidStack.EMPTY : tank.getFluid();
    }

    @Callback(doc = "function():number -- The number of tanks installed in the device.")
    public Object[] tankCount(Context context, Arguments args) {
        return new Object[] { robot.tank().tankCount() };
    }

    @Callback(doc = "function([index:number]):number -- Select a tank and/or get the number of the currently selected tank.")
    public Object[] selectTank(Context context, Arguments args) {
        if (args.count() > 0 && args.checkAny(0) != null) {
            robot.setSelectedTank(checkTank(args, 0));
        }
        return new Object[] { robot.selectedTank() + 1 };
    }

    @Callback(direct = true,
              doc = "function([index:number]):number -- Get the fluid amount in the specified or selected tank.")
    public Object[] tankLevel(Context context, Arguments args) {
        return new Object[] { fluidIn(optTank(args, 0)).getAmount() };
    }

    @Callback(direct = true,
              doc = "function([index:number]):number -- Get the remaining fluid capacity in the specified or selected tank.")
    public Object[] tankSpace(Context context, Arguments args) {
        IFluidTank tank = tank(optTank(args, 0));
        return new Object[] { tank == null ? 0 : tank.getCapacity() - tank.getFluidAmount() };
    }

    @Callback(doc = "function(index:number):boolean -- Compares the fluids in the selected and the specified tank. Returns true if equal.")
    public Object[] compareFluidTo(Context context, Arguments args) {
        FluidStack a = fluidIn(robot.selectedTank());
        FluidStack b = fluidIn(checkTank(args, 0));
        return new Object[] { a.isEmpty() && b.isEmpty() || a.isFluidEqual(b) };
    }

    @Callback(doc = "function(index:number[, count:number=1000]):boolean -- Move the specified amount of fluid from the selected tank into the specified tank.")
    public Object[] transferFluidTo(Context context, Arguments args) {
        int index = checkTank(args, 0);
        int count = optFluidCount(args, 1);
        if (index == robot.selectedTank() || count == 0) {
            return new Object[] { true };
        }
        IFluidTank from = tank(robot.selectedTank());
        IFluidTank to = tank(index);
        if (from == null || to == null) {
            return new Object[] { null, "invalid index" };
        }
        FluidStack drained = from.drain(count, IFluidHandler.FluidAction.SIMULATE);
        int transferred = to.fill(drained, IFluidHandler.FluidAction.EXECUTE);
        if (transferred > 0) {
            from.drain(transferred, IFluidHandler.FluidAction.EXECUTE);
            return new Object[] { true };
        }
        if (count >= from.getFluidAmount() && to.getCapacity() >= from.getFluidAmount() &&
                from.getCapacity() >= to.getFluidAmount()) {
            FluidStack swap = to.drain(to.getFluidAmount(), IFluidHandler.FluidAction.EXECUTE);
            to.fill(from.drain(from.getFluidAmount(), IFluidHandler.FluidAction.EXECUTE),
                    IFluidHandler.FluidAction.EXECUTE);
            from.fill(swap, IFluidHandler.FluidAction.EXECUTE);
            return new Object[] { true };
        }
        return new Object[] { null, "incompatible or no fluid" };
    }

    private @Nullable IFluidHandler fluidHandlerOn(Direction side) {
        return WorldInventories.fluidHandlerAt(level(), position().relative(side), side.getOpposite());
    }

    @Callback(doc = "function(side:number [, tank:number]):boolean -- Compare the fluid in the selected tank with the fluid in the specified tank on the specified side. Returns true if equal.")
    public Object[] compareFluid(Context context, Arguments args) {
        Direction side = checkSideForAction(args, 0);
        FluidStack stack = fluidIn(robot.selectedTank());
        IFluidHandler handler = fluidHandlerOn(side);
        if (stack.isEmpty() || handler == null) {
            return new Object[] { false };
        }
        if (args.count() > 1 && args.checkAny(1) != null) {
            int tank = args.checkInteger(1) - 1;
            if (tank < 0 || tank >= handler.getTanks()) {
                throw new IllegalArgumentException("invalid tank index");
            }
            return new Object[] { stack.isFluidEqual(handler.getFluidInTank(tank)) };
        }
        for (int i = 0; i < handler.getTanks(); i++) {
            if (stack.isFluidEqual(handler.getFluidInTank(i))) {
                return new Object[] { true };
            }
        }
        return new Object[] { false };
    }

    @Callback(doc = "function(side:boolean[, amount:number=1000]):boolean, number or string -- Drains the specified amount of fluid from the specified side. Returns the amount drained, or an error message.")
    public Object[] drain(Context context, Arguments args) {
        Direction side = checkSideForAction(args, 0);
        int count = optFluidCount(args, 1);
        IFluidTank tank = tank(robot.selectedTank());
        if (tank == null) {
            return new Object[] { null, "no tank selected" };
        }
        int amount = Math.min(count, tank.getCapacity() - tank.getFluidAmount());
        if (count >= 1 && amount <= 0) {
            return new Object[] { null, "tank is full" };
        }
        IFluidHandler handler = fluidHandlerOn(side);
        if (handler == null) {
            return new Object[] { null, "incompatible or no fluid" };
        }
        FluidStack drained = tank.getFluid().isEmpty() ?
                handler.drain(amount, IFluidHandler.FluidAction.SIMULATE) :
                handler.drain(new FluidStack(tank.getFluid(), amount), IFluidHandler.FluidAction.SIMULATE);
        int filled = tank.fill(drained, IFluidHandler.FluidAction.SIMULATE);
        if (filled <= 0 && amount > 0) {
            return new Object[] { null, "incompatible or no fluid" };
        }
        FluidStack taken = handler.drain(new FluidStack(drained, filled), IFluidHandler.FluidAction.EXECUTE);
        return new Object[] { true, tank.fill(taken, IFluidHandler.FluidAction.EXECUTE) };
    }

    @Callback(doc = "function(side:number[, amount:number=1000]):boolean, number of string -- Eject the specified amount of fluid to the specified side. Returns the amount ejected or an error message.")
    public Object[] fill(Context context, Arguments args) {
        Direction side = checkSideForAction(args, 0);
        int count = optFluidCount(args, 1);
        IFluidTank tank = tank(robot.selectedTank());
        if (tank == null) {
            return new Object[] { null, "no tank selected" };
        }
        int amount = Math.min(count, tank.getFluidAmount());
        if (count >= 1 && amount <= 0) {
            return new Object[] { null, "tank is empty" };
        }
        IFluidHandler handler = fluidHandlerOn(side);
        if (handler == null) {
            return new Object[] { null, "no space" };
        }
        int filled = handler.fill(new FluidStack(tank.getFluid(), amount), IFluidHandler.FluidAction.EXECUTE);
        if (filled <= 0 && amount > 0) {
            return new Object[] { null, "incompatible or no fluid" };
        }
        tank.drain(filled, IFluidHandler.FluidAction.EXECUTE);
        return new Object[] { true, filled };
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void onMessage(Message message) {
        super.onMessage(message);
        if (message.name().equals("network.message") && robot.machine() != null &&
                message.source() != robot.machine().node() && message.data().length == 1 &&
                message.data()[0] instanceof Packet packet && robot.proxy().node() != null) {
            robot.proxy().node().sendToReachable(message.name(), packet);
        }
    }

    @Override
    public void load(CompoundTag nbt) {
        super.load(nbt);
        if (rom != null) {
            rom.load(nbt.getCompound("romRobot"));
        }
    }

    @Override
    public void save(CompoundTag nbt) {
        super.save(nbt);
        if (rom != null) {
            CompoundTag romTag = new CompoundTag();
            rom.save(romTag);
            nbt.put("romRobot", romTag);
        }
    }
}
