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
}
