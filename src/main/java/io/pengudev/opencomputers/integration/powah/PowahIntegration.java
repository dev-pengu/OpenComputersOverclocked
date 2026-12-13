package io.pengudev.opencomputers.integration.powah;

import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.common.nanomachines.NanomachineEnergy;
import io.pengudev.opencomputers.integration.ContentIntegration;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;

/**
 * Lets Powah's player transmitter charge nanomachines: Powah fires {@code ChargeableItemsEvent} when it gathers a
 * player's items to charge, and takes stacks added to it, so this adds a stand-in for the player's nanomachines.
 * The event is looked up at runtime, so there's no build dependency on Powah.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class PowahIntegration implements ContentIntegration<PowahIntegration> {

    private static final String EVENT = "owmii.powah.api.forge.ChargeableItemsEvent";

    private static PowahIntegration INSTANCE;

    public static PowahIntegration instance() {
        if (INSTANCE == null) {
            INSTANCE = new PowahIntegration();
        }
        return INSTANCE;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void registerEvents(IEventBus modBus, IEventBus forgeBus) {
        try {
            Class<? extends Event> type = (Class<? extends Event>) Class.forName(EVENT);
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            MethodHandle getPlayer = lookup.findVirtual(type, "getPlayer", MethodType.methodType(Player.class));
            MethodHandle getItems = lookup.findVirtual(type, "getItems", MethodType.methodType(List.class));
            forgeBus.addListener(EventPriority.NORMAL, false, (Class<Event>) type, event -> {
                try {
                    ItemStack stack = NanomachineEnergy.chargingStack((Player) getPlayer.invoke(event));
                    if (!stack.isEmpty()) {
                        ((List<ItemStack>) getItems.invoke(event)).add(stack);
                    }
                } catch (Throwable t) {
                    OpenComputers.log().warn("Failed adding nanomachines to Powah's chargeable items", t);
                }
            });
            OpenComputers.log().info("Powah found, its player transmitters charge nanomachines.");
        } catch (ReflectiveOperationException | ClassCastException e) {
            OpenComputers.log().warn("Powah found, but not its ChargeableItemsEvent; it won't charge nanomachines.",
                    e);
        }
    }
}
