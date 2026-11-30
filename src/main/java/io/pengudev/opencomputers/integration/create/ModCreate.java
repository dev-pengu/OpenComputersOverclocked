package io.pengudev.opencomputers.integration.create;

import io.pengudev.opencomputers.common.redstone.RedstoneLinks;

import net.createmod.catnip.data.Couple;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import com.simibubi.create.Create;
import com.simibubi.create.content.redstone.link.IRedstoneLinkable;
import com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler;
import com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Create integration: tier two redstone cards are redstone links, joining Create's link networks (like its linked
 * controllers do) to transmit and receive analog signals on frequencies of two items, within Create's link range.
 * Only loaded with Create present.
 * <p>
 * A card's link is a transmitter that doesn't listen: its input is polled, as the strongest of the other links in
 * range, so it doesn't include its own output (Create's links are either transmitters or receivers).
 */
public final class ModCreate implements RedstoneLinks.System {

    private final Map<RedstoneLinks.Endpoint, Link> links = new IdentityHashMap<>();

    private ModCreate() {}

    public static void register() {
        RedstoneLinks.setSystem(new ModCreate());
    }

    private static RedstoneLinkNetworkHandler handler() {
        return Create.REDSTONE_LINK_NETWORK_HANDLER;
    }

    @Override
    public void join(RedstoneLinks.Endpoint endpoint, ServerLevel level) {
        leave(endpoint);
        Link link = new Link(endpoint, level, Couple.create(frequency(endpoint.first()),
                frequency(endpoint.second())));
        links.put(endpoint, link);
        handler().addToNetwork(level, link);
    }

    @Override
    public void leave(RedstoneLinks.Endpoint endpoint) {
        Link link = links.remove(endpoint);
        if (link != null) {
            link.left = true;
            handler().removeFromNetwork(link.level, link);
        }
    }

    @Override
    public void outputChanged(RedstoneLinks.Endpoint endpoint) {
        Link link = links.get(endpoint);
        if (link != null) {
            handler().updateNetworkOf(link.level, link);
        }
    }

    @Override
    public int input(RedstoneLinks.Endpoint endpoint) {
        Link link = links.get(endpoint);
        if (link == null) {
            return 0;
        }
        int power = 0;
        for (IRedstoneLinkable other : handler().getNetworkOf(link.level, link)) {
            if (other != link && other.isAlive() && RedstoneLinkNetworkHandler.withinRange(link, other)) {
                power = Math.max(power, other.getTransmittedStrength());
            }
        }
        return Math.min(15, power);
    }

    private static Frequency frequency(Item item) {
        return Frequency.of(new ItemStack(item));
    }

    private static final class Link implements IRedstoneLinkable {

        final RedstoneLinks.Endpoint endpoint;
        final ServerLevel level;
        final Couple<Frequency> key;
        boolean left;

        Link(RedstoneLinks.Endpoint endpoint, ServerLevel level, Couple<Frequency> key) {
            this.endpoint = endpoint;
            this.level = level;
            this.key = key;
        }

        @Override
        public int getTransmittedStrength() {
            return left ? 0 : endpoint.output();
        }

        @Override
        public void setReceivedStrength(int power) {}

        @Override
        public boolean isListening() {
            return false;
        }

        @Override
        public boolean isAlive() {
            return !left && endpoint.isAlive();
        }

        @Override
        public Couple<Frequency> getNetworkKey() {
            return key;
        }

        @Override
        public BlockPos getLocation() {
            return endpoint.position();
        }
    }
}
