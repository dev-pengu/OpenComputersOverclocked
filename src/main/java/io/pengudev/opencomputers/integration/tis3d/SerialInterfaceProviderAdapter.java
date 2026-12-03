package io.pengudev.opencomputers.integration.tis3d;

import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Environment;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.common.blockentity.AdapterBlockEntity;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

import it.unimi.dsi.fastutil.shorts.ShortArrayFIFOQueue;
import li.cil.tis3d.api.serial.SerialInterface;
import li.cil.tis3d.api.serial.SerialInterfaceProvider;
import li.cil.tis3d.api.serial.SerialProtocolDocumentationReference;

import java.util.Optional;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Serial interfaces for adapters, on their open sides: a {@code serial_port} component with a small buffer each way.
 * The computer writes values for the serial port module to read, and reads what the module writes once reading is
 * enabled.
 */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public final class SerialInterfaceProviderAdapter implements SerialInterfaceProvider {

    private static final SerialProtocolDocumentationReference DOCUMENTATION = new SerialProtocolDocumentationReference(
            Component.literal("OpenComputers Adapter"), "opencomputers_adapter.md");

    @Override
    public boolean matches(Level level, BlockPos position, Direction side) {
        return level.getBlockEntity(position) instanceof AdapterBlockEntity adapter && adapter.isSideOpen(side);
    }

    @Override
    public Optional<SerialInterface> getInterface(Level level, BlockPos position, Direction face) {
        return Optional.of(new AdapterSerialInterface((AdapterBlockEntity) level.getBlockEntity(position)));
    }

    @Override
    public Optional<SerialProtocolDocumentationReference> getDocumentationReference() {
        return Optional.of(DOCUMENTATION);
    }

    @Override
    public boolean stillValid(Level level, BlockPos position, Direction side, SerialInterface serialInterface) {
        return serialInterface instanceof AdapterSerialInterface adapterInterface &&
                adapterInterface.adapter == level.getBlockEntity(position);
    }

    public static final class AdapterSerialInterface implements SerialInterface, Environment {

        static final int BUFFER_CAPACITY = 128;

        final AdapterBlockEntity adapter;
        private final Node node;
        /** Values from the serial port module, for the computer. */
        private final ShortArrayFIFOQueue readBuffer = new ShortArrayFIFOQueue();
        /** Values from the computer, for the serial port module. */
        private final ShortArrayFIFOQueue writeBuffer = new ShortArrayFIFOQueue();
        private boolean isReading;

        AdapterSerialInterface(AdapterBlockEntity adapter) {
            this.adapter = adapter;
            this.node = NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network).withComponent("serial_port")
                    .create();
        }

        // ------------------------------------------------------------------- //

        @Override
        public Node node() {
            return node;
        }

        @Override
        public void onConnect(Node node) {}

        @Override
        public void onDisconnect(Node node) {}

        @Override
        public void onMessage(Message message) {}

        @Callback(doc = "function(enabled:boolean) -- Set whether to accept values written by the serial port module (off by default).")
        public Object[] setReading(Context context, Arguments args) {
            synchronized (readBuffer) {
                isReading = args.checkBoolean(0);
            }
            return null;
        }

        @Callback(doc = "function():number -- Read the next value written by the serial port module (nil if none).")
        public Object[] read(Context context, Arguments args) {
            synchronized (readBuffer) {
                return readBuffer.isEmpty() ? null : new Object[] { readBuffer.dequeueShort() };
            }
        }

        @Callback(doc = "function(value:number):boolean -- Queue a value for the serial port module to read. Returns false if the buffer is full.")
        public Object[] write(Context context, Arguments args) {
            short value = (short) args.checkInteger(0);
            synchronized (writeBuffer) {
                if (writeBuffer.size() >= BUFFER_CAPACITY) {
                    return new Object[] { false, "buffer full" };
                }
                writeBuffer.enqueue(value);
                return new Object[] { true };
            }
        }

        // ------------------------------------------------------------------- //

        @Override
        public boolean canWrite() {
            synchronized (readBuffer) {
                return isReading && readBuffer.size() < BUFFER_CAPACITY;
            }
        }

        @Override
        public void write(short value) {
            synchronized (readBuffer) {
                readBuffer.enqueue(value);
            }
        }

        @Override
        public boolean canRead() {
            ensureConnected();
            synchronized (writeBuffer) {
                return !writeBuffer.isEmpty();
            }
        }

        @Override
        public short peek() {
            synchronized (writeBuffer) {
                return writeBuffer.firstShort();
            }
        }

        @Override
        public void skip() {
            synchronized (writeBuffer) {
                writeBuffer.dequeueShort();
            }
        }

        @Override
        public void reset() {
            synchronized (readBuffer) {
                synchronized (writeBuffer) {
                    readBuffer.clear();
                    writeBuffer.clear();
                }
            }
            node.remove();
        }

        @Override
        public void save(CompoundTag tag) {
            node.save(tag);
            synchronized (readBuffer) {
                synchronized (writeBuffer) {
                    tag.putIntArray("writeBuffer", toArray(writeBuffer));
                    tag.putIntArray("readBuffer", toArray(readBuffer));
                    tag.putBoolean("isReading", isReading);
                }
            }
        }

        @Override
        public void load(CompoundTag tag) {
            node.load(tag);
            synchronized (readBuffer) {
                synchronized (writeBuffer) {
                    fill(writeBuffer, tag.getIntArray("writeBuffer"));
                    fill(readBuffer, tag.getIntArray("readBuffer"));
                    isReading = tag.getBoolean("isReading");
                }
            }
        }

        void ensureConnected() {
            Node adapterNode = adapter.node();
            if (adapterNode != null && adapterNode.network() != null && adapterNode.network() != node.network()) {
                adapterNode.connect(node);
            }
        }

        private static int[] toArray(ShortArrayFIFOQueue queue) {
            int[] values = new int[queue.size()];
            for (int i = 0; i < values.length; i++) {
                short value = queue.dequeueShort();
                values[i] = value;
                queue.enqueue(value);
            }
            return values;
        }

        private static void fill(ShortArrayFIFOQueue queue, int[] values) {
            queue.clear();
            for (int value : values) {
                queue.enqueue((short) value);
            }
        }
    }
}
