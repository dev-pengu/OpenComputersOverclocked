package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.driver.EnvironmentProvider;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.common.item.AnalyzerItem;
import io.pengudev.opencomputers.server.component.UpgradeBarcodeReader;

import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** Analyzers, installed as upgrades: barcode readers. */
public class DriverBarcodeReaderUpgrade extends ItemDriver {

    public static final DriverBarcodeReaderUpgrade INSTANCE = new DriverBarcodeReaderUpgrade();
    public static final EnvironmentProvider PROVIDER = stack -> INSTANCE.worksWith(stack) ?
            UpgradeBarcodeReader.class : null;

    private DriverBarcodeReaderUpgrade() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.getItem() instanceof AnalyzerItem;
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host) {
        return isClient(host) ? null : new UpgradeBarcodeReader();
    }

    @Override
    public Slot slot(ItemStack stack) {
        return Slot.OCSlot.Upgrade;
    }
}
