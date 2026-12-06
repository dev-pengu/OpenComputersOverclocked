package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.driver.EnvironmentProvider;
import io.pengudev.opencomputers.api.driver.item.HostAware;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.internal.Adapter;
import io.pengudev.opencomputers.api.internal.Rotatable;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.server.component.UpgradeSign;
import io.pengudev.opencomputers.server.component.UpgradeSignInAdapter;
import io.pengudev.opencomputers.server.component.UpgradeSignInRotatable;

import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** The driver for sign I/O upgrades, for devices that face somewhere and adapters. */
public class DriverSignUpgrade extends ItemDriver implements HostAware {

    public static final DriverSignUpgrade INSTANCE = new DriverSignUpgrade();
    public static final EnvironmentProvider PROVIDER = stack -> INSTANCE.worksWith(stack) ? UpgradeSign.class :
            null;

    private DriverSignUpgrade() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.is(OCItems.SIGN_UPGRADE.get());
    }

    @Override
    public boolean worksWith(ItemStack stack, Class<? extends EnvironmentHost> host) {
        return worksWith(stack) &&
                (Rotatable.class.isAssignableFrom(host) || Adapter.class.isAssignableFrom(host));
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host) {
        if (isClient(host)) {
            return null;
        }
        if (host instanceof Rotatable) {
            return rotatable(host);
        }
        return host instanceof Adapter ? new UpgradeSignInAdapter(host) : null;
    }

    @SuppressWarnings("unchecked")
    private static <T extends EnvironmentHost & Rotatable> UpgradeSignInRotatable rotatable(EnvironmentHost host) {
        return new UpgradeSignInRotatable((T) host);
    }

    @Override
    public Slot slot(ItemStack stack) {
        return Slot.OCSlot.Upgrade;
    }
}
