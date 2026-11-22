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
                           double bufferSize) {
        super(host, reachability, name, visibility);
        this.power = new PowerBuffer(this, bufferSize);
    }

    @Override
    public PowerBuffer power() {
        return power;
    }

    @Override
    public double localBuffer() {
        return power.localBuffer;
    }

    @Override
    public double localBufferSize() {
        return power.localBufferSize;
    }

    @Override
    public double globalBuffer() {
        return power.globalBuffer();
    }

    @Override
    public double globalBufferSize() {
        return power.globalBufferSize();
    }

    @Override
    public double changeBuffer(double delta) {
        return power.changeBuffer(delta);
    }

    @Override
    public boolean tryChangeBuffer(double delta) {
        return power.tryChangeBuffer(delta);
    }

    @Override
    public void setLocalBufferSize(double size) {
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
