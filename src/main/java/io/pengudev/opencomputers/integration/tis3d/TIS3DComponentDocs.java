package io.pengudev.opencomputers.integration.tis3d;

import static io.pengudev.opencomputers.common.apidoc.ComponentDocs.add;
import static io.pengudev.opencomputers.common.apidoc.ComponentDocs.group;
import static io.pengudev.opencomputers.common.apidoc.ComponentDocs.icon;

/** Docs of the component adapters are to TIS-3D's serial port modules. */
public final class TIS3DComponentDocs {

    private TIS3DComponentDocs() {}

    public static void register() {
        group("tis3d", "TIS-3D", icon("tis3d:casing"));
        add("tis3d", "serial_port", doc -> doc.from(SerialInterfaceProviderAdapter.AdapterSerialInterface.class)
                .obtain("Place a TIS-3D casing with a serial port module facing an " +
                        "$(l:extensions/adapter)adapter$(/l).")
                .summary("A TIS-3D serial port: read and write 16 bit values with the TIS-3D computer, and choose " +
                        "whether reading takes values from it.")
                .guide("extensions/adapter"));
    }
}
