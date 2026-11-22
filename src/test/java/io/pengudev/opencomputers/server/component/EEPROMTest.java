package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.config.module.ComputerConfig;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.testutil.ServerSideExtension;

import net.minecraft.nbt.CompoundTag;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerSideExtension.class)
class EEPROMTest {

    private EEPROM eeprom;
    private Component component;
    private FileSystemComponentTest.Computer computer;

    @BeforeEach
    void setUp() {
        ServerSideExtension.config(PowerConfig.class).ignorePower = true;
        eeprom = new EEPROM();
        component = (Component) eeprom.node();
        computer = new FileSystemComponentTest.Computer();
        NetworkAPIImpl.INSTANCE.joinNewNetwork(computer.node);
        computer.node.connect(component);
    }

    private Object[] call(String method, Object... args) throws Exception {
        return component.invoke(method, computer, args);
    }

    private static byte[] bytes(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }

    @Test
    void exposesTheEepromComponent() {
        assertEquals("eeprom", component.name());
    }

    @Test
    void storesCodeAndPausesTheWriter() throws Exception {
        call("set", (Object) bytes("print('hi')"));

        assertArrayEquals(bytes("print('hi')"), (byte[]) call("get")[0]);
        assertEquals(2, computer.paused, "writing is deliberately slow");
    }

    @Test
    void rejectsCodeLargerThanTheConfiguredSize() {
        ServerSideExtension.config(ComputerConfig.class).eepromSize = 4;

        assertThrows(IllegalArgumentException.class, () -> call("set", (Object) bytes("12345")));
    }

    @Test
    void storesDataSeparately() throws Exception {
        call("set", (Object) bytes("code"));
        call("setData", (Object) bytes("boot address"));

        assertArrayEquals(bytes("code"), (byte[]) call("get")[0]);
        assertArrayEquals(bytes("boot address"), (byte[]) call("getData")[0]);
        assertThrows(IllegalArgumentException.class, () -> call("setData", (Object) new byte[257]));
    }

    @Test
    void labelsAreTrimmedTruncatedAndDefaulted() throws Exception {
        assertEquals("EEPROM", call("getLabel")[0]);
        assertEquals("Lua BIOS", call("setLabel", "  Lua BIOS  ")[0]);
        assertEquals("abcdefghijklmnopqrstuvwx", call("setLabel", "abcdefghijklmnopqrstuvwxyz")[0]);
        assertEquals("EEPROM", call("setLabel", "   ")[0]);
    }

    @Test
    void makingReadonlyNeedsTheChecksumAndBlocksWrites() throws Exception {
        call("set", (Object) bytes("code"));
        String checksum = (String) call("getChecksum")[0];

        assertArrayEquals(new Object[] { null, "incorrect checksum" }, call("makeReadonly", "nope"));
        assertEquals(true, call("makeReadonly", checksum)[0]);

        assertArrayEquals(new Object[] { null, "storage is readonly" }, call("set", (Object) bytes("other")));
        assertArrayEquals(new Object[] { null, "storage is readonly" }, call("setLabel", "other"));
        assertArrayEquals(bytes("code"), (byte[]) call("get")[0]);
        // The data part stays writable, e.g. for the boot address.
        call("setData", (Object) bytes("data"));
        assertArrayEquals(bytes("data"), (byte[]) call("getData")[0]);
    }

    @Test
    void writesNeedEnergy() throws Exception {
        ServerSideExtension.config(PowerConfig.class).ignorePower = false;

        assertArrayEquals(new Object[] { null, "not enough energy" }, call("set", (Object) bytes("code")));
    }

    @Test
    void savesAndLoadsItsContents() throws Exception {
        call("set", (Object) bytes("code"));
        call("setData", (Object) bytes("data"));
        call("setLabel", "Label");
        call("makeReadonly", call("getChecksum")[0]);
        CompoundTag nbt = new CompoundTag();
        eeprom.save(nbt);

        EEPROM loaded = new EEPROM();
        loaded.load(nbt);

        assertArrayEquals(bytes("code"), loaded.code());
        assertArrayEquals(bytes("data"), loaded.data());
        assertEquals("Label", loaded.label());
        assertTrue(loaded.isReadonly());
    }
}
