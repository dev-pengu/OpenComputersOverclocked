package io.pengudev.opencomputers.server.internet;

import io.pengudev.opencomputers.config.module.InternetConfig;
import io.pengudev.opencomputers.testutil.ServerSideExtension;

import com.google.common.net.InetAddresses;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.net.InetAddress;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerSideExtension.class)
class InternetFilterTest {

    private static boolean allowed(String ip) {
        InetAddress address = InetAddresses.forString(ip);
        return InternetFilter.isAllowed(address, ip);
    }

    private static void rules(String... rules) {
        ServerSideExtension.config(InternetConfig.class).filteringRules = rules;
    }

    @Test
    void defaultsDenyPrivateAndBogonAddresses() {
        assertFalse(allowed("127.0.0.1"), "loopback");
        assertFalse(allowed("192.168.1.10"), "site local");
        assertFalse(allowed("10.1.2.3"));
        assertFalse(allowed("169.254.0.1"), "link local");
        assertFalse(allowed("100.64.0.1"), "carrier grade NAT is a bogon");
        assertFalse(allowed("::1"));
        assertFalse(allowed("fc00::1"));
        assertTrue(allowed("1.1.1.1"));
        assertTrue(allowed("2606:4700:4700::1111"));
    }

    @Test
    void embeddedIpv4AddressesCantGetAroundRules() {
        // 6to4 with 192.168.1.1 embedded.
        assertFalse(allowed("2002:c0a8:0101::1"));
    }

    @Test
    void ipRulesMatchAddressesAndRanges() {
        rules("deny ip:1.1.1.1", "allow ip:8.8.0.0/16", "deny all");

        assertFalse(allowed("1.1.1.1"), "a public address, unlike in the original");
        assertTrue(allowed("8.8.8.8"));
        assertTrue(allowed("8.8.4.4"));
        assertFalse(allowed("9.9.9.9"), "denied by the last rule");
    }

    @Test
    void addressesNoRuleAppliesToAreDenied() {
        rules("allow ip:8.8.8.8");

        assertFalse(allowed("1.1.1.1"));
    }

    @Test
    void domainRulesMatchTheHostAndItsAddresses() throws Exception {
        rules("deny domain:localhost", "allow all");

        assertFalse(InternetFilter.isAllowed(InetAddresses.forString("1.2.3.4"), "localhost"), "by name");
        assertFalse(InternetFilter.isAllowed(InetAddress.getByName("localhost"), "other"), "by address");
        assertTrue(allowed("1.2.3.4"));
    }

    @Test
    void invalidRulesDisableInternetAccess() {
        rules("allow everything");

        assertTrue(InternetFilter.areRulesInvalid());
        assertFalse(InternetFilter.isAccessAllowed());
        assertFalse(allowed("1.1.1.1"));
    }

    @Test
    void accessNeedsHttpOrTcp() {
        ServerSideExtension.config(InternetConfig.class).enableHttp = false;
        ServerSideExtension.config(InternetConfig.class).enableTcp = false;

        assertFalse(InternetFilter.isAccessAllowed());
    }

    @Test
    void theRemovemePlaceholderMarksUnreviewedRules() {
        assertFalse(InternetFilter.areRulesReviewed());
        rules("deny private", "allow all");
        assertTrue(InternetFilter.areRulesReviewed());
        assertTrue(allowed("1.1.1.1"));
    }

    @Test
    void cidrRangesCoverTheirPrefix() {
        InetAddressRange range = InetAddressRange.parse("172.16.0.0", "12");

        assertTrue(range.matches(InetAddresses.forString("172.16.0.1")));
        assertTrue(range.matches(InetAddresses.forString("172.31.255.255")));
        assertFalse(range.matches(InetAddresses.forString("172.32.0.0")));
        assertFalse(range.matches(InetAddresses.forString("::1")), "other address families never match");
    }
}
