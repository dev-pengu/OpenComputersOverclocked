package io.pengudev.opencomputers.config.module;

import io.pengudev.opencomputers.Constants;

import dev.toma.configuration.config.Config;
import dev.toma.configuration.config.Configurable;

@Config(id = Constants.MOD_ID + "_internet", group = Constants.MOD_ID)
public class InternetConfig {

    @Configurable
    @Configurable.Comment({
            "Whether to allow HTTP requests via internet cards. When enabled, the `request` method on internet card",
            "components becomes available."
    })
    public boolean enableHttp = true;

    @Configurable
    @Configurable.Comment({
            "Whether to allow adding custom headers to HTTP requests."
    })
    public boolean enableHttpHeaders = true;

    @Configurable
    @Configurable.Comment({
            "Whether to allow TCP connections via internet cards. When enabled, the `connect` method on internet",
            "card components becomes available."
    })
    public boolean enableTcp = true;

    @Configurable
    @Configurable.Comment({
            "Filtering rules for the addresses internet cards may connect to. For each HTTP request or TCP",
            "connection, the rules are checked from first to last, and the first matching one applies; if none",
            "matches, the connection is denied. Rules are \"allow\" or \"deny\", followed by filters limiting what",
            "they apply to, all of which must match:",
            "- all: all addresses",
            "- default: the built-in rules (deny private, deny bogon, allow all); these may not be up to date, so",
            "  rely on them primarily as a fallback",
            "- private: private addresses (local, loopback, link local, site local)",
            "- bogon: known bogon addresses",
            "- ipv4, ipv6: IPv4 or IPv6 addresses",
            "- ipv4-embedded-ipv6: IPv4 addresses embedded in IPv6 addresses",
            "- ip:<address>: the IP address, or a range in CIDR notation (10.0.0.0/8)",
            "- domain:<domain>: the domain, and the addresses it resolves to when the rules are loaded (no",
            "  wildcards)",
            "The \"removeme\" rule does nothing, but while it's there dedicated servers warn about reviewing these",
            "rules on startup. Modpack authors are asked not to remove it; server administrators may remove it",
            "once they've adjusted the rules. By default all private addresses are blocked. This is only a thin",
            "layer of security, to keep players on a game hosted on a local machine out of the local network;",
            "server hosters are expected to also configure their network, e.g. with a firewall. Invalid rules",
            "disable internet access entirely."
    })
    public String[] filteringRules = { "removeme", "deny private", "deny bogon", "allow default" };

    @Configurable
    @Configurable.Comment({
            "The time in seconds to wait for a response to an HTTP request before giving up. Zero means requests",
            "never time out."
    })
    @Configurable.Range(min = 0, max = Integer.MAX_VALUE)
    public int requestTimeout = 0;

    @Configurable
    @Configurable.Comment({
            "The maximum number of connections (HTTP requests and TCP connections) each internet card can have open",
            "at a time."
    })
    @Configurable.Range(min = 0, max = Integer.MAX_VALUE)
    public int maxTcpConnections = 4;

    @Configurable
    @Configurable.Comment({
            "The number of threads for host name lookups and HTTP requests in the background. The more, the more",
            "connections can be opened at the same time without computers delaying each other. Takes effect after",
            "a restart."
    })
    @Configurable.Range(min = 1, max = 64)
    public int threads = 4;
}
