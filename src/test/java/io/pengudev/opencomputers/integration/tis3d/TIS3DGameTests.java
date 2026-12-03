package io.pengudev.opencomputers.integration.tis3d;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.blockentity.AdapterBlockEntity;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.server.machine.ArgumentsImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import li.cil.tis3d.api.serial.SerialInterface;
import li.cil.tis3d.common.provider.SerialInterfaceProviders;

/** The adapter's serial interface, found through TIS-3D's own provider lookup like a serial port module does. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TIS3DGameTests {

    private TIS3DGameTests() {}

    private static ArgumentsImpl args(Object... values) {
        return new ArgumentsImpl(values);
    }

    @GameTest(template = "empty")
    public static void adapterSerialInterface(GameTestHelper helper) {
        BlockPos relative = new BlockPos(1, 1, 1);
        helper.setBlock(relative, OCBlocks.ADAPTER.get());
        BlockPos pos = helper.absolutePos(relative);
        var provider = SerialInterfaceProviders.getProviderFor(helper.getLevel(), pos, Direction.UP)
                .orElseThrow(() -> new AssertionError("no serial interface provider for the adapter"));
        helper.assertTrue(provider instanceof SerialInterfaceProviderAdapter, "provider " + provider);
        SerialInterface serial = provider.getInterface(helper.getLevel(), pos, Direction.UP).orElseThrow();
        var adapterInterface = (SerialInterfaceProviderAdapter.AdapterSerialInterface) serial;
        helper.assertTrue(provider.stillValid(helper.getLevel(), pos, Direction.UP, serial), "not valid");

        helper.startSequence()
                .thenExecuteAfter(2, () -> {
                    // Computer -> module.
                    helper.assertTrue(!serial.canRead(), "readable while empty");
                    helper.assertTrue(adapterInterface.node().network() ==
                            ((AdapterBlockEntity) helper.getBlockEntity(relative)).node().network(),
                            "serial_port not in the adapter's network");
                    adapterInterface.write(null, args(42));
                    adapterInterface.write(null, args(-7));
                    helper.assertTrue(serial.canRead() && serial.peek() == 42, "first value");
                    serial.skip();
                    helper.assertTrue(serial.peek() == -7, "second value");
                    serial.skip();
                    helper.assertTrue(!serial.canRead(), "readable after draining");

                    // Module -> computer, only once reading is enabled.
                    helper.assertTrue(!serial.canWrite(), "writable before setReading");
                    adapterInterface.setReading(null, args(true));
                    helper.assertTrue(serial.canWrite(), "not writable after setReading");
                    serial.write((short) 1234);
                    helper.assertTrue(Integer.valueOf(1234).equals(((Number) adapterInterface.read(null, args())[0])
                            .intValue()), "read");
                    helper.assertTrue(adapterInterface.read(null, args()) == null, "read while empty");

                    // Full buffer.
                    for (int i = 0; i < SerialInterfaceProviderAdapter.AdapterSerialInterface.BUFFER_CAPACITY; i++) {
                        adapterInterface.write(null, args(i));
                    }
                    helper.assertTrue(Boolean.FALSE.equals(adapterInterface.write(null, args(0))[0]), "overfull");

                    // State survives saving.
                    CompoundTag tag = new CompoundTag();
                    serial.save(tag);
                    SerialInterface restored = provider.getInterface(helper.getLevel(), pos, Direction.UP)
                            .orElseThrow();
                    restored.load(tag);
                    helper.assertTrue(restored.canWrite() && restored.canRead() && restored.peek() == 0, "restored");

                    serial.reset();
                    restored.reset();
                    helper.assertTrue(!serial.canWrite() || !serial.canRead(), "reset");
                })
                .thenSucceed();
    }
}
