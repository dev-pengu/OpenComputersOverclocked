package io.pengudev.opencomputers.integration.bloodmagic;

import io.pengudev.opencomputers.integration.ContentIntegration;
import io.pengudev.opencomputers.server.driver.DriverRegistry;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * Blood Magic integration: adapters read blood altars and master ritual stones, and item tables show blood orbs and
 * their owner's soul network.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ModBloodMagic implements ContentIntegration<ModBloodMagic> {

    private static ModBloodMagic INSTANCE;

    public static ModBloodMagic instance() {
        if (INSTANCE == null) {
            INSTANCE = new ModBloodMagic();
        }
        return INSTANCE;
    }

    @Override
    public void registerDrivers(DriverRegistry drivers) {
        BloodMagicComponentDocs.register();
        drivers.add(new DriverBloodAltar());
        drivers.add(new DriverMasterRitualStone());
        drivers.add(new ConverterBloodOrb());
    }
}
