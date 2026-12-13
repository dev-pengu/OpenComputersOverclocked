package io.pengudev.opencomputers.util;

import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.IntegrationConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Inventories and tanks in the world, through Forge's capabilities: of block entities, and of entities like chest
 * minecarts in the block's space. Used by components that move items and fluids, like the transposer.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class WorldInventories {

    public record Source(IItemHandler inventory, BlockPos pos, @Nullable BlockEntity blockEntity,
                         @Nullable Entity entity) {}

    public static @Nullable Source inventoryAt(Level level, BlockPos pos, @Nullable Direction side) {
        if (!level.isLoaded(pos)) {
            return null;
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity != null) {
            IItemHandler handler = blockEntity.getCapability(ForgeCapabilities.ITEM_HANDLER, side).resolve()
                    .orElse(null);
            if (handler != null) {
                return new Source(handler, pos, blockEntity, null);
            }
        }
        for (Entity entity : level.getEntities((Entity) null, new AABB(pos), Entity::isAlive)) {
            IItemHandler handler = entity.getCapability(ForgeCapabilities.ITEM_HANDLER, side).resolve().orElse(null);
            if (handler != null) {
                return new Source(handler, pos, null, entity);
            }
        }
        return null;
    }

    public static @Nullable IFluidHandler fluidHandlerAt(Level level, BlockPos pos, @Nullable Direction side) {
        if (!level.isLoaded(pos)) {
            return null;
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        return blockEntity == null ? null :
                blockEntity.getCapability(ForgeCapabilities.FLUID_HANDLER, side).resolve().orElse(null);
    }

    public static boolean mayInteract(Level level, Vec3 position, Source source, Direction face) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return true;
        }
        FakePlayer player = FakePlayerFactory.get(serverLevel,
                ConfigModules.get(IntegrationConfig.class).fakePlayerProfile());
        player.setPos(position);
        if (source.blockEntity() instanceof Container container && !container.stillValid(player)) {
            return false;
        }
        if (source.entity() != null) {
            return true;
        }
        PlayerInteractEvent.RightClickBlock event = new PlayerInteractEvent.RightClickBlock(player,
                InteractionHand.MAIN_HAND, source.pos(), new BlockHitResult(Vec3.atCenterOf(source.pos()), face,
                        source.pos(), false));
        MinecraftForge.EVENT_BUS.post(event);
        return !event.isCanceled() && event.getUseBlock() != Event.Result.DENY;
    }

    public static boolean haveSameItemType(ItemStack a, ItemStack b, boolean checkNBT) {
        return !a.isEmpty() && !b.isEmpty() && a.is(b.getItem()) &&
                (!checkNBT || Objects.equals(a.getTag(), b.getTag()));
    }

    public static boolean areEquivalent(ItemStack a, ItemStack b) {
        return !a.isEmpty() && !b.isEmpty() && a.getTags().anyMatch(b::is);
    }

    public static int transfer(IItemHandler source, IItemHandler sink, int limit) {
        for (int slot = 0; slot < source.getSlots(); slot++) {
            int moved = transfer(source, slot, sink, -1, limit);
            if (moved > 0) {
                return moved;
            }
        }
        return 0;
    }

    public static int transfer(IItemHandler source, int sourceSlot, IItemHandler sink, int sinkSlot, int limit) {
        if (limit <= 0) {
            return 0;
        }
        ItemStack extracted = source.extractItem(sourceSlot, limit, true);
        if (extracted.isEmpty()) {
            return 0;
        }
        ItemStack remainder = insert(sink, sinkSlot, extracted, true);
        int moved = extracted.getCount() - remainder.getCount();
        if (moved <= 0) {
            return 0;
        }
        ItemStack actual = source.extractItem(sourceSlot, moved, false);
        ItemStack left = insert(sink, sinkSlot, actual, false);
        if (!left.isEmpty()) {
            ItemStack back = source.insertItem(sourceSlot, left, false);
            if (!back.isEmpty()) {
                ItemHandlerHelper.insertItemStacked(source, back, false);
            }
        }
        return actual.getCount() - left.getCount();
    }

    private static ItemStack insert(IItemHandler sink, int slot, ItemStack stack, boolean simulate) {
        return slot >= 0 ? sink.insertItem(slot, stack, simulate) :
                ItemHandlerHelper.insertItemStacked(sink, stack, simulate);
    }

    public static int transferFluid(IFluidHandler source, IFluidHandler sink, int limit, int sourceTank) {
        if (limit <= 0) {
            return 0;
        }
        FluidStack fluid = sourceTank >= 0 && sourceTank < source.getTanks() ?
                source.getFluidInTank(sourceTank).copy() : FluidStack.EMPTY;
        FluidStack drained;
        if (fluid.isEmpty()) {
            drained = source.drain(limit, IFluidHandler.FluidAction.SIMULATE);
        } else {
            fluid.setAmount(limit);
            drained = source.drain(fluid, IFluidHandler.FluidAction.SIMULATE);
        }
        if (drained.isEmpty()) {
            return 0;
        }
        int filled = sink.fill(drained, IFluidHandler.FluidAction.SIMULATE);
        if (filled <= 0) {
            return 0;
        }
        FluidStack actual;
        if (fluid.isEmpty()) {
            actual = source.drain(filled, IFluidHandler.FluidAction.EXECUTE);
        } else {
            fluid.setAmount(filled);
            actual = source.drain(fluid, IFluidHandler.FluidAction.EXECUTE);
        }
        return sink.fill(actual, IFluidHandler.FluidAction.EXECUTE);
    }
}
