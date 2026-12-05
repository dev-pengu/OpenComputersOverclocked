package io.pengudev.opencomputers.client.datapad.report;

import io.pengudev.opencomputers.client.datapad.DataPadText;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class BugReportTest {

    @Test
    void jsonHasOnlyWhatWasChosen() {
        JsonObject json = JsonParser.parseString(new BugReport(BugReport.Category.VISUAL, " Screen flickers ",
                "It flickers.", "", "  ", null, null, null, null, null).toJson()).getAsJsonObject();
        assertEquals(BugReport.FORMAT, json.get("format").getAsInt());
        assertEquals("visual", json.get("category").getAsString());
        assertEquals("Screen flickers", json.get("title").getAsString());
        assertEquals("It flickers.", json.get("happened").getAsString());
        for (String left : List.of("expected", "steps", "game", "log", "crash", "player")) {
            assertFalse(json.has(left), left);
        }
    }

    @Test
    void jsonCarriesTheChosenParts() {
        JsonObject json = JsonParser.parseString(new BugReport(BugReport.Category.CRASH, "Crash", "Boom <b>",
                "No boom", "1. Place", Map.of("minecraft", "1.20.1"), List.of("forge 47"), List.of("line"),
                List.of("crash"), "Steve").toJson()).getAsJsonObject();
        assertEquals("Boom <b>", json.get("happened").getAsString());
        assertEquals("1.20.1", json.getAsJsonObject("game").get("minecraft").getAsString());
        assertEquals("forge 47", json.getAsJsonObject("game").getAsJsonArray("mods").get(0).getAsString());
        assertEquals("line", json.getAsJsonArray("log").get(0).getAsString());
        assertEquals("crash", json.getAsJsonArray("crash").get(0).getAsString());
        assertEquals("Steve", json.get("player").getAsString());
    }

    @Test
    void onlyAPreviewedConsentedReportCanBeSent() {
        ReportDraft draft = new ReportDraft();
        assertEquals(DataPadText.REPORT_NEED_TITLE, problem(draft, true, 0));
        draft.title = "Bug";
        assertEquals(DataPadText.REPORT_NEED_HAPPENED, problem(draft, true, 0));
        draft.happened = "Something went wrong";
        assertTrue(draft.writingProblem().isEmpty());
        assertEquals(DataPadText.REPORT_NOT_SET_UP, problem(draft, false, 0));
        assertEquals(DataPadText.REPORT_NEED_PREVIEW, problem(draft, true, 0));
        draft.preview = "{}";
        assertEquals(DataPadText.REPORT_NEED_CONSENT, problem(draft, true, 0));
        draft.consent = true;
        assertNull(problem(draft, true, 0));

        // Any change takes the preview and the consent back.
        draft.changed();
        assertNull(draft.preview);
        assertFalse(draft.consent);
    }

    @Test
    void waitsBetweenReports() {
        ReportDraft draft = new ReportDraft();
        draft.title = "Bug";
        draft.happened = "Something went wrong";
        draft.preview = "{}";
        draft.consent = true;
        draft.sentAt = 1000;
        assertEquals(DataPadText.REPORT_WAIT, problem(draft, true, 1000 + ReportDraft.COOLDOWN_MILLIS - 1));
        assertNull(problem(draft, true, 1000 + ReportDraft.COOLDOWN_MILLIS));
        draft.state = ReportDraft.State.SENDING;
        assertEquals(DataPadText.REPORT_SENDING, problem(draft, true, Long.MAX_VALUE / 2));
    }

    @Test
    void readsTheServicesAnswer() {
        assertEquals("ab12", ReportSender.field("{\"id\": \"ab12\"}", "id"));
        assertNull(ReportSender.field("not json", "id"));
        assertNull(ReportSender.field("", "id"));
        assertNull(ReportSender.field("{\"id\": {}}", "id"));
    }

    @Test
    void accountCheckIdIsTheReportsSha1LikeTheRelays() {
        // The relay's test uses the same value (mod-utils bug-report-relay, minecraft.test.ts).
        assertEquals("a9993e364706816aba3e25717850c26c9cd0d89d",
                ReportSender.serverId("abc".getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    }

    private static DataPadText problem(ReportDraft draft, boolean configured, long now) {
        return draft.sendProblem(configured, now).map(ReportDraft.Problem::text).orElse(null);
    }
}
