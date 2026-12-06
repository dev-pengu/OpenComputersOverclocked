package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Packet;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Base of components receiving network packets (network and linked cards): packets for them become
 * {@code modem_message} signals, and a wake message starts their computer.
 */
public abstract class WakeMessageAware extends ManagedEnvironment {

    private static final String TAG_WAKE_MESSAGE = "wakeMessage";
    private static final String TAG_WAKE_MESSAGE_FUZZY = "wakeMessageFuzzy";

    protected @Nullable String wakeMessage;
    protected boolean wakeMessageFuzzy;

    @Callback(direct = true, doc = "function():string, boolean -- Get the current wake-up message.")
    public synchronized Object[] getWakeMessage(Context context, Arguments args) {
        return new Object[] { wakeMessage, wakeMessageFuzzy };
    }

    @Callback(doc = "function(message:string[, fuzzy:boolean]):string -- Set the wake-up message and whether to ignore additional data/parameters.")
    public synchronized Object[] setWakeMessage(Context context, Arguments args) {
        Object[] old = { wakeMessage, wakeMessageFuzzy };
        wakeMessage = args.optAny(0, null) == null ? null : args.checkString(0);
        wakeMessageFuzzy = args.optBoolean(1, wakeMessageFuzzy);
        return old;
    }

    protected static Object[] rest(Arguments args, int from) {
        List<Object> values = new ArrayList<>();
        int index = 0;
        for (Object value : args) {
            if (index++ >= from) {
                values.add(value);
            }
        }
        return values.toArray();
    }

    // ----------------------------------------------------------------------- //

    protected synchronized boolean isPacketAccepted(Packet packet, double distance) {
        return true;
    }

    protected void receivePacket(Packet packet, double distance) {
        Node node = node();
        if (node == null || packet.source().equals(node.address()) ||
                (packet.destination() != null && !packet.destination().equals(node.address()))) {
            return;
        }
        if (isPacketAccepted(packet, distance)) {
            List<Object> signal = new ArrayList<>(List.of("modem_message", packet.source(), packet.port(), distance));
            signal.addAll(Arrays.asList(packet.data()));
            node.sendToReachable("computer.signal", signal.toArray());
        }
        if (isWakeMessage(packet.data())) {
            node.sendToNeighbors("computer.start");
        }
    }

    private synchronized boolean isWakeMessage(Object[] data) {
        if (wakeMessage == null || data.length == 0 || (data.length > 1 && !wakeMessageFuzzy)) {
            return false;
        }
        Object first = data[0];
        String message = first instanceof byte[] bytes ? new String(bytes, StandardCharsets.UTF_8) :
                first instanceof String string ? string : null;
        return wakeMessage.equals(message);
    }

    // ----------------------------------------------------------------------- //

    @Override
    public synchronized void load(CompoundTag nbt) {
        super.load(nbt);
        wakeMessage = nbt.contains(TAG_WAKE_MESSAGE, Tag.TAG_STRING) ? nbt.getString(TAG_WAKE_MESSAGE) : null;
        wakeMessageFuzzy = nbt.getBoolean(TAG_WAKE_MESSAGE_FUZZY);
    }

    @Override
    public synchronized void save(CompoundTag nbt) {
        super.save(nbt);
        if (wakeMessage != null) {
            nbt.putString(TAG_WAKE_MESSAGE, wakeMessage);
        }
        nbt.putBoolean(TAG_WAKE_MESSAGE_FUZZY, wakeMessageFuzzy);
    }
}
