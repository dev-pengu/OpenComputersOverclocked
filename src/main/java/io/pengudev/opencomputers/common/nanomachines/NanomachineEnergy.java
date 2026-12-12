package io.pengudev.opencomputers.common.nanomachines;

import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PowerConfig;

import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.server.ServerLifecycleHooks;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * A player's nanomachines as RF storage, so other mods' chargers can fill them. Those only charge items, so the
 * nanomachines get a stand-in stack ({@link #chargingStack}), which mods that let others add stacks to charge, like
 * Powah's player transmitter, are given. The stand-in names its player; nanomachine items that do get the RF
 * capability, which finds that player's nanomachines when used.
 */
public final class NanomachineEnergy implements IEnergyStorage {

    private static final String TAG_PLAYER = "oc:chargingPlayer";

    private final NanomachineController controller;

    NanomachineEnergy(NanomachineController controller) {
        this.controller = controller;
    }

    public static ItemStack chargingStack(Player player) {
        if (NanomachinesAPIImpl.INSTANCE.getController(player) == null) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(OCItems.NANOMACHINES.get());
        stack.getOrCreateTag().putUUID(TAG_PLAYER, player.getUUID());
        return stack;
    }

    public static ICapabilityProvider provider(ItemStack stack) {
        return new ICapabilityProvider() {

            @Override
            public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> capability,
                                                              @Nullable Direction side) {
                if (capability != ForgeCapabilities.ENERGY || stack.getTag() == null ||
                        !stack.getTag().hasUUID(TAG_PLAYER)) {
                    return LazyOptional.empty();
                }
                NanomachineController controller = controllerOf(stack.getTag().getUUID(TAG_PLAYER));
                return controller == null ? LazyOptional.empty() :
                        ForgeCapabilities.ENERGY.orEmpty(capability, controller.energyCapability());
            }
        };
    }

    private static @Nullable NanomachineController controllerOf(UUID uuid) {
        var server = ServerLifecycleHooks.getCurrentServer();
        Player player = server == null ? null : server.getPlayerList().getPlayer(uuid);
        return player == null ? null : NanomachinesAPIImpl.INSTANCE.getController(player);
    }

    private static double rfPerEnergy() {
        return ConfigModules.get(PowerConfig.class).rfPerEnergy;
    }

    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {
        double ratio = rfPerEnergy();
        if (ratio <= 0 || maxReceive <= 0) {
            return 0;
        }
        double room = controller.getLocalBufferSize() - controller.getLocalBuffer();
        int received = (int) Math.min(maxReceive, Math.floor(room * ratio));
        if (received <= 0) {
            return 0;
        }
        if (!simulate) {
            double rejected = controller.changeBuffer(received / ratio);
            received -= (int) Math.floor(rejected * ratio);
        }
        return received;
    }

    @Override
    public int extractEnergy(int maxExtract, boolean simulate) {
        return 0;
    }

    @Override
    public int getEnergyStored() {
        return (int) Math.min(Integer.MAX_VALUE, controller.getLocalBuffer() * rfPerEnergy());
    }

    @Override
    public int getMaxEnergyStored() {
        return (int) Math.min(Integer.MAX_VALUE, controller.getLocalBufferSize() * rfPerEnergy());
    }

    @Override
    public boolean canExtract() {
        return false;
    }

    @Override
    public boolean canReceive() {
        return true;
    }
}
