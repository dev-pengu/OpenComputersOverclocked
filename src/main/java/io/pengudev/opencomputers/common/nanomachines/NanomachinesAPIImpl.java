package io.pengudev.opencomputers.common.nanomachines;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.module.NanomachinesAPI;
import io.pengudev.opencomputers.api.nanomachines.BehaviorProvider;
import io.pengudev.opencomputers.api.nanomachines.Controller;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.common.network.packet.NanomachinesSyncPacket;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class NanomachinesAPIImpl implements NanomachinesAPI {

    public static final NanomachinesAPIImpl INSTANCE = new NanomachinesAPIImpl();

    public static final ResourceLocation CAPABILITY_ID = Constants.resource("nanomachines");
    public static final Capability<Holder> CAPABILITY = CapabilityManager.get(new CapabilityToken<>() {});

    private final List<BehaviorProvider> providers = new CopyOnWriteArrayList<>();

    private NanomachinesAPIImpl() {}

    @Override
    public void addProvider(BehaviorProvider provider) {
        if (!providers.contains(provider)) {
            providers.add(provider);
        }
    }

    @Override
    public Iterable<BehaviorProvider> getProviders() {
        return providers;
    }

    private static @Nullable Holder holder(Player player) {
        return player.getCapability(CAPABILITY).resolve().orElse(null);
    }

    @Override
    public boolean hasController(Player player) {
        return getController(player) != null;
    }

    @Override
    public @Nullable NanomachineController getController(Player player) {
        Holder holder = holder(player);
        return holder == null ? null : holder.controller;
    }

    @Override
    public @Nullable Controller installController(Player player) {
        Holder holder = holder(player);
        if (holder == null) {
            return null;
        }
        if (holder.controller == null) {
            holder.controller = new NanomachineController(player);
            holder.controller.initializeEnergy();
        }
        return holder.controller;
    }

    @Override
    public void uninstallController(Player player) {
        Holder holder = holder(player);
        if (holder == null || holder.controller == null) {
            return;
        }
        holder.controller.dispose();
        holder.controller = null;
        if (!player.level().isClientSide()) {
            NetworkService.sendToAllPlayersTrackingEntity(player, true,
                    new NanomachinesSyncPacket(player.getId(), null));
        }
    }

    public void applySync(Player player, @Nullable CompoundTag state) {
        Holder holder = holder(player);
        if (holder == null) {
            return;
        }
        if (state == null) {
            if (holder.controller != null) {
                holder.controller.dispose();
                holder.controller = null;
            }
            return;
        }
        if (holder.controller == null) {
            holder.controller = new NanomachineController(player);
        }
        holder.controller.load(state);
    }

    // ----------------------------------------------------------------------- //

    public static final class Holder implements ICapabilitySerializable<CompoundTag> {

        private final Player player;
        private @Nullable NanomachineController controller;
        private LazyOptional<Holder> optional = LazyOptional.of(() -> this);

        public Holder(Player player) {
            this.player = player;
        }

        public @Nullable NanomachineController controller() {
            return controller;
        }

        @Override
        public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> capability,
                                                          @Nullable Direction side) {
            return CAPABILITY.orEmpty(capability, optional);
        }

        @Override
        public CompoundTag serializeNBT() {
            return controller == null ? new CompoundTag() : controller.save();
        }

        @Override
        public void deserializeNBT(CompoundTag tag) {
            if (tag.isEmpty()) {
                if (controller != null) {
                    controller.invalidateEnergyCapability();
                }
                controller = null;
                return;
            }
            if (controller == null) {
                controller = new NanomachineController(player);
            }
            controller.load(tag);
        }

        public void invalidate() {
            optional.invalidate();
            optional = LazyOptional.of(() -> this);
            if (controller != null) {
                controller.invalidateEnergyCapability();
            }
        }
    }
}
