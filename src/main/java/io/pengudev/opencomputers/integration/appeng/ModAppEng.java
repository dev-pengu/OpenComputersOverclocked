package io.pengudev.opencomputers.integration.appeng;

import io.pengudev.opencomputers.common.facade.Facades;
import io.pengudev.opencomputers.integration.ContentIntegration;
import io.pengudev.opencomputers.server.driver.DriverRegistry;

import net.minecraft.world.item.ItemStack;

import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEParts;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * AE2 integration: adapters next to controllers, interfaces and pattern providers give access to their network
 * (stored things, crafting, power), and to interfaces', pattern providers' and import/export buses' config; storage
 * cells' tables show their contents. ExtendedAE's versions of these work too, as they build on AE2's. AE2's facades go
 * on cables, and by default replace ours (see {@link Facades}). Only loaded with AE2 present.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ModAppEng implements ContentIntegration<ModAppEng> {

    private static ModAppEng INSTANCE;

    public static ModAppEng instance() {
        if (INSTANCE == null) {
            INSTANCE = new ModAppEng();
        }
        return INSTANCE;
    }

    @Override
    public void registerDrivers(DriverRegistry drivers) {
        AppEngComponentDocs.register();
        drivers.add(new DriverController());
        drivers.add(new DriverBlockInterface());
        drivers.add(new DriverBlockPatternProvider());
        drivers.add(new DriverPartInterface());
        drivers.add(new DriverPartPatternProvider());
        drivers.add(new DriverExportBus());
        drivers.add(new DriverImportBus());
        drivers.add(new ConverterCellInventory());
        drivers.add(ModAppEng::environment);
        Facades.setAE2(new AEFacades());
    }

    /** The environments of AE2's blocks and parts, for their items' tooltips and documentation. */
    private static Class<?> environment(ItemStack stack) {
        if (stack.is(AEBlocks.CONTROLLER.asItem())) {
            return DriverController.Environment.class;
        }
        if (stack.is(AEBlocks.INTERFACE.asItem())) {
            return DriverBlockInterface.Environment.class;
        }
        if (stack.is(AEBlocks.PATTERN_PROVIDER.asItem())) {
            return DriverBlockPatternProvider.Environment.class;
        }
        if (stack.is(AEParts.INTERFACE.asItem())) {
            return DriverPartInterface.Environment.class;
        }
        if (stack.is(AEParts.PATTERN_PROVIDER.asItem())) {
            return DriverPartPatternProvider.Environment.class;
        }
        if (stack.is(AEParts.EXPORT_BUS.asItem())) {
            return DriverExportBus.Environment.class;
        }
        if (stack.is(AEParts.IMPORT_BUS.asItem())) {
            return DriverImportBus.Environment.class;
        }
        return null;
    }
}
