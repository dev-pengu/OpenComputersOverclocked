package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.internal.Agent;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.prefab.AbstractValue;
import io.pengudev.opencomputers.common.blockentity.RobotBlockEntity;
import io.pengudev.opencomputers.common.entity.DroneEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraftforge.server.ServerLifecycleHooks;

import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * One trade of a merchant, as seen by user code. It finds its robot or drone and merchant again after loading, by
 * the robot's position or the drone's UUID, and the merchant's UUID.
 */
public final class Trade extends AbstractValue {

    private @Nullable EnvironmentHost host;
    private @Nullable Entity merchant;
    private int recipeId = -1;
    private int merchantId = -1;

    private @Nullable ResourceKey<Level> dimension;
    private @Nullable BlockPos hostPos;
    private @Nullable UUID hostUuid;
    private @Nullable UUID merchantUuid;

    public Trade() {}

    Trade(EnvironmentHost host, Entity merchant, int recipeId, int merchantId) {
        this.host = host;
        this.merchant = merchant;
        this.recipeId = recipeId;
        this.merchantId = merchantId;
    }

    private void resolve() {
        if ((host != null && merchant != null) || dimension == null) {
            return;
        }
        var server = ServerLifecycleHooks.getCurrentServer();
        ServerLevel level = server == null ? null : server.getLevel(dimension);
        if (level == null) {
            return;
        }
        if (host == null && hostUuid != null && level.getEntity(hostUuid) instanceof DroneEntity drone) {
            host = drone;
        }
        if (host == null && hostPos != null && level.isLoaded(hostPos) &&
                level.getBlockEntity(hostPos) instanceof RobotBlockEntity proxy) {
            host = proxy.robot();
        }
        if (merchant == null && merchantUuid != null) {
            merchant = level.getEntity(merchantUuid);
        }
    }

    private @Nullable MerchantOffer offer() {
        resolve();
        if (!(merchant instanceof Merchant trader)) {
            return null;
        }
        MerchantOffers offers = trader.getOffers();
        return recipeId >= 0 && recipeId < offers.size() ? offers.get(recipeId) : null;
    }

    private boolean isInRange() {
        return host != null && merchant != null && UpgradeTrading.isInRange(host, merchant);
    }

    @Callback(doc = "function():number -- Returns a sort index of the merchant that provides this trade")
    public Object[] getMerchantId(Context context, Arguments args) {
        return new Object[] { merchantId };
    }

    @Callback(doc = "function():table, table -- Returns the items the merchant wants for this trade.")
    public Object[] getInput(Context context, Arguments args) {
        MerchantOffer offer = offer();
        if (offer == null) {
            return new Object[] { null, null };
        }
        return new Object[] { offer.getCostA().copy(), offer.getCostB().isEmpty() ? null : offer.getCostB().copy() };
    }

    @Callback(doc = "function():table -- Returns the item the merchant offers for this trade.")
    public Object[] getOutput(Context context, Arguments args) {
        MerchantOffer offer = offer();
        return new Object[] { offer == null ? null : offer.getResult().copy() };
    }

    @Callback(doc = "function():boolean -- Returns whether the merchant currently wants to trade this.")
    public Object[] isEnabled(Context context, Arguments args) {
        MerchantOffer offer = offer();
        return new Object[] { offer != null && merchant.isAlive() && !offer.isOutOfStock() };
    }

    @Callback(doc = "function():boolean, string -- Returns true when trade succeeds and nil, error when not.")
    public Object[] trade(Context context, Arguments args) {
        resolve();
        if (!(host instanceof Agent agent)) {
            return new Object[] { false, "trading requires an inventory upgrade to be installed" };
        }
        if (merchant == null || !merchant.isAlive()) {
            return new Object[] { false, "trader died" };
        }
        if (!isInRange()) {
            return new Object[] { false, ErrorMessage.OUT_OF_RANGE };
        }
        MerchantOffer offer = offer();
        if (offer == null) {
            return new Object[] { false, "trade has become invalid" };
        }
        if (offer.isOutOfStock()) {
            return new Object[] { false, "trade is disabled" };
        }
        if (agent.mainInventory().getContainerSize() == 0) {
            return new Object[] { false, "trading requires an inventory upgrade to be installed" };
        }
        if (!AgentInventories.insert(agent, offer.getResult(), true).isEmpty()) {
            return new Object[] { false, "not enough inventory space to trade" };
        }
        ItemStack costA = offer.getCostA();
        ItemStack costB = offer.getCostB();
        Container inventory = agent.mainInventory();
        if (count(inventory, offer, costA) < costA.getCount() + (sameKind(costA, costB) ? costB.getCount() : 0) ||
                count(inventory, offer, costB) < costB.getCount()) {
            return new Object[] { false, "not enough items to trade" };
        }
        extract(inventory, offer, costA);
        extract(inventory, offer, costB);
        AgentInventories.insertOrDrop(agent, offer.assemble());
        ((Merchant) merchant).notifyTrade(offer);
        return new Object[] { true };
    }

    private static boolean sameKind(ItemStack a, ItemStack b) {
        return !a.isEmpty() && !b.isEmpty() && ItemStack.isSameItemSameTags(a, b);
    }

    private static boolean matches(MerchantOffer offer, ItemStack stack, ItemStack cost) {
        return !stack.isEmpty() && ItemStack.isSameItem(stack, cost) &&
                (!cost.hasTag() || stack.hasTag() && NbtUtils.compareNbt(cost.getTag(), stack.getTag(), false));
    }

    private static int count(Container inventory, MerchantOffer offer, ItemStack cost) {
        if (cost.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (matches(offer, inventory.getItem(i), cost)) {
                count += inventory.getItem(i).getCount();
            }
        }
        return count;
    }

    private static void extract(Container inventory, MerchantOffer offer, ItemStack cost) {
        int needed = cost.getCount();
        for (int i = 0; i < inventory.getContainerSize() && needed > 0 && !cost.isEmpty(); i++) {
            if (matches(offer, inventory.getItem(i), cost)) {
                needed -= inventory.removeItem(i, needed).getCount();
            }
        }
    }

    @Override
    public void load(CompoundTag nbt) {
        super.load(nbt);
        if (nbt.contains("dimension")) {
            dimension = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(nbt.getString("dimension")));
        }
        if (nbt.contains("hostPos")) {
            hostPos = NbtUtils.readBlockPos(nbt.getCompound("hostPos"));
        }
        if (nbt.hasUUID("host")) {
            hostUuid = nbt.getUUID("host");
        }
        if (nbt.hasUUID("merchant")) {
            merchantUuid = nbt.getUUID("merchant");
        }
        recipeId = nbt.getInt("recipeID");
        merchantId = nbt.contains("merchantID") ? nbt.getInt("merchantID") : -1;
    }

    @Override
    public void save(CompoundTag nbt) {
        super.save(nbt);
        resolve();
        if (host instanceof Entity entity) {
            nbt.putString("dimension", entity.level().dimension().location().toString());
            nbt.putUUID("host", entity.getUUID());
        } else if (host != null && host.level() != null) {
            nbt.putString("dimension", host.level().dimension().location().toString());
            nbt.put("hostPos", NbtUtils.writeBlockPos(BlockPos.containing(host.xPosition(), host.yPosition(),
                    host.zPosition())));
        } else if (dimension != null && (hostPos != null || hostUuid != null)) {
            nbt.putString("dimension", dimension.location().toString());
            if (hostUuid != null) {
                nbt.putUUID("host", hostUuid);
            } else {
                nbt.put("hostPos", NbtUtils.writeBlockPos(hostPos));
            }
        }
        if (merchant != null) {
            nbt.putUUID("merchant", merchant.getUUID());
        } else if (merchantUuid != null) {
            nbt.putUUID("merchant", merchantUuid);
        }
        nbt.putInt("recipeID", recipeId);
        nbt.putInt("merchantID", merchantId);
    }
}
