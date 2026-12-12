package io.pengudev.opencomputers.common.nanomachines;

import io.pengudev.opencomputers.Constants;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Constants.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class NanomachinesEvents {

    private NanomachinesEvents() {}

    public static void onRegisterCapabilities(RegisterCapabilitiesEvent e) {
        e.register(NanomachinesAPIImpl.Holder.class);
    }

    @SubscribeEvent
    public static void onAttachCapabilities(AttachCapabilitiesEvent<Entity> e) {
        if (e.getObject() instanceof Player player) {
            NanomachinesAPIImpl.Holder holder = new NanomachinesAPIImpl.Holder(player);
            e.addCapability(NanomachinesAPIImpl.CAPABILITY_ID, holder);
            e.addListener(holder::invalidate);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END) {
            NanomachineController controller = NanomachinesAPIImpl.INSTANCE.getController(e.player);
            if (controller != null) {
                controller.tick();
            }
        }
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone e) {
        Player original = e.getOriginal();
        original.reviveCaps();
        NanomachineController previous = NanomachinesAPIImpl.INSTANCE.getController(original);
        if (previous != null) {
            var state = previous.save();
            previous.dispose();
            NanomachinesAPIImpl.INSTANCE.installController(e.getEntity());
            NanomachineController controller = NanomachinesAPIImpl.INSTANCE.getController(e.getEntity());
            if (controller != null) {
                controller.load(state);
                if (e.isWasDeath()) {
                    controller.drain();
                }
            }
        }
        original.invalidateCaps();
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        NanomachineController controller = NanomachinesAPIImpl.INSTANCE.getController(e.getEntity());
        if (controller != null) {
            controller.resync();
        }
    }

    @SubscribeEvent
    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent e) {
        NanomachineController controller = NanomachinesAPIImpl.INSTANCE.getController(e.getEntity());
        if (controller != null) {
            controller.leaveWireless();
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking e) {
        if (e.getTarget() instanceof Player target && e.getEntity() instanceof ServerPlayer viewer) {
            NanomachineController controller = NanomachinesAPIImpl.INSTANCE.getController(target);
            if (controller != null) {
                controller.sendTo(viewer);
            }
        }
    }
}
