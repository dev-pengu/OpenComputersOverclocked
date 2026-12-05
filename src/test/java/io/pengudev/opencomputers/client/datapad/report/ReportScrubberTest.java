package io.pengudev.opencomputers.client.datapad.report;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ReportScrubberTest {

    private static final String UUID = "069a79f4-44e9-4726-a5be-fca90e38aaf5";

    private final ReportScrubber scrubber = new ReportScrubber(withUuid(List.of(
            new ReportScrubber.Secret("/Users/alice", "home"),
            new ReportScrubber.Secret("alice", "user"),
            new ReportScrubber.Secret("Steve_42", "player"),
            new ReportScrubber.Secret("ab", "short"))));

    private static List<ReportScrubber.Secret> withUuid(List<ReportScrubber.Secret> secrets) {
        List<ReportScrubber.Secret> all = new ArrayList<>(secrets);
        all.addAll(ReportScrubber.uuid(UUID, "player id"));
        return all;
    }

    @Test
    void hidesThePlayerAndTheirId() {
        assertEquals("[12:00:01] [Server thread/INFO]: <player> joined the game",
                scrubber.scrub("[12:00:01] [Server thread/INFO]: Steve_42 joined the game"));
        assertEquals("UUID of player <player> is <player id>",
                scrubber.scrub("UUID of player steve_42 is " + UUID));
        assertEquals("id <player id>", scrubber.scrub("id " + UUID.replace("-", "")));
    }

    @Test
    void hidesTheHomeFolderBeforeTheUserName() {
        assertEquals("Loading <home>/Library/minecraft/mods",
                scrubber.scrub("Loading /Users/alice/Library/minecraft/mods"));
        assertEquals("C:<home>\\mods", scrubber.scrub("C:\\Users\\alice\\mods"));
        assertEquals("by <user>", scrubber.scrub("by Alice"));
    }

    @Test
    void leavesNamesInsideWordsAndShortSecrets() {
        assertEquals("Malice and alicecraft", scrubber.scrub("Malice and alicecraft"));
        assertEquals("tab ab", scrubber.scrub("tab ab"));
    }

    @Test
    void hidesAddressesButNotTimesOrVersions() {
        assertEquals("Connecting to <address>", scrubber.scrub("Connecting to 192.168.1.20:25565"));
        assertEquals("from <address>", scrubber.scrub("from 2001:db8:85a3:0:0:8a2e:370:7334"));
        assertEquals("from <address>", scrubber.scrub("from fe80::1"));
        assertEquals("[12:34:56] forge 47.4.13 mc 1.20.1", scrubber.scrub("[12:34:56] forge 47.4.13 mc 1.20.1"));
    }

    @Test
    void hidesEmailsTokensAndQueries() {
        assertEquals("mail <email>", scrubber.scrub("mail someone@example.com"));
        assertEquals("--accessToken <hidden> --version x", scrubber.scrub("--accessToken eyJhbGciOi.abc --version x"));
        assertEquals("password=<hidden>", scrubber.scrub("password=hunter2"));
        assertEquals("\"token\": \"<hidden>\"", scrubber.scrub("\"token\": \"abc123\""));
        assertEquals("GET https://example.com/api?<hidden>",
                scrubber.scrub("GET https://example.com/api?key=1&user=2"));
    }

    @Test
    void cutsLongLines() {
        String line = "x".repeat(ReportScrubber.MAX_LINE + 50);
        assertEquals(ReportScrubber.MAX_LINE + 3, scrubber.scrub(line).length());
    }

    @Test
    void keepsTheLastLinesWithoutChat() {
        List<String> lines = List.of("one", "[Render thread/INFO]: [System] [CHAT] <Bob> my secret", "two", "three");
        assertEquals(List.of("one", "two", "three"), scrubber.lastLines(lines, 10));
        assertEquals(List.of("two", "three"), scrubber.lastLines(lines, 2));
    }
}
