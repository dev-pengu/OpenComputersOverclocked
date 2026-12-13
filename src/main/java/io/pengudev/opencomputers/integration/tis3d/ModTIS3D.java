package io.pengudev.opencomputers.integration.tis3d;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.integration.ContentIntegration;
import io.pengudev.opencomputers.server.driver.DriverRegistry;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.RegisterEvent;

import li.cil.tis3d.api.serial.SerialInterfaceProvider;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * TIS-3D integration: serial port modules next to an adapter exchange values with computers through the adapter's
 * {@code serial_port} component. TIS-3D's manual lists the protocol page shipped in our resources
 * ({@code assets/tis3d/doc/<language>/protocols/opencomputers_adapter.md}). Providers live in a registry, so the
 * config takes a restart.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ModTIS3D implements ContentIntegration<ModTIS3D> {

    private static ModTIS3D INSTANCE;

    public static ModTIS3D instance() {
        if (INSTANCE == null) {
            INSTANCE = new ModTIS3D();
        }
        return INSTANCE;
    }

    @Override
    public void registerDrivers(DriverRegistry drivers) {
        TIS3DComponentDocs.register();
    }

    @Override
    public void registerEvents(IEventBus modBus, IEventBus forgeBus) {
        modBus.addListener(ModTIS3D::onRegister);
    }

    private static void onRegister(RegisterEvent event) {
        event.register(SerialInterfaceProvider.REGISTRY, helper -> helper.register(
                Constants.resource("adapter"), new SerialInterfaceProviderAdapter()));
    }
}
