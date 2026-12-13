package io.pengudev.opencomputers.integration.vanilla;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.driver.SidedBlock;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.IntegrationConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.Nameable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.items.IItemHandler;

import org.jetbrains.annotations.Nullable;

/**
 * Inventories, of any block with an item handler, if enabled in the config.
 */
public final class DriverInventory implements SidedBlock {

    static @Nullable IItemHandler handler(Level level, BlockPos pos, Direction side) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        return blockEntity == null ? null :
                blockEntity.getCapability(ForgeCapabilities.ITEM_HANDLER, side).resolve().orElse(null);
    }

    @Override
    public boolean worksWith(Level level, BlockPos pos, Direction side) {
        return ConfigModules.get(IntegrationConfig.class).enableInventoryDriver && handler(level, pos, side) != null;
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        return level instanceof ServerLevel serverLevel ? new Environment(serverLevel, pos, side) : null;
    }

    public static final class Environment extends ManagedBlockEntityEnvironment<BlockPos> {

        private final ServerLevel level;
        private final Direction side;

        public Environment(ServerLevel level, BlockPos pos, Direction side) {
            super(pos, "inventory");
            this.level = level;
            this.side = side;
        }

        private IItemHandler inventory() throws Exception {
            IItemHandler handler = handler(level, target, side);
            if (handler == null) {
                throw new Exception(ErrorMessage.INVENTORY_IS_GONE);
            }
            return handler;
        }

        private boolean notPermitted() {
            FakePlayer player = FakePlayerFactory.get(level,
                    ConfigModules.get(IntegrationConfig.class).fakePlayerProfile());
            Vec3 center = Vec3.atCenterOf(target);
            player.setPos(center);
            PlayerInteractEvent.RightClickBlock event = new PlayerInteractEvent.RightClickBlock(player,
                    InteractionHand.MAIN_HAND, target, new BlockHitResult(center, side, target, false));
            MinecraftForge.EVENT_BUS.post(event);
            if (event.isCanceled() || event.getUseBlock() == Event.Result.DENY) {
                return true;
            }
            return level.getBlockEntity(target) instanceof Container container && !container.stillValid(player);
        }

        private static Object[] denied() {
            return new Object[] { null, ErrorMessage.PERMISSION_DENIED };
        }

        private int checkSlot(IItemHandler inventory, Arguments args, int index) {
            int slot = args.checkInteger(index) - 1;
            if (slot < 0 || slot >= inventory.getSlots()) {
                throw new IllegalArgumentException(ErrorMessage.SLOT_INDEX_OUT_OF_BOUNDS);
            }
            return slot;
        }

        @Callback(doc = "function():string -- Get the name of this inventory.")
        public Object[] getInventoryName(Context context, Arguments args) throws Exception {
            inventory();
            if (notPermitted()) {
                return denied();
            }
            BlockEntity blockEntity = level.getBlockEntity(target);
            String name = blockEntity instanceof Nameable nameable ? nameable.getName().getString() :
                    level.getBlockState(target).getBlock().getName().getString();
            return new Object[] { name };
        }

        @Callback(doc = "function():number -- Get the number of slots in this inventory.")
        public Object[] getInventorySize(Context context, Arguments args) throws Exception {
            IItemHandler inventory = inventory();
            return notPermitted() ? denied() : new Object[] { inventory.getSlots() };
        }

        @Callback(doc = "function(slot:number):number -- Get the stack size of the item stack in the specified slot.")
        public Object[] getSlotStackSize(Context context, Arguments args) throws Exception {
            IItemHandler inventory = inventory();
            if (notPermitted()) {
                return denied();
            }
            return new Object[] { inventory.getStackInSlot(checkSlot(inventory, args, 0)).getCount() };
        }

        @Callback(doc = "function(slot:number):number -- Get the maximum stack size of the item stack in the specified slot.")
        public Object[] getSlotMaxStackSize(Context context, Arguments args) throws Exception {
            IItemHandler inventory = inventory();
            if (notPermitted()) {
                return denied();
            }
            int slot = checkSlot(inventory, args, 0);
            ItemStack stack = inventory.getStackInSlot(slot);
            int limit = inventory.getSlotLimit(slot);
            return new Object[] { stack.isEmpty() ? limit : Math.min(limit, stack.getMaxStackSize()) };
        }

        @Callback(doc = "function(slotA:number, slotB:number):boolean -- Compare the two item stacks in the specified slots for equality.")
        public Object[] compareStacks(Context context, Arguments args) throws Exception {
            IItemHandler inventory = inventory();
            if (notPermitted()) {
                return denied();
            }
            int slotA = checkSlot(inventory, args, 0);
            int slotB = checkSlot(inventory, args, 1);
            ItemStack stackA = inventory.getStackInSlot(slotA);
            ItemStack stackB = inventory.getStackInSlot(slotB);
            return new Object[] { slotA == slotB || stackA.isEmpty() && stackB.isEmpty() ||
                    !stackA.isEmpty() && !stackB.isEmpty() && ItemStack.isSameItem(stackA, stackB) };
        }

        @Callback(doc = "function(slotA:number, slotB:number[, count:number=math.huge]):boolean -- Move up to the specified number of items from the first specified slot to the second.")
        public Object[] transferStack(Context context, Arguments args) throws Exception {
            IItemHandler inventory = inventory();
            if (notPermitted()) {
                return denied();
            }
            int slotA = checkSlot(inventory, args, 0);
            int slotB = checkSlot(inventory, args, 1);
            int count = Math.max(0, args.count() > 2 && args.checkAny(2) != null ? args.checkInteger(2) : 64);
            if (slotA == slotB || count == 0) {
                return new Object[] { true };
            }
            ItemStack stackA = inventory.getStackInSlot(slotA);
            ItemStack stackB = inventory.getStackInSlot(slotB);
            if (stackA.isEmpty()) {
                return new Object[] { false };
            }
            if (stackB.isEmpty() || ItemStack.isSameItemSameTags(stackA, stackB)) {
                ItemStack extracted = inventory.extractItem(slotA, count, true);
                ItemStack remainder = inventory.insertItem(slotB, extracted, true);
                int amount = extracted.getCount() - remainder.getCount();
                if (amount <= 0) {
                    return new Object[] { false };
                }
                inventory.insertItem(slotB, inventory.extractItem(slotA, amount, false), false);
                return new Object[] { true };
            }
            if (count >= stackA.getCount() && level.getBlockEntity(target) instanceof Container container &&
                    slotA < container.getContainerSize() && slotB < container.getContainerSize()) {
                container.setItem(slotB, stackA.copy());
                container.setItem(slotA, stackB.copy());
                container.setChanged();
                return new Object[] { true };
            }
            return new Object[] { false };
        }

        @Callback(doc = "function(slot:number):table -- Get a description of the item stack in the specified slot.")
        public Object[] getStackInSlot(Context context, Arguments args) throws Exception {
            if (!ConfigModules.get(IntegrationConfig.class).allowItemStackInspection) {
                return new Object[] { null, ErrorMessage.NOT_ENABLED_IN_CONFIG };
            }
            IItemHandler inventory = inventory();
            if (notPermitted()) {
                return denied();
            }
            ItemStack stack = inventory.getStackInSlot(checkSlot(inventory, args, 0));
            return new Object[] { stack.isEmpty() ? null : stack.copy() };
        }

        @Callback(doc = "function():table -- Get a list of descriptions for all item stacks in this inventory.")
        public Object[] getAllStacks(Context context, Arguments args) throws Exception {
            if (!ConfigModules.get(IntegrationConfig.class).allowItemStackInspection) {
                return new Object[] { null, ErrorMessage.NOT_ENABLED_IN_CONFIG };
            }
            IItemHandler inventory = inventory();
            if (notPermitted()) {
                return denied();
            }
            java.util.Map<Integer, Object> stacks = new java.util.HashMap<>();
            for (int slot = 0; slot < inventory.getSlots(); slot++) {
                ItemStack stack = inventory.getStackInSlot(slot);
                stacks.put(slot + 1, stack.isEmpty() ? java.util.Map.of() : stack.copy());
            }
            return new Object[] { stacks };
        }
    }
}
