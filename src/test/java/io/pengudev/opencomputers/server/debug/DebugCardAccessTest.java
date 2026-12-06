package io.pengudev.opencomputers.server.debug;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class DebugCardAccessTest {

    @Test
    void whitelistChecksPlayersAndNonces(@TempDir Path dir) {
        Path file = dir.resolve("oc").resolve("whitelist.txt");
        DebugCardAccess.Whitelist whitelist = new DebugCardAccess.Whitelist(file);

        assertNotNull(whitelist.check(null), "unbound cards are denied");
        assertNotNull(whitelist.check(new DebugCardAccess.Context("Steve", "")), "not whitelisted");

        whitelist.add("Steve");
        String nonce = whitelist.nonce("steve");
        assertNotNull(nonce);
        assertNull(whitelist.check(new DebugCardAccess.Context("Steve", nonce)));

        whitelist.invalidate("Steve");
        assertNotNull(whitelist.check(new DebugCardAccess.Context("Steve", nonce)), "old cards are invalidated");

        assertEquals(whitelist.nonce("Steve"), new DebugCardAccess.Whitelist(file).nonce("Steve"), "saved");
        whitelist.remove("Steve");
        assertFalse(new DebugCardAccess.Whitelist(file).isWhitelisted("Steve"));
    }
}
