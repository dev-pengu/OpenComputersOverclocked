package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.driver.ContainerProvider;
import io.pengudev.opencomputers.api.driver.EnvironmentProvider;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.common.blockentity.RackBlockEntity;
import io.pengudev.opencomputers.common.inventory.ServerItemInventory;
import io.pengudev.opencomputers.common.item.ServerItem;
import io.pengudev.opencomputers.server.component.RackServer;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** Servers, as mountables, only for racks. */
public class DriverServer extends ItemDriver {

    public static final DriverServer INSTANCE = new DriverServer();

    public static final EnvironmentProvider PROVIDER = stack -> INSTANCE.worksWith(stack) ? RackServer.class : null;

    public static final ContainerProvider CONTAINER_PROVIDER = new ContainerProvider() {

        @Override
        public boolean worksWith(ItemStack stack, @Nullable Player player) {
            return INSTANCE.worksWith(stack);
        }

        @Override
        public Container getContainer(ItemStack stack, @Nullable Player player) {
            return new ServerItemInventory(stack);
        }
    };

    private DriverServer() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.getItem() instanceof ServerItem;
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host) {
        if (isClient(host) || !(host instanceof RackBlockEntity rack)) {
            return null;
        }
        int slot = rack.slotOf(stack);
        return slot < 0 ? null : new RackServer(rack, slot, stack);
    }

    @Override
    public Slot slot(ItemStack stack) {
        return Slot.OCSlot.RackMountable;
    }

    @Override
    public int tier(ItemStack stack) {
        return ServerItem.tier(stack);
    }
}
