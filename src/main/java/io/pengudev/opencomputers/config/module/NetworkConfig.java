package io.pengudev.opencomputers.config.module;

import io.pengudev.opencomputers.Constants;

import dev.toma.configuration.config.Config;
import dev.toma.configuration.config.Configurable;

@Config(
        id = Constants.MOD_ID + "_network",
        group = Constants.MOD_ID,
        filename = Constants.MOD_ID + "/network")
public class NetworkConfig {

    @Configurable
    @Configurable.Comment({
            "The maximum size of network packets to allow sending via network cards. This has nothing to do with real",
            "network traffic, it's just a limit for the network cards, mostly to reduce the chance of computers with a",
            "lot of RAM killing those with less by sending huge packets. This does not apply to HTTP traffic."
    })
    @Configurable.Range(min = 0, max = Integer.MAX_VALUE)
    public int maxNetworkPacketSize = 8192;

    @Configurable
    @Configurable.Comment({
            "The maximum number of \"data parts\" a network packet is allowed to have. When sending a network message,",
            "from Lua this may look like so: component.modem.broadcast(port, \"first\", true, \"third\", 123)",
            "This limits how many arguments can be passed and are wrapped into a packet. This limit mostly serves as a",
            "protection for lower-tier computers, to avoid them getting nuked by more powerful computers."
    })
    @Configurable.Range(min = 4, max = Integer.MAX_VALUE)
    public int maxNetworkPacketParts = 8;

    @Configurable
    @Configurable.Comment({
            "The maximum distance at which players get sound effects of e.g. disk activity. These are non-essential:",
            "losing them should not cause glitches on the client side."
    })
    @Configurable.DecimalRange(min = 0, max = 256)
    public double maxNetworkClientSoundPacketDistance = 32.0;

    @Configurable
    @Configurable.Comment({
            "The maximum distance at which players get visual effects of e.g. network activity. These are",
            "non-essential: losing them should not cause glitches on the client side."
    })
    @Configurable.DecimalRange(min = 0, max = 256)
    public double maxNetworkClientEffectPacketDistance = 64.0;

    @Configurable
    @Configurable.Comment({
            "The maximum number of ports a single network card can have open at any time, for wired network cards,",
            "tier 1 and tier 2 wireless network cards, in that order."
    })
    @Configurable.FixedSize
    @Configurable.Range(min = 0, max = 0xFFFF)
    public int[] maxOpenPorts = { 16, 1, 16 };

    /** The maximum number of open ports: 0 for wired cards, 1 and 2 for the tiers of wireless cards. */
    public int maxOpenPorts(int index) {
        return maxOpenPorts[Math.max(0, Math.min(maxOpenPorts.length - 1, index))];
    }

    @Configurable
    @Configurable.Comment({
            "The maximum distance a wireless message can be sent, i.e. the maximum signal strength of tier 1 and",
            "tier 2 wireless network cards, in that order. This also limits the area searched for receivers, so",
            "ridiculous ranges (more than the loaded area) may affect performance."
    })
    @Configurable.FixedSize
    @Configurable.DecimalRange(min = 0, max = 100000)
    public double[] maxWirelessRange = { 16, 400 };

    @Configurable
    @Configurable.Comment({
            "The delay a relay, or a rack in relay mode, has by default between relaying packets, in ticks.",
            "WARNING: lowering this value will result in higher maximum CPU load, and may in extreme cases cause",
            "server lag."
    })
    @Configurable.Range(min = 1, max = 100)
    public int relayDelay = 5;

    @Configurable
    @Configurable.Comment("The number of packets a relay, or a rack in relay mode, can have queued at most.")
    @Configurable.Range(min = 1, max = 1000)
    public int relayMaxQueueSize = 20;

    @Configurable
    @Configurable.Comment("The number of packets a relay, or a rack in relay mode, relays each time.")
    @Configurable.Range(min = 1, max = 100)
    public int relayAmount = 1;

    @Configurable
    @Configurable.Comment("The number of ticks the relay delay is reduced by per tier of the CPU installed in a relay.")
    @Configurable.DecimalRange(min = 0, max = 10)
    public double relayDelayUpgrade = 1.5;

    @Configurable
    @Configurable.Comment("The amount by which the queue size increases per tier of the hard drive installed in a relay.")
    @Configurable.Range(min = 0, max = 1000)
    public int relayQueueSizeUpgrade = 10;

    @Configurable
    @Configurable.Comment({
            "The amount of packets a relay relays each cycle more per tier of the RAM installed in it, which",
            "increases by one per half-tier."
    })
    @Configurable.Range(min = 0, max = 100)
    public int relayAmountUpgrade = 1;

    /** The maximum wireless range of the tier of wireless network card. */
    @Configurable
    @Configurable.Comment("The range in blocks within which an MFU can reach the block it's bound to.")
    @Configurable.Range(min = 0, max = 128)
    public int mfuRange = 3;

    public double maxWirelessRange(int tier) {
        return maxWirelessRange[Math.max(0, Math.min(maxWirelessRange.length - 1, tier))];
    }
}
