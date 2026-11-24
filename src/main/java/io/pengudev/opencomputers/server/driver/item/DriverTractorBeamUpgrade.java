package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.driver.EnvironmentProvider;
import io.pengudev.opencomputers.api.driver.item.HostAware;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.internal.Tablet;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.server.component.UpgradeTractorBeam;

import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/**
 * The driver for tractor beam upgrades, a tier 3 upgrade. They need somewhere to put items: for now the player
 * holding a tablet; robots and drones come later.
 */
public class DriverTractorBeamUpgrade extends ItemDriver implements HostAware {

    public static final DriverTractorBeamUpgrade INSTANCE = new DriverTractorBeamUpgrade();
    public static final EnvironmentProvider PROVIDER = stack -> INSTANCE.worksWith(stack) ?
            UpgradeTractorBeam.class : null;

    private DriverTractorBeamUpgrade() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.is(OCItems.TRACTOR_BEAM_UPGRADE.get());
    }

    @Override
    public boolean worksWith(ItemStack stack, Class<? extends EnvironmentHost> host) {
        return worksWith(stack) && Tablet.class.isAssignableFrom(host);
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host) {
        if (isClient(host) || !(host instanceof Tablet tablet)) {
            return null;
        }
        return new UpgradeTractorBeam(host, tablet::player);
    }

    @Override
    public Slot slot(ItemStack stack) {
        return Slot.OCSlot.Upgrade;
    }

    @Override
    public int tier(ItemStack stack) {
        return 2;
    }
}
