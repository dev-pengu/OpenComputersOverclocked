package io.pengudev.opencomputers.server.network;

import net.minecraft.nbt.CompoundTag;

/**
 * The energy buffer of a connector node, shared by {@link ConnectorImpl} and {@link ComponentConnectorImpl}.
 * <p>
 * While the node is in a network, that network is its distributor and keeps a running total of all buffers
 * ({@link ComponentNetwork#globalBuffer}). Changes go through the distributor so energy gets balanced across the
 * buffers in the network. Locks are always taken in the order buffer, then network.
 */
public final class PowerBuffer {

    private static final String TAG_BUFFER = "buffer";

    private final NodeImpl owner;

    double localBufferSize;
    double localBuffer;
    ComponentNetwork distributor;

    PowerBuffer(NodeImpl owner, double localBufferSize) {
        this.owner = owner;
        this.localBufferSize = Math.max(localBufferSize, 0);
    }

    double globalBuffer() {
        ComponentNetwork d = distributor;
        return d == null ? localBuffer : d.globalBuffer;
    }

    double globalBufferSize() {
        ComponentNetwork d = distributor;
        return d == null ? localBufferSize : d.globalBufferSize;
    }

    /** Applies the delta to the network's buffers and returns what could not be applied. */
    double changeBuffer(double delta) {
        if (delta == 0) {
            return 0;
        }
        if (ComponentNetwork.ignorePower()) {
            return delta < 0 ? 0 : delta;
        }
        synchronized (this) {
            ComponentNetwork d = distributor;
            if (d == null) {
                return change(delta);
            }
            synchronized (d) {
                return d.changeBuffer(change(delta));
            }
        }
    }

    /** Applies the delta to the local buffer only, keeping the distributor's total in sync. */
    private double change(double delta) {
        if (localBufferSize <= 0) {
            return delta;
        }
        double oldBuffer = localBuffer;
        localBuffer += delta;
        double remaining;
        if (localBuffer < 0) {
            remaining = localBuffer;
            localBuffer = 0;
        } else if (localBuffer > localBufferSize) {
            remaining = localBuffer - localBufferSize;
            localBuffer = localBufferSize;
        } else {
            remaining = 0;
        }
        ComponentNetwork d = distributor;
        if (localBuffer != oldBuffer && d != null) {
            d.globalBuffer = Math.max(0, Math.min(d.globalBufferSize, d.globalBuffer - oldBuffer + localBuffer));
        }
        return remaining;
    }

    /** Applies the delta only if it can be applied completely. */
    boolean tryChangeBuffer(double delta) {
        if (delta == 0) {
            return true;
        }
        if (ComponentNetwork.ignorePower()) {
            return delta < 0;
        }
        synchronized (this) {
            ComponentNetwork d = distributor;
            if (d == null) {
                double newLocalBuffer = localBuffer + delta;
                if ((delta < 0 && newLocalBuffer < 0) || (delta > 0 && newLocalBuffer > localBufferSize)) {
                    return false;
                }
                localBuffer = newLocalBuffer;
                return true;
            }
            synchronized (d) {
                if (localBuffer > localBufferSize) {
                    d.changeBuffer(localBuffer - localBufferSize);
                    localBuffer = localBufferSize;
                }
                double newGlobalBuffer = globalBuffer() + delta;
                return (delta > 0 || newGlobalBuffer >= 0) &&
                        (delta < 0 || newGlobalBuffer <= globalBufferSize()) &&
                        d.changeBuffer(delta) == 0;
            }
        }
    }

    void setLocalBufferSize(double size) {
        double clampedSize = Math.max(size, 0);
        synchronized (this) {
            ComponentNetwork d = distributor;
            if (d == null) {
                localBufferSize = clampedSize;
                localBuffer = Math.min(localBuffer, localBufferSize);
                return;
            }
            synchronized (d) {
                double oldSize = localBufferSize;
                // Apply the new size before (un)registering with the distributor, which ignores empty buffers.
                localBufferSize = clampedSize;
                if (owner.network != null) {
                    if (oldSize <= 0 && clampedSize > 0) {
                        d.addConnector((PowerNode) owner);
                    } else if (oldSize > 0 && clampedSize == 0) {
                        d.removeConnector((PowerNode) owner);
                    } else {
                        d.globalBufferSize = Math.max(d.globalBufferSize - oldSize + clampedSize, 0);
                    }
                }
                double surplus = Math.max(localBuffer - clampedSize, 0);
                changeBuffer(-surplus);
                d.changeBuffer(surplus);
            }
        }
    }

    /** Called when the owning node gets disconnected from its network. */
    synchronized void detach() {
        distributor = null;
    }

    void load(CompoundTag nbt) {
        localBuffer = nbt.getDouble(TAG_BUFFER);
    }

    void save(CompoundTag nbt) {
        nbt.putDouble(TAG_BUFFER, Math.min(localBuffer, localBufferSize));
    }
}
