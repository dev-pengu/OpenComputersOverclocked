package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.driver.ContainerProvider;
import io.pengudev.opencomputers.api.driver.EnvironmentProvider;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.common.inventory.DatabaseInventory;
import io.pengudev.opencomputers.common.item.DatabaseUpgradeItem;
import io.pengudev.opencomputers.server.component.DatabaseUpgrade;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** The driver for database upgrades, whose entries are in their item stacks. */
public class DriverDatabaseUpgrade extends ItemDriver {

    public static final DriverDatabaseUpgrade INSTANCE = new DriverDatabaseUpgrade();

    public static final EnvironmentProvider PROVIDER = stack -> INSTANCE.worksWith(stack) ? DatabaseUpgrade.class :
            null;

    public static final ContainerProvider CONTAINER_PROVIDER = new ContainerProvider() {

        @Override
        public boolean worksWith(ItemStack stack, @Nullable Player player) {
            return INSTANCE.worksWith(stack);
        }

        @Override
        public Container getContainer(ItemStack stack, @Nullable Player player) {
            return new DatabaseInventory(stack, () -> {});
        }
    };

    private DriverDatabaseUpgrade() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.getItem() instanceof DatabaseUpgradeItem;
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host) {
        return isClient(host) ? null : new DatabaseUpgrade(new DatabaseInventory(stack, host::markDirty));
    }

    @Override
    public Slot slot(ItemStack stack) {
        return Slot.OCSlot.Upgrade;
    }

    @Override
    public int tier(ItemStack stack) {
        return DatabaseUpgradeItem.tier(stack);
    }
}
