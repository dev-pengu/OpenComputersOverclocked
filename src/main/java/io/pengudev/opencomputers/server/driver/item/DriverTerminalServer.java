package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.driver.EnvironmentProvider;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.common.blockentity.RackBlockEntity;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.server.component.TerminalServer;

import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** The driver for terminal servers, which are only for racks. */
public class DriverTerminalServer extends ItemDriver {

    public static final DriverTerminalServer INSTANCE = new DriverTerminalServer();

    public static final EnvironmentProvider PROVIDER = stack -> INSTANCE.worksWith(stack) ? TerminalServer.class : null;

    private DriverTerminalServer() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.is(OCItems.TERMINAL_SERVER.get());
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host) {
        if (isClient(host) || !(host instanceof RackBlockEntity rack)) {
            return null;
        }
        int slot = rack.slotOf(stack);
        return slot < 0 ? null : new TerminalServer(rack, slot);
    }

    @Override
    public Slot slot(ItemStack stack) {
        return Slot.OCSlot.RackMountable;
    }
}
