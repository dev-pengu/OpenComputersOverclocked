package io.pengudev.opencomputers.config.module;

import io.pengudev.opencomputers.Constants;

import dev.toma.configuration.config.Config;
import dev.toma.configuration.config.Configurable;

@Config(id = Constants.MOD_ID + "_network", group = Constants.MOD_ID)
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
}
