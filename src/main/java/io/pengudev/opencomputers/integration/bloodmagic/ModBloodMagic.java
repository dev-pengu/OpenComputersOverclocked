package io.pengudev.opencomputers.integration.bloodmagic;

import io.pengudev.opencomputers.server.driver.DriverRegistry;

/**
 * Blood Magic integration: adapters read blood altars and master ritual stones, and item tables show blood orbs and
 * their owner's soul network.
 */
public final class ModBloodMagic {

    private ModBloodMagic() {}

    public static void register(DriverRegistry drivers) {
        BloodMagicComponentDocs.register();
        drivers.add(new DriverBloodAltar());
        drivers.add(new DriverMasterRitualStone());
        drivers.add(new ConverterBloodOrb());
    }
}
