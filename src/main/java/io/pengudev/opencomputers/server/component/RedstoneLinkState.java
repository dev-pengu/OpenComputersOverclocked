package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.common.redstone.RedstoneAware;
import io.pengudev.opencomputers.common.redstone.RedstoneLinks;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

import org.jetbrains.annotations.Nullable;

/**
 * The redstone link of a tier two redstone card (see {@link RedstoneLinkCallbacks}): its frequency, what it
 * transmits on it, and the input on it, polled every tick. The input doesn't include its own output, like a link
 * that's either a transmitter or a receiver. It's only linked while connected, from its host's position.
 */
public final class RedstoneLinkState implements RedstoneLinks.Endpoint {

    private final RedstoneAware host;
    private final RedstoneCard signaller;

    private volatile Item first = Items.AIR;
    private volatile Item second = Items.AIR;
    private volatile int output;
    private volatile int input;
    private boolean connected;
    private @Nullable ServerLevel joined;

    public RedstoneLinkState(RedstoneAware host, RedstoneCard signaller) {
        this.host = host;
        this.signaller = signaller;
    }

    @Override
    public Item first() {
        return first;
    }

    @Override
    public Item second() {
        return second;
    }

    @Override
    public int output() {
        return output;
    }

    public int input() {
        return input;
    }

    @Override
    public BlockPos position() {
        return host.redstonePosition();
    }

    @Override
    public boolean isAlive() {
        return connected;
    }

    public void update() {
        RedstoneLinks.System system = RedstoneLinks.system();
        if (system == null || !connected || !(host.level() instanceof ServerLevel level)) {
            return;
        }
        if (joined != level) {
            leave();
            joined = level;
            system.join(this, level);
        }
        int value = system.input(this);
        if (value != input) {
            int old = input;
            input = value;
            signaller.signalChange(RedstoneCard.LINK_SIDE, old, value, -1);
        }
    }

    public boolean setOutput(int value) {
        if (value == output) {
            return false;
        }
        output = value;
        RedstoneLinks.System system = RedstoneLinks.system();
        if (joined != null && system != null) {
            system.outputChanged(this);
        }
        return true;
    }

    public void setFrequency(Item first, Item second) {
        leave();
        this.first = first;
        this.second = second;
        output = 0;
        input = 0;
    }

    public void onConnect() {
        connected = true;
    }

    public void onDisconnect() {
        connected = false;
        leave();
    }

    private void leave() {
        RedstoneLinks.System system = RedstoneLinks.system();
        if (joined != null && system != null) {
            system.leave(this);
        }
        joined = null;
    }

    public void load(CompoundTag nbt) {
        first = item(nbt.getString("linkFirst"));
        second = item(nbt.getString("linkSecond"));
        output = nbt.getInt("linkOutput");
        input = nbt.getInt("linkInput");
    }

    public void save(CompoundTag nbt) {
        nbt.putString("linkFirst", String.valueOf(ForgeRegistries.ITEMS.getKey(first)));
        nbt.putString("linkSecond", String.valueOf(ForgeRegistries.ITEMS.getKey(second)));
        nbt.putInt("linkOutput", output);
        nbt.putInt("linkInput", input);
    }

    private static Item item(String id) {
        ResourceLocation key = ResourceLocation.tryParse(id);
        Item item = key == null ? null : ForgeRegistries.ITEMS.getValue(key);
        return item == null ? Items.AIR : item;
    }
}
