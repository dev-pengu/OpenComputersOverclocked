package io.pengudev.opencomputers.client.datapad.report;

import io.pengudev.opencomputers.client.datapad.DataPadText;

import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/**
 * The report being written, kept until the game closes, and how sending it went. Only what the player previewed is
 * sent: any change after the preview takes it, and the player's consent, back.
 */
public final class ReportDraft {

    /** How long to wait after sending one report before the next. */
    static final long COOLDOWN_MILLIS = 60_000;

    static final ReportDraft INSTANCE = new ReportDraft();

    BugReport.Category category = BugReport.Category.BUG;
    String title = "";
    String happened = "";
    String expected = "";
    String steps = "";
    boolean includeGame = true;
    boolean includeLog = false;
    boolean includeCrash = false;
    boolean includePlayer = false;

    /** The JSON the player previewed, exactly what Send sends, or null before a preview or after a change. */
    @Nullable
    String preview;
    boolean consent;

    enum State {
        IDLE,
        SENDING,
        SENT,
        FAILED
    }

    volatile State state = State.IDLE;
    /** The issue's id for a report sent, or why sending failed. */
    volatile @Nullable String detail;
    /** The issue's link for a report sent. */
    volatile @Nullable String link;
    volatile boolean tooMany;
    volatile long sentAt;
    /** Raised when a report went, for the form to empty its fields. */
    volatile boolean cleared;

    /** A problem keeping the report from being sent, as text for the player. */
    record Problem(DataPadText text, Object... args) {}

    /** Something in the report changed: the preview no longer shows it. */
    void changed() {
        preview = null;
        consent = false;
        if (state != State.SENDING) {
            state = State.IDLE;
            detail = null;
            link = null;
            tooMany = false;
        }
    }

    void clear() {
        category = BugReport.Category.BUG;
        title = happened = expected = steps = "";
        includeGame = true;
        includeLog = includeCrash = includePlayer = false;
        changed();
    }

    /** Whether the parts the player wrote are enough to preview. */
    Optional<Problem> writingProblem() {
        if (title.strip().length() < BugReport.TITLE_MIN) {
            return Optional.of(new Problem(DataPadText.REPORT_NEED_TITLE, BugReport.TITLE_MIN));
        }
        if (happened.strip().length() < BugReport.HAPPENED_MIN) {
            return Optional.of(new Problem(DataPadText.REPORT_NEED_HAPPENED));
        }
        return Optional.empty();
    }

    /** What keeps the report from being sent now, if anything. */
    Optional<Problem> sendProblem(boolean configured, long now) {
        Optional<Problem> writing = writingProblem();
        if (writing.isPresent()) {
            return writing;
        }
        if (!configured) {
            return Optional.of(new Problem(DataPadText.REPORT_NOT_SET_UP));
        }
        if (state == State.SENDING) {
            return Optional.of(new Problem(DataPadText.REPORT_SENDING));
        }
        long wait = sentAt + COOLDOWN_MILLIS - now;
        if (sentAt > 0 && wait > 0) {
            return Optional.of(new Problem(DataPadText.REPORT_WAIT, (wait + 999) / 1000));
        }
        if (preview == null) {
            return Optional.of(new Problem(DataPadText.REPORT_NEED_PREVIEW));
        }
        if (!consent) {
            return Optional.of(new Problem(DataPadText.REPORT_NEED_CONSENT));
        }
        return Optional.empty();
    }

    /**
     * The report as it would go now. Reads the log and crash report from disk, so it's built when the player asks for
     * the preview, not every frame.
     */
    BugReport build() {
        ReportScrubber scrubber = includeLog || includeCrash ? ReportGameData.scrubber() : null;
        List<String> crash = null;
        if (includeCrash && category == BugReport.Category.CRASH) {
            Optional<Path> report = ReportGameData.lastCrash();
            crash = report.map(path -> ReportGameData.crash(path, scrubber)).orElse(null);
        }
        return new BugReport(category, title, happened, expected, steps,
                includeGame ? ReportGameData.game() : null,
                includeGame ? ReportGameData.mods() : null,
                includeLog ? ReportGameData.log(scrubber) : null,
                crash,
                includePlayer ? ReportGameData.playerName() : null);
    }
}
