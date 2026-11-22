package io.pengudev.opencomputers.server.internet;

import io.pengudev.opencomputers.OpenComputers;

import com.google.common.net.InetAddresses;
import lombok.Getter;
import org.jetbrains.annotations.Nullable;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BiPredicate;

/**
 * A rule for the addresses internet cards may connect to, like {@code deny private} or {@code allow ip:1.2.3.0/24},
 * see the internet config. A rule whose filters all match an address allows or denies it; otherwise it doesn't
 * apply. Invalid rules deny everything.
 */
public final class InternetFilteringRule {

    private static final List<InternetFilteringRule> DEFAULT_RULES = List.of(
            new InternetFilteringRule("deny private"),
            new InternetFilteringRule("deny bogon"),
            new InternetFilteringRule("allow all"));

    private static final List<InetAddressRange> BOGONS = Arrays.stream(new String[] {
            "0.0.0.0/8", "10.0.0.0/8", "100.64.0.0/10", "127.0.0.0/8", "169.254.0.0/16", "172.16.0.0/12",
            "192.0.0.0/24", "192.0.2.0/24", "192.168.0.0/16", "198.18.0.0/15", "198.51.100.0/24",
            "203.0.113.0/24", "224.0.0.0/3", "::/128", "::1/128", "::ffff:0:0/96", "::/96", "100::/64",
            "2001:10::/28", "2001:db8::/32", "fc00::/7", "fe80::/10", "fec0::/10", "ff00::/8" })
            .map(range -> range.split("/", 2))
            .map(parts -> InetAddressRange.parse(parts[0], parts[1]))
            .toList();

    private final String rule;
    private final boolean allow;
    private final List<BiPredicate<InetAddress, String>> filters = new ArrayList<>();
    @Getter
    private final boolean invalid;

    public InternetFilteringRule(String rule) {
        this.rule = rule;
        boolean allow = false;
        boolean invalid = false;
        try {
            String[] parts = rule.trim().split(" ");
            allow = switch (parts[0]) {
                case "allow" -> true;
                case "deny" -> false;
                default -> throw new IllegalArgumentException("rules must start with allow or deny");
            };
            for (int i = 1; i < parts.length; i++) {
                filters.add(parseFilter(parts[i], allow));
            }
        } catch (RuntimeException | UnknownHostException e) {
            OpenComputers.log().error("Invalid internet filtering rule in the configuration: \"{}\".", rule, e);
            invalid = true;
        }
        this.allow = allow;
        this.invalid = invalid;
    }

    private static BiPredicate<InetAddress, String> parseFilter(String filter, boolean allow)
                                                                                              throws UnknownHostException {
        String[] parts = filter.split(":", 2);
        return switch (parts[0]) {
            case "all" -> (address, host) -> true;
            case "default" -> allow ? (address, host) -> Boolean.TRUE.equals(applyAll(DEFAULT_RULES, address, host)) :
                    (address, host) -> false;
            case "private" -> (address, host) -> isPrivate(address);
            case "bogon" -> (address, host) -> BOGONS.stream().anyMatch(range -> range.matches(address));
            case "ipv4" -> (address, host) -> address instanceof Inet4Address;
            case "ipv6" -> (address, host) -> address instanceof Inet6Address;
            case "ipv4-embedded-ipv6" -> (address, host) -> address instanceof Inet6Address ipv6 &&
                    InetAddresses.hasEmbeddedIPv4ClientAddress(ipv6);
            case "domain" -> {
                String domain = parts[1];
                List<InetAddress> addresses = List.of(InetAddress.getAllByName(domain));
                yield (address, host) -> domain.equals(host) || addresses.contains(address);
            }
            case "ip" -> {
                String[] ip = parts[1].split("/", 2);
                if (ip.length == 2) {
                    InetAddressRange range = InetAddressRange.parse(ip[0], ip[1]);
                    yield (address, host) -> range.matches(address);
                }
                InetAddress single = InetAddresses.forString(ip[0]);
                yield (address, host) -> single.equals(address);
            }
            default -> throw new IllegalArgumentException("unknown filter: " + parts[0]);
        };
    }

    private static boolean isPrivate(InetAddress address) {
        return address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress() ||
                address.isSiteLocalAddress();
    }

    public @Nullable Boolean apply(InetAddress address, String host) {
        if (invalid) {
            return false;
        }
        for (BiPredicate<InetAddress, String> filter : filters) {
            if (!filter.test(address, host)) {
                return null;
            }
        }
        return allow;
    }

    public static @Nullable Boolean applyAll(List<InternetFilteringRule> rules, InetAddress address, String host) {
        for (InternetFilteringRule rule : rules) {
            Boolean result = rule.apply(address, host);
            if (result != null) {
                return result;
            }
        }
        return null;
    }

    @Override
    public String toString() {
        return rule;
    }
}
