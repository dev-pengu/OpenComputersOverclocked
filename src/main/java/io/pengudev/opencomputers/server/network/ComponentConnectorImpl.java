package io.pengudev.opencomputers.server.network;

import io.pengudev.opencomputers.api.network.ComponentConnector;
import io.pengudev.opencomputers.api.network.Environment;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Visibility;

import net.minecraft.nbt.CompoundTag;

/** A component with an energy buffer. */
public class ComponentConnectorImpl extends ComponentImpl implements ComponentConnector, PowerNode {

    private final PowerBuffer power;

    ComponentConnectorImpl(Environment host, Visibility reachability, String name, Visibility visibility,
                           long bufferSize) {
        super(host, reachability, name, visibility);
        this.power = new PowerBuffer(this, bufferSize);
    }

    @Override
    public PowerBuffer power() {
        return power;
    }

    @Override
    public long localBuffer() {
        return power.localBuffer;
    }

    @Override
    public long localBufferSize() {
        return power.localBufferSize;
    }

    @Override
    public long globalBuffer() {
        return power.globalBuffer();
    }

    @Override
    public long globalBufferSize() {
        return power.globalBufferSize();
    }

    @Override
    public long changeBuffer(long delta) {
        return power.changeBuffer(delta);
    }

    @Override
    public boolean tryChangeBuffer(long delta) {
        return power.tryChangeBuffer(delta);
    }

    @Override
    public void setLocalBufferSize(long size) {
        power.setLocalBufferSize(size);
    }

    @Override
    void onDisconnect(Node node) {
        super.onDisconnect(node);
        if (node == this) {
            power.detach();
        }
    }

    @Override
    public void load(CompoundTag nbt) {
        super.load(nbt);
        power.load(nbt);
    }

    @Override
    public void save(CompoundTag nbt) {
        super.save(nbt);
        power.save(nbt);
    }
}
