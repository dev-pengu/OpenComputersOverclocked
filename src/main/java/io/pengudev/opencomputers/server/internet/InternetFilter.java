package io.pengudev.opencomputers.server.internet;

import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.InternetConfig;

import com.google.common.net.InetAddresses;

import java.io.FileNotFoundException;
import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.util.Arrays;
import java.util.List;

/**
 * Decides whether internet cards may connect to addresses, by the filtering rules in the internet config. The rules
 * are parsed once and again when they change, since domain rules look up their addresses.
 */
public final class InternetFilter {

    private static final String REMOVE_ME = "removeme";

    private static String[] parsedFrom;
    private static List<InternetFilteringRule> rules = List.of();

    private InternetFilter() {}

    private static synchronized List<InternetFilteringRule> rules() {
        String[] configured = ConfigModules.get(InternetConfig.class).filteringRules;
        if (!Arrays.equals(configured, parsedFrom)) {
            parsedFrom = configured.clone();
            rules = Arrays.stream(configured)
                    .filter(rule -> !rule.trim().equals(REMOVE_ME) && !rule.isBlank())
                    .map(InternetFilteringRule::new)
                    .toList();
        }
        return rules;
    }

    public static boolean isAccessConfigured() {
        InternetConfig config = ConfigModules.get(InternetConfig.class);
        return config.enableHttp || config.enableTcp;
    }

    public static boolean areRulesInvalid() {
        return rules().stream().anyMatch(InternetFilteringRule::isInvalid);
    }

    public static boolean areRulesReviewed() {
        return Arrays.stream(ConfigModules.get(InternetConfig.class).filteringRules)
                .noneMatch(rule -> rule.trim().equals(REMOVE_ME));
    }

    public static boolean isAccessAllowed() {
        return isAccessConfigured() && !areRulesInvalid();
    }

    public static boolean isAllowed(InetAddress address, String host) {
        if (!isAccessAllowed()) {
            return false;
        }
        List<InternetFilteringRule> rules = rules();
        if (address instanceof Inet6Address ipv6) {
            if (InetAddresses.hasEmbeddedIPv4ClientAddress(ipv6)) {
                Inet4Address ipv4 = InetAddresses.getEmbeddedIPv4ClientAddress(ipv6);
                if (Boolean.FALSE.equals(InternetFilteringRule.applyAll(rules, ipv4, host))) {
                    return false;
                }
            }
            return Boolean.TRUE.equals(InternetFilteringRule.applyAll(rules, ipv6, host));
        }
        if (address instanceof Inet4Address) {
            return Boolean.TRUE.equals(InternetFilteringRule.applyAll(rules, address, host));
        }
        OpenComputers.log().warn("Internet card blocked an unrecognized address type: {}", address);
        return false;
    }

    public static void check(InetAddress address, String host) throws FileNotFoundException {
        if (!isAllowed(address, host)) {
            throw new FileNotFoundException("address is not allowed");
        }
    }

    public static void warnOnServerStart(boolean isDedicated) {
        if (!isAccessConfigured()) {
            return;
        }
        if (areRulesInvalid()) {
            banner("Could not parse Internet Card filtering rules!", "Review the server log and adjust the",
                    "filtering rules in the internet config.", "Internet access has been disabled.");
        } else if (isDedicated && !areRulesReviewed()) {
            banner("It appears that you're running a dedicated", "server with OpenComputers installed! Make sure",
                    "to review the Internet Card filtering rules in", "the internet config.");
        }
    }

    private static void banner(String... lines) {
        OpenComputers.log().warn("####################################################");
        for (String line : lines) {
            OpenComputers.log().warn("# {} #", String.format("%-48s", line));
        }
        OpenComputers.log().warn("####################################################");
    }
}
