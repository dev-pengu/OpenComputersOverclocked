package io.pengudev.opencomputers.common.registry;

import io.pengudev.opencomputers.common.item.NanomachinesItem;
import io.pengudev.opencomputers.common.nanomachines.NanomachinesAPIImpl;
import io.pengudev.opencomputers.common.nanomachines.behavior.DisintegrationProvider;
import io.pengudev.opencomputers.common.nanomachines.behavior.HungryProvider;
import io.pengudev.opencomputers.common.nanomachines.behavior.MagnetProvider;
import io.pengudev.opencomputers.common.nanomachines.behavior.ParticleProvider;
import io.pengudev.opencomputers.common.nanomachines.behavior.PotionProvider;
import io.pengudev.opencomputers.server.driver.DriverRegistry;

public class OCNanomachines {

    public static void init(DriverRegistry drivers) {
        NanomachinesAPIImpl.INSTANCE.addProvider(new DisintegrationProvider());
        NanomachinesAPIImpl.INSTANCE.addProvider(new HungryProvider());
        NanomachinesAPIImpl.INSTANCE.addProvider(new ParticleProvider());
        NanomachinesAPIImpl.INSTANCE.addProvider(new PotionProvider());
        NanomachinesAPIImpl.INSTANCE.addProvider(new MagnetProvider());
        drivers.add(NanomachinesItem.CONVERTER);
    }
}
