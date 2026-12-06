package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.common.redstone.WirelessRedstone;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;

import org.jetbrains.annotations.Nullable;

/**
 * The wireless redstone of a tier two redstone card (see {@link WirelessRedstoneCallbacks}): its frequency, the
 * input on it, polled every tick, and whether it transmits on it. It only transmits while connected, in its host's
 * dimension, following the host into other dimensions.
 */
public final class WirelessRedstoneState {

    private final EnvironmentHost host;
    private final RedstoneCard signaller;

    private volatile int frequency;
    private volatile boolean input;
    private volatile boolean output;
    private boolean connected;
    private @Nullable ServerLevel transmitting;

    public WirelessRedstoneState(EnvironmentHost host, RedstoneCard signaller) {
        this.host = host;
        this.signaller = signaller;
    }

    public int frequency() {
        return frequency;
    }

    public boolean input() {
        return input;
    }

    public boolean output() {
        return output;
    }

    public void update() {
        if (!connected || !(host.level() instanceof ServerLevel level)) {
            return;
        }
        if (output && transmitting != level) {
            transmitting = level;
            WirelessRedstone.transmit(this, level, frequency);
        }
        boolean active = WirelessRedstone.isActive(level, frequency);
        if (active != input) {
            input = active;
            signaller.signalChange(RedstoneCard.WIRELESS_SIDE, active ? 0 : 1, active ? 1 : 0, -1);
        }
    }

    public boolean setOutput(boolean value) {
        if (value == output) {
            return false;
        }
        output = value;
        if (!value) {
            stopTransmitting();
        }
        return true;
    }

    public void setFrequency(int value) {
        stopTransmitting();
        frequency = value;
        input = false;
        output = false;
    }

    public void onConnect() {
        connected = true;
    }

    public void onDisconnect() {
        connected = false;
        stopTransmitting();
    }

    private void stopTransmitting() {
        if (transmitting != null) {
            transmitting = null;
            WirelessRedstone.stopTransmitting(this);
        }
    }

    public void load(CompoundTag nbt) {
        frequency = nbt.getInt("wirelessFrequency");
        input = nbt.getBoolean("wirelessInput");
        output = nbt.getBoolean("wirelessOutput");
    }

    public void save(CompoundTag nbt) {
        nbt.putInt("wirelessFrequency", frequency);
        nbt.putBoolean("wirelessInput", input);
        nbt.putBoolean("wirelessOutput", output);
    }
}
