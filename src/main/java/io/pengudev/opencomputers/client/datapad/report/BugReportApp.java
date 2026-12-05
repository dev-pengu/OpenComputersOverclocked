package io.pengudev.opencomputers.client.datapad.report;

import io.pengudev.opencomputers.client.datapad.DataPadText;
import io.pengudev.opencomputers.client.datapad.DataPadTheme;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ClientConfig;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The Data Pad's bug report app: a form on the left (kind of problem, title, what happened, what was expected, steps)
 * and on the right what gets sent, the preview and Send. The preview takes the form's place and shows the JSON that
 * goes, exactly; Send sends only that, once the player ticked that they've seen it.
 */
public final class BugReportApp {

    /** What the app needs from the Data Pad. */
    public interface Host {

        Font font();

        void click();

        void openUrl(String url);

        void tooltip(List<Component> lines);
    }

    private static final int TAB_HEIGHT = 14;
    private static final int LABEL = 11;
    private static final int GAP = 6;
    private static final int TITLE_HEIGHT = 14;
    private static final int BUTTON = 16;
    private static final int CHECK = 9;
    private static final int MIN_AREA = 20;
    private static final long CLEAR_CONFIRM_MILLIS = 3000;

    /** Whether the left side shows the preview instead of the form; kept between openings. */
    private static boolean showingPreview;

    private final Host host;
    private final Font font;
    private final ReportDraft draft = ReportDraft.INSTANCE;
    private final int x, y, width, height;
    private final int formWidth, panelX, panelWidth;

    private final EditBox title;
    private final int titleY;
    private final DataPadTextArea happened, expected, steps;
    private final List<DataPadTextArea> areas;
    /** The field with the keyboard: 0 the title, 1-3 the areas, -1 none. */
    private int focus = -1;
    private @Nullable DataPadTextArea dragging;

    private List<FormattedCharSequence> previewLines = List.of();
    private double previewScroll;
    private boolean draggingPreview;

    /** The panel on the right scrolls when it doesn't fit, e.g. at large GUI scales. */
    private double panelScroll;
    private int panelContentHeight;
    private boolean draggingPanel;
    /** The width the panel's content is laid out in, leaving room for its scrollbar. */
    private final int panelInner;

    private boolean crashFound;
    private long clearArmedAt;

    /** What can be clicked on the right, as last drawn. */
    private final List<Hit> hits = new ArrayList<>();

    private record Hit(int x, int y, int width, int height, Runnable action) {

        /** The part of the hit inside the band from top to bottom, or null if none. */
        @Nullable
        Hit clip(int top, int bottom) {
            int from = Math.max(y, top);
            int to = Math.min(y + height, bottom);
            return to <= from ? null : new Hit(x, from, width, to - from, action);
        }

        boolean inside(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
        }
    }

    public BugReportApp(Host host, int x, int y, int width, int height) {
        this.host = host;
        this.font = host.font();
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.formWidth = (width - 13) * 11 / 20;
        this.panelX = x + formWidth + 13;
        this.panelWidth = x + width - panelX;
        this.panelInner = panelWidth - 6;

        int top = y + TAB_HEIGHT + GAP;
        titleY = top + LABEL;
        title = new EditBox(font, x + 3, titleY + 3, formWidth - 6, TITLE_HEIGHT - 4,
                DataPadText.REPORT_FIELD_TITLE.text());
        title.setBordered(false);
        title.setMaxLength(BugReport.TITLE_MAX);
        title.setTextColor(DataPadTheme.TEXT);
        title.setHint(hint(DataPadText.REPORT_HINT_TITLE));
        title.setValue(draft.title);
        title.setResponder(value -> {
            draft.title = value;
            draft.changed();
        });

        // The rest of the height goes to the three areas, half to what happened.
        int areasTop = titleY + TITLE_HEIGHT + GAP;
        int free = Math.max(3 * MIN_AREA, y + height - areasTop - 3 * LABEL - 2 * GAP);
        int happenedHeight = Math.max(MIN_AREA, free / 2);
        int expectedHeight = Math.max(MIN_AREA, (free - happenedHeight) / 2);
        int stepsHeight = Math.max(MIN_AREA, free - happenedHeight - expectedHeight);
        int areaY = areasTop + LABEL;
        happened = new DataPadTextArea(font, x, areaY, formWidth, happenedHeight,
                () -> (draft.category == BugReport.Category.CRASH ? DataPadText.REPORT_HINT_HAPPENED_CRASH :
                        DataPadText.REPORT_HINT_HAPPENED).text(),
                BugReport.HAPPENED_MAX, draft.happened, value -> {
                    draft.happened = value;
                    draft.changed();
                });
        areaY += happenedHeight + GAP + LABEL;
        expected = new DataPadTextArea(font, x, areaY, formWidth, expectedHeight,
                DataPadText.REPORT_HINT_OPTIONAL::text, BugReport.DETAIL_MAX, draft.expected, value -> {
                    draft.expected = value;
                    draft.changed();
                });
        areaY += expectedHeight + GAP + LABEL;
        steps = new DataPadTextArea(font, x, areaY, formWidth, stepsHeight,
                DataPadText.REPORT_HINT_STEPS::text, BugReport.DETAIL_MAX, draft.steps, value -> {
                    draft.steps = value;
                    draft.changed();
                });
        areas = List.of(happened, expected, steps);

        crashFound = ReportGameData.lastCrash().isPresent();
        if (showingPreview && draft.preview != null) {
            wrapPreview();
        } else {
            showingPreview = false;
        }
    }

    private static Component hint(DataPadText text) {
        return text.text().withStyle(Style.EMPTY.withColor(TextColor.fromRgb(DataPadTheme.DIM & 0xFFFFFF)));
    }

    private static ClientConfig config() {
        return ConfigModules.get(ClientConfig.class);
    }

    // ----------------------------------------------------------------------- //

    public void tick() {
        title.tick();
        areas.forEach(DataPadTextArea::tick);
        if (draft.cleared) {
            draft.cleared = false;
            reset();
        }
    }

    /** Shows the draft's fields again after it was emptied. */
    private void reset() {
        title.setResponder(value -> {});
        title.setValue(draft.title);
        title.setResponder(value -> {
            draft.title = value;
            draft.changed();
        });
        happened.reset(draft.happened);
        expected.reset(draft.expected);
        steps.reset(draft.steps);
        showingPreview = false;
        setFocus(-1);
    }

    private void setFocus(int index) {
        focus = index;
        title.setFocused(index == 0);
        for (int i = 0; i < areas.size(); i++) {
            areas.get(i).focus(index == i + 1);
        }
    }

    /** Whether a field has the keyboard, so keys are typing, not shortcuts. */
    public boolean typing() {
        return focus >= 0;
    }

    // ----------------------------------------------------------------------- //

    public void render(GuiGraphics graphics, int mouseX, int mouseY) {
        hits.clear();
        if (showingPreview && draft.preview != null) {
            renderPreview(graphics, mouseX, mouseY);
        } else {
            showingPreview = false;
            renderForm(graphics, mouseX, mouseY);
        }
        graphics.fill(panelX - 7, y, panelX - 6, y + height, DataPadTheme.FAINT);
        renderPanel(graphics, mouseX, mouseY);
    }

    private void renderForm(GuiGraphics graphics, int mouseX, int mouseY) {
        BugReport.Category[] categories = BugReport.Category.values();
        int tabWidth = (formWidth - 2 * (categories.length - 1)) / categories.length;
        for (int i = 0; i < categories.length; i++) {
            BugReport.Category category = categories[i];
            int tabX = x + i * (tabWidth + 2);
            boolean active = draft.category == category;
            boolean hovered = !active && inside(mouseX, mouseY, tabX, y, tabWidth, TAB_HEIGHT);
            graphics.fill(tabX, y, tabX + tabWidth, y + TAB_HEIGHT, active ? DataPadTheme.SELECTED :
                    hovered ? DataPadTheme.HOVER : DataPadTheme.SLOT);
            graphics.fill(tabX, y + TAB_HEIGHT - 1, tabX + tabWidth, y + TAB_HEIGHT, active ? DataPadTheme.ACCENT :
                    DataPadTheme.FAINT);
            String label = font.plainSubstrByWidth(categoryText(category).text().getString(), tabWidth - 4);
            graphics.drawString(font, label, tabX + (tabWidth - font.width(label)) / 2, y + 3,
                    active ? DataPadTheme.ACCENT : hovered ? DataPadTheme.BRIGHT : DataPadTheme.DIM, false);
            hits.add(new Hit(tabX, y, tabWidth, TAB_HEIGHT, () -> chooseCategory(category)));
        }

        label(graphics, DataPadText.REPORT_FIELD_TITLE, titleY - LABEL);
        boolean titleHovered = focus != 0 && inside(mouseX, mouseY, x, titleY, formWidth, TITLE_HEIGHT);
        graphics.fill(x, titleY, x + formWidth, titleY + TITLE_HEIGHT, titleHovered ? DataPadTheme.HOVER :
                DataPadTheme.SLOT);
        graphics.fill(x, titleY + TITLE_HEIGHT - 1, x + formWidth, titleY + TITLE_HEIGHT,
                focus == 0 ? DataPadTheme.ACCENT : DataPadTheme.RULE);
        title.render(graphics, mouseX, mouseY, 0);

        label(graphics, DataPadText.REPORT_FIELD_HAPPENED, happened.y - LABEL);
        label(graphics, DataPadText.REPORT_FIELD_EXPECTED, expected.y - LABEL);
        label(graphics, DataPadText.REPORT_FIELD_STEPS, steps.y - LABEL);
        for (DataPadTextArea area : areas) {
            area.render(graphics, mouseX, mouseY);
        }
    }

    private void label(GuiGraphics graphics, DataPadText text, int labelY) {
        graphics.drawString(font, text.text(), x + 1, labelY + 1, DataPadTheme.TEXT, false);
    }

    private static DataPadText categoryText(BugReport.Category category) {
        return switch (category) {
            case CRASH -> DataPadText.REPORT_CATEGORY_CRASH;
            case BUG -> DataPadText.REPORT_CATEGORY_BUG;
            case VISUAL -> DataPadText.REPORT_CATEGORY_VISUAL;
            case SLOW -> DataPadText.REPORT_CATEGORY_SLOW;
            case OTHER -> DataPadText.REPORT_CATEGORY_OTHER;
        };
    }

    private int previewTop() {
        return y + LABEL;
    }

    private int previewHeight() {
        return y + height - previewTop();
    }

    private void renderPreview(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, DataPadText.REPORT_PREVIEW_HEADER.text(), x + 1, y + 1, DataPadTheme.ACCENT, false);
        int top = previewTop();
        int boxHeight = previewHeight();
        graphics.fill(x, top, x + formWidth, top + boxHeight, DataPadTheme.SLOT);
        graphics.enableScissor(x + 1, top + 1, x + formWidth - 1, top + boxHeight - 1);
        int lineY = top + 3 - (int) previewScroll;
        for (FormattedCharSequence line : previewLines) {
            if (lineY + 9 >= top && lineY <= top + boxHeight) {
                graphics.drawString(font, line, x + 3, lineY, DataPadTheme.CODE, false);
            }
            lineY += 9;
        }
        graphics.disableScissor();
        DataPadTheme.scrollbar(graphics, x + formWidth - 3, top + 1, boxHeight - 2, previewScroll,
                previewContentHeight());
    }

    private int previewContentHeight() {
        return previewLines.size() * 9 + 6;
    }

    private void wrapPreview() {
        List<FormattedCharSequence> lines = new ArrayList<>();
        if (draft.preview != null) {
            for (String line : draft.preview.split("\n")) {
                lines.addAll(font.split(Component.literal(line), formWidth - 10));
            }
        }
        previewLines = lines;
        previewScroll = Mth.clamp(previewScroll, 0, Math.max(0, previewContentHeight() - previewHeight()));
    }

    private void renderPanel(GuiGraphics graphics, int realMouseX, int realMouseY) {
        // Outside the panel's view nothing in it is hovered.
        boolean mouseIn = inside(realMouseX, realMouseY, panelX - 2, y, panelWidth + 2, height);
        int mouseX = mouseIn ? realMouseX : Integer.MIN_VALUE / 2;
        int mouseY = mouseIn ? realMouseY : Integer.MIN_VALUE / 2;
        int firstHit = hits.size();
        graphics.enableScissor(panelX - 2, y, panelX + panelWidth, y + height);

        int top = y + 1 - (int) panelScroll;
        int py = top;
        graphics.drawString(font, DataPadText.REPORT_WHAT_IS_SENT.text(), panelX, py, DataPadTheme.ACCENT, false);
        py += 15;
        py = checkbox(graphics, py, DataPadText.REPORT_INCLUDE_GAME.text(), draft.includeGame, true, mouseX, mouseY,
                () -> draft.includeGame = !draft.includeGame);
        py = checkbox(graphics, py, DataPadText.REPORT_INCLUDE_LOG.text(), draft.includeLog, true, mouseX, mouseY,
                () -> draft.includeLog = !draft.includeLog);
        if (draft.category == BugReport.Category.CRASH) {
            py = checkbox(graphics, py, (crashFound ? DataPadText.REPORT_INCLUDE_CRASH :
                    DataPadText.REPORT_NO_CRASH).text(), draft.includeCrash && crashFound, crashFound, mouseX, mouseY,
                    () -> draft.includeCrash = !draft.includeCrash);
        }
        py = checkbox(graphics, py, DataPadText.REPORT_INCLUDE_PLAYER.text(), draft.includePlayer, true, mouseX,
                mouseY, () -> draft.includePlayer = !draft.includePlayer);

        py += 3;
        for (FormattedCharSequence line : font.split(DataPadText.REPORT_EXPLAIN.text(), panelInner)) {
            graphics.drawString(font, line, panelX, py, DataPadTheme.DIM, false);
            py += 10;
        }
        py += 6;
        py = checkboxRow(graphics, py, DataPadText.REPORT_CONSENT.text(), draft.consent, draft.preview != null,
                mouseX, mouseY, () -> draft.consent = !draft.consent);

        py += 6;
        boolean previewing = showingPreview && draft.preview != null;
        boolean canPreview = previewing || draft.writingProblem().isEmpty();
        Optional<ReportDraft.Problem> problem = draft.sendProblem(!config().bugReportUrl().isEmpty(),
                Util.getMillis());
        py = buttonPair(graphics, py, mouseX, mouseY,
                (previewing ? DataPadText.REPORT_EDIT : DataPadText.REPORT_PREVIEW).text(), canPreview,
                this::togglePreview, DataPadText.REPORT_SEND.text(), problem.isEmpty(), this::send,
                List.of(DataPadText.REPORT_EDIT.text(), DataPadText.REPORT_PREVIEW.text(),
                        DataPadText.REPORT_SEND.text()));
        py += 5;

        Component status;
        int color;
        if (draft.state == ReportDraft.State.SENT) {
            status = draft.detail == null ? DataPadText.REPORT_SENT.text() :
                    DataPadText.REPORT_SENT_REFERENCE.text(draft.detail);
            color = DataPadTheme.ACCENT;
        } else if (draft.state == ReportDraft.State.FAILED) {
            status = draft.tooMany ? DataPadText.REPORT_TOO_MANY.text() :
                    DataPadText.REPORT_FAILED.text(String.valueOf(draft.detail));
            color = DataPadTheme.ERROR;
        } else if (problem.isPresent()) {
            status = problem.get().text().text(problem.get().args());
            color = draft.state == ReportDraft.State.SENDING ? DataPadTheme.DIM : DataPadTheme.WARNING;
        } else {
            status = null;
            color = 0;
        }
        if (status != null) {
            for (FormattedCharSequence line : font.split(status, panelInner)) {
                graphics.drawString(font, line, panelX, py, color, false);
                py += 10;
            }
        }
        String link = draft.state == ReportDraft.State.SENT ? draft.link : null;
        if (link != null && link.startsWith("https://")) {
            py += 3;
            button(graphics, panelX, py, panelInner, DataPadText.REPORT_VIEW_ISSUE.text(
                    draft.detail == null ? "" : draft.detail), true, mouseX, mouseY, () -> host.openUrl(link));
            py += BUTTON;
        }

        // Clear and Discord sit at the bottom when there's room, else after the rest.
        boolean armed = Util.getMillis() - clearArmedAt < CLEAR_CONFIRM_MILLIS;
        List<Component> bottomLabels = List.of(DataPadText.REPORT_CLEAR.text(),
                DataPadText.REPORT_CLEAR_CONFIRM.text(), DataPadText.REPORT_DISCORD.text());
        int bottomHeight = stacked(bottomLabels) ? 2 * BUTTON + 4 : BUTTON;
        int bottomY = Math.max(py + 8, y + height - bottomHeight - (int) panelScroll);
        String invite = config().discordInvite();
        boolean discord = !invite.isEmpty();
        buttonPair(graphics, bottomY, mouseX, mouseY,
                (armed ? DataPadText.REPORT_CLEAR_CONFIRM : DataPadText.REPORT_CLEAR).text(), true, this::clear,
                DataPadText.REPORT_DISCORD.text(), discord, () -> host.openUrl(invite), bottomLabels);
        if (!discord && overDisabledSecond(bottomY, bottomLabels, mouseX, mouseY)) {
            host.tooltip(List.of(DataPadText.REPORT_NO_DISCORD.text()));
        }
        graphics.disableScissor();

        panelContentHeight = bottomY + bottomHeight - top + 1;
        panelScroll = clampPanelScroll(panelScroll);
        DataPadTheme.scrollbar(graphics, panelX + panelWidth - 2, y, height, panelScroll, panelContentHeight);

        // What's scrolled out of view can't be clicked.
        for (int i = hits.size() - 1; i >= firstHit; i--) {
            Hit clipped = hits.get(i).clip(y, y + height);
            if (clipped == null) {
                hits.remove(i);
            } else {
                hits.set(i, clipped);
            }
        }
    }

    private double clampPanelScroll(double value) {
        return Mth.clamp(value, 0, Math.max(0, panelContentHeight - height));
    }

    /** Whether two buttons with any of these labels don't fit side by side, and go one above the other. */
    private boolean stacked(List<Component> labels) {
        int half = (panelInner - 6) / 2;
        return labels.stream().anyMatch(label -> font.width(label) + 8 > half);
    }

    /** Two buttons side by side, or one above the other if they don't fit; returns the y below them. */
    private int buttonPair(GuiGraphics graphics, int rowY, int mouseX, int mouseY, Component first,
                           boolean firstEnabled, Runnable firstAction, Component second, boolean secondEnabled,
                           Runnable secondAction, List<Component> labels) {
        if (stacked(labels)) {
            button(graphics, panelX, rowY, panelInner, first, firstEnabled, mouseX, mouseY, firstAction);
            button(graphics, panelX, rowY + BUTTON + 4, panelInner, second, secondEnabled, mouseX, mouseY,
                    secondAction);
            return rowY + 2 * BUTTON + 4;
        }
        int half = (panelInner - 6) / 2;
        button(graphics, panelX, rowY, half, first, firstEnabled, mouseX, mouseY, firstAction);
        button(graphics, panelX + half + 6, rowY, panelInner - half - 6, second, secondEnabled, mouseX, mouseY,
                secondAction);
        return rowY + BUTTON;
    }

    /** Whether the mouse is over the second button of a pair. */
    private boolean overDisabledSecond(int rowY, List<Component> labels, int mouseX, int mouseY) {
        if (stacked(labels)) {
            return inside(mouseX, mouseY, panelX, rowY + BUTTON + 4, panelInner, BUTTON);
        }
        int half = (panelInner - 6) / 2;
        return inside(mouseX, mouseY, panelX + half + 6, rowY, panelInner - half - 6, BUTTON);
    }

    /** A box ticking a part of the report in or out; changes the report. */
    private int checkbox(GuiGraphics graphics, int rowY, Component label, boolean checked, boolean enabled,
                         int mouseX, int mouseY, Runnable toggle) {
        return checkboxRow(graphics, rowY, label, checked, enabled, mouseX, mouseY, () -> {
            toggle.run();
            draft.changed();
            if (showingPreview) {
                preview();
            }
        });
    }

    private int checkboxRow(GuiGraphics graphics, int rowY, Component label, boolean checked, boolean enabled,
                            int mouseX, int mouseY, Runnable toggle) {
        List<FormattedCharSequence> lines = font.split(label, panelInner - CHECK - 6);
        int rowHeight = Math.max(CHECK + 2, lines.size() * 10);
        boolean hovered = enabled && inside(mouseX, mouseY, panelX - 2, rowY - 2, panelInner + 2, rowHeight + 2);
        if (hovered) {
            graphics.fill(panelX - 2, rowY - 2, panelX + panelInner, rowY + rowHeight, DataPadTheme.HOVER);
        }
        DataPadTheme.frame(graphics, panelX, rowY, CHECK, CHECK, enabled ? hovered ? DataPadTheme.ACCENT :
                DataPadTheme.DIM : DataPadTheme.FAINT);
        if (checked) {
            graphics.fill(panelX + 2, rowY + 2, panelX + CHECK - 2, rowY + CHECK - 2, enabled ? DataPadTheme.ACCENT :
                    DataPadTheme.FAINT);
        }
        int lineY = rowY + 1;
        for (FormattedCharSequence line : lines) {
            graphics.drawString(font, line, panelX + CHECK + 6, lineY, enabled ? hovered ? DataPadTheme.BRIGHT :
                    DataPadTheme.TEXT : DataPadTheme.FAINT, false);
            lineY += 10;
        }
        if (enabled) {
            hits.add(new Hit(panelX - 2, rowY - 2, panelInner + 2, rowHeight + 2, toggle));
        }
        return rowY + rowHeight + 4;
    }

    private void button(GuiGraphics graphics, int buttonX, int buttonY, int buttonWidth, Component label,
                        boolean enabled, int mouseX, int mouseY, Runnable action) {
        boolean hovered = enabled && inside(mouseX, mouseY, buttonX, buttonY, buttonWidth, BUTTON);
        graphics.fill(buttonX, buttonY, buttonX + buttonWidth, buttonY + BUTTON, hovered ? DataPadTheme.SELECTED :
                DataPadTheme.SLOT);
        graphics.fill(buttonX, buttonY + BUTTON - 1, buttonX + buttonWidth, buttonY + BUTTON, enabled ?
                hovered ? DataPadTheme.ACCENT : DataPadTheme.RULE : DataPadTheme.FAINT);
        String text = font.plainSubstrByWidth(label.getString(), buttonWidth - 4);
        graphics.drawString(font, text, buttonX + (buttonWidth - font.width(text)) / 2, buttonY + 4,
                enabled ? hovered ? DataPadTheme.BRIGHT : DataPadTheme.TEXT : DataPadTheme.FAINT, false);
        if (enabled) {
            hits.add(new Hit(buttonX, buttonY, buttonWidth, BUTTON, action));
        }
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    // ----------------------------------------------------------------------- //

    private void chooseCategory(BugReport.Category category) {
        if (draft.category != category) {
            draft.category = category;
            draft.changed();
            crashFound = ReportGameData.lastCrash().isPresent();
        }
    }

    private void togglePreview() {
        if (showingPreview) {
            showingPreview = false;
        } else {
            setFocus(-1);
            preview();
            previewScroll = 0;
        }
    }

    /** Builds the report as it would go now and shows it. */
    private void preview() {
        if (draft.writingProblem().isPresent()) {
            showingPreview = false;
            return;
        }
        draft.preview = draft.build().toJson();
        showingPreview = true;
        wrapPreview();
    }

    private void send() {
        String json = draft.preview;
        if (json == null) {
            return;
        }
        draft.state = ReportDraft.State.SENDING;
        draft.detail = null;
        ReportSender.send(config().bugReportUrl(), json, ReportGameData.modVersion())
                .thenAccept(result -> Minecraft.getInstance().execute(() -> finished(result)));
    }

    /** On the render thread, whether or not the Data Pad is still open. */
    private static void finished(ReportSender.Result result) {
        ReportDraft draft = ReportDraft.INSTANCE;
        if (result.sent()) {
            draft.clear();
            draft.state = ReportDraft.State.SENT;
            draft.detail = result.reference();
            draft.link = result.url();
            draft.sentAt = Util.getMillis();
            draft.cleared = true;
        } else {
            draft.state = ReportDraft.State.FAILED;
            draft.detail = result.error();
            draft.tooMany = result.tooMany();
        }
    }

    private void clear() {
        long now = Util.getMillis();
        if (now - clearArmedAt < CLEAR_CONFIRM_MILLIS) {
            clearArmedAt = 0;
            draft.clear();
            reset();
        } else {
            clearArmedAt = now;
        }
    }

    // ----------------------------------------------------------------------- //

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return false;
        }
        for (Hit hit : List.copyOf(hits)) {
            if (hit.inside(mouseX, mouseY)) {
                host.click();
                hit.action().run();
                return true;
            }
        }
        if (panelContentHeight > height && inside(mouseX, mouseY, panelX + panelWidth - 4, y, 6, height)) {
            draggingPanel = true;
            dragPanel(mouseY);
            return true;
        }
        if (showingPreview) {
            if (inside(mouseX, mouseY, x + formWidth - 4, previewTop(), 6, previewHeight())) {
                draggingPreview = true;
                dragPreview(mouseY);
                return true;
            }
            setFocus(-1);
            return false;
        }
        if (inside(mouseX, mouseY, x, titleY, formWidth, TITLE_HEIGHT)) {
            setFocus(0);
            title.mouseClicked(Mth.clamp(mouseX, title.getX(), title.getX() + title.getWidth() - 1),
                    title.getY() + 1, button);
            return true;
        }
        for (int i = 0; i < areas.size(); i++) {
            DataPadTextArea area = areas.get(i);
            if (area.inside(mouseX, mouseY)) {
                setFocus(i + 1);
                area.mouseClicked(mouseX, mouseY);
                dragging = area;
                return true;
            }
        }
        setFocus(-1);
        return false;
    }

    public boolean mouseDragged(double mouseX, double mouseY) {
        if (dragging != null) {
            dragging.mouseDragged(mouseX, mouseY);
            return true;
        }
        if (draggingPreview) {
            dragPreview(mouseY);
            return true;
        }
        if (draggingPanel) {
            dragPanel(mouseY);
            return true;
        }
        return false;
    }

    private void dragPanel(double mouseY) {
        double fraction = (mouseY - y) / height;
        panelScroll = clampPanelScroll(fraction * panelContentHeight - height / 2.0);
    }

    public void mouseReleased() {
        dragging = null;
        draggingPreview = false;
        draggingPanel = false;
    }

    private void dragPreview(double mouseY) {
        double fraction = (mouseY - previewTop()) / previewHeight();
        previewScroll = Mth.clamp(fraction * previewContentHeight() - previewHeight() / 2.0, 0,
                Math.max(0, previewContentHeight() - previewHeight()));
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (mouseX >= panelX - 6) {
            panelScroll = clampPanelScroll(panelScroll - delta * 18);
            return true;
        }
        if (showingPreview) {
            previewScroll = Mth.clamp(previewScroll - delta * 18, 0,
                    Math.max(0, previewContentHeight() - previewHeight()));
            return true;
        }
        for (DataPadTextArea area : areas) {
            if (area.mouseScrolled(mouseX, mouseY, delta)) {
                return true;
            }
        }
        return false;
    }

    /** Handles the key if a field has the keyboard, or it's one of the app's; Escape first leaves the field. */
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (key == GLFW.GLFW_KEY_TAB && !showingPreview) {
            int fields = areas.size() + 1;
            setFocus(Math.floorMod(focus + (Screen.hasShiftDown() ? -1 : 1), fields));
            return true;
        }
        if (focus < 0) {
            return false;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            setFocus(-1);
            return true;
        }
        if (focus == 0) {
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                setFocus(1);
            } else {
                title.keyPressed(key, scanCode, modifiers);
            }
        } else {
            areas.get(focus - 1).keyPressed(key);
        }
        // Everything else is typing, not the Data Pad's shortcuts.
        return true;
    }

    public boolean charTyped(char character, int modifiers) {
        if (focus == 0) {
            return title.charTyped(character, modifiers);
        } else if (focus > 0) {
            return areas.get(focus - 1).charTyped(character);
        }
        return false;
    }
}
