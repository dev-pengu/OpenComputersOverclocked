package io.pengudev.opencomputers.client.datapad;

import io.pengudev.opencomputers.api.manual.ManualLocation;
import io.pengudev.opencomputers.common.manual.ManualAPIImpl;
import io.pengudev.opencomputers.common.manual.ManualBook;
import io.pengudev.opencomputers.common.manual.ManualCategory;
import io.pengudev.opencomputers.common.manual.ManualEntry;
import io.pengudev.opencomputers.common.registry.OCManuals;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

/**
 * The Data Pad: a handheld device showing the manual as a guide. A sidebar lists categories, a category's entries,
 * or search results; the entry shows as one scrolling page. Links, items and history (back, forward) lead around.
 * Where it was left is kept until the game closes.
 */
public final class DataPadScreen extends Screen implements GuideContext {

    private static final int MAX_WIDTH = 600;
    private static final int MAX_HEIGHT = 360;
    private static final int BEZEL = 8;
    private static final int TOP_BAR = 16;
    private static final int ROW = 18;
    private static final int SCROLL_STEP = 20;
    private static final int CLEAR_WIDTH = 13;

    private record Place(@Nullable String entry, double scroll) {}

    private static Place current = new Place(null, 0);
    private static final Deque<Place> BACK = new ArrayDeque<>();
    private static final Deque<Place> FORWARD = new ArrayDeque<>();
    private static @Nullable String sidebarCategory;
    private static String query = "";
    private static double scroll;
    private static int pendingPage = -1;

    private final @Nullable Screen previous;

    // Layout.
    private int screenX, screenY, screenWidth, screenHeight;
    private int sideX, sideWidth, listTop, bodyTop, bodyBottom;
    private int contentX, contentWidth;

    private @Nullable EditBox search;
    private @Nullable GuidePage page;
    private final List<Row> rows = new ArrayList<>();
    private double sideScroll;
    private boolean draggingContent, draggingSide;

    private ItemStack tooltipStack = ItemStack.EMPTY;
    private @Nullable List<Component> tooltipLines;

    private DataPadScreen(@Nullable Screen previous) {
        super(DataPadText.TITLE.text());
        this.previous = previous;
    }

    public static void open(@Nullable ManualLocation location) {
        Minecraft minecraft = Minecraft.getInstance();
        Screen previous = minecraft.screen instanceof DataPadScreen pad ? pad.previous : minecraft.screen;
        if (location != null) {
            navigate(location.entry(), location.page());
        }
        minecraft.setScreen(new DataPadScreen(previous));
    }

    static ManualBook manual() {
        return OCManuals.MANUAL.get();
    }

    private static void navigate(String entryId, int page) {
        Optional<ManualEntry> entry = manual().entry(entryId);
        if (entry.isEmpty()) {
            return;
        }
        if (!entryId.equals(current.entry())) {
            BACK.push(new Place(current.entry(), scroll));
            FORWARD.clear();
            current = new Place(entryId, 0);
        }
        pendingPage = page;
        if (query.isBlank()) {
            sidebarCategory = entry.get().category();
        }
    }

    // ----------------------------------------------------------------------- //

    @Override
    protected void init() {
        int deviceWidth = Math.min(width - 16, MAX_WIDTH);
        int deviceHeight = Math.min(height - 16, MAX_HEIGHT);
        int deviceX = (width - deviceWidth) / 2;
        int deviceY = (height - deviceHeight) / 2;
        screenX = deviceX + BEZEL;
        screenY = deviceY + BEZEL;
        screenWidth = deviceWidth - 2 * BEZEL;
        screenHeight = deviceHeight - 2 * BEZEL;

        bodyTop = screenY + TOP_BAR + 5;
        bodyBottom = screenY + screenHeight - 5;
        sideX = screenX + 5;
        sideWidth = Mth.clamp(screenWidth * 3 / 10, 96, 150);
        listTop = bodyTop + 19;
        contentX = sideX + sideWidth + 12;
        contentWidth = screenX + screenWidth - 10 - contentX;

        search = new EditBox(font, sideX + 14, bodyTop + 3, sideWidth - 14 - CLEAR_WIDTH, 10,
                DataPadText.SEARCH.text());
        search.setBordered(false);
        search.setMaxLength(64);
        search.setTextColor(DataPadTheme.BRIGHT);
        search.setHint(DataPadText.SEARCH.text().withStyle(Style.EMPTY.withColor(
                TextColor.fromRgb(DataPadTheme.DIM & 0xFFFFFF))));
        search.setValue(query);
        search.setResponder(this::onSearch);
        addRenderableWidget(search);

        layOut();
        updateRows(true);
    }

    private void layOut() {
        Optional<ManualEntry> entry = current.entry() == null ? Optional.empty() : book().entry(current.entry());
        page = entry.map(found -> GuidePage.entry(this, found, contentWidth))
                .orElseGet(() -> GuidePage.landing(this, contentWidth));
        if (pendingPage >= 0) {
            scroll = pendingPage == 0 ? 0 : page.pageStart(pendingPage);
            pendingPage = -1;
        }
        scroll = clampScroll(scroll);
    }

    private int viewHeight() {
        return bodyBottom - bodyTop;
    }

    private double clampScroll(double value) {
        return page == null ? 0 : Mth.clamp(value, 0, Math.max(0, page.height() - viewHeight()));
    }

    private double clampSideScroll(double value) {
        return Mth.clamp(value, 0, Math.max(0, rows.size() * ROW - (bodyBottom - listTop)));
    }

    // ----------------------------------------------------------------------- //

    private record Row(ItemStack icon, String label, @Nullable String count, boolean header, boolean selected,
                       @Nullable Runnable action) {}

    private void onSearch(String value) {
        query = value;
        sideScroll = 0;
        updateRows(false);
    }

    private void updateRows(boolean revealSelected) {
        rows.clear();
        ManualBook book = book();
        if (!query.isBlank()) {
            List<ManualEntry> results = GuideIndex.search(book, query);
            rows.add(new Row(ItemStack.EMPTY, (results.isEmpty() ? DataPadText.NO_RESULTS.text() :
                    DataPadText.RESULTS.text(results.size())).getString(), null, true, false, null));
            for (ManualEntry entry : results) {
                rows.add(entryRow(book, entry));
            }
        } else {
            Optional<ManualCategory> category = sidebarCategory == null ? Optional.empty() :
                    book.category(sidebarCategory);
            if (category.isEmpty()) {
                for (ManualCategory child : book.children(null)) {
                    categoryRow(book, child);
                }
            } else {
                ManualCategory shown = category.get();
                rows.add(new Row(ItemStack.EMPTY, "< " + book.name(shown), null, true, false,
                        () -> showCategory(shown.parent())));
                for (ManualCategory child : book.children(shown.id())) {
                    categoryRow(book, child);
                }
                for (ManualEntry entry : GuideIndex.entries(shown)) {
                    rows.add(entryRow(book, entry));
                }
            }
        }
        sideScroll = clampSideScroll(sideScroll);
        if (revealSelected) {
            for (int i = 0; i < rows.size(); i++) {
                if (rows.get(i).selected()) {
                    int listHeight = bodyBottom - listTop;
                    if (i * ROW < sideScroll || (i + 1) * ROW > sideScroll + listHeight) {
                        sideScroll = clampSideScroll(i * ROW - listHeight / 2.0);
                    }
                }
            }
        }
    }

    private void categoryRow(ManualBook book, ManualCategory category) {
        if (GuideIndex.visible(category)) {
            rows.add(new Row(new ItemStack(category.icon()), book.name(category),
                    String.valueOf(GuideIndex.count(book, category)), false, false,
                    () -> showCategory(category.id())));
        }
    }

    private Row entryRow(ManualBook book, ManualEntry entry) {
        return new Row(new ItemStack(entry.icon()), book.name(entry), null, false,
                entry.id().equals(current.entry()), () -> openEntry(entry.id()));
    }

    private void showCategory(@Nullable String category) {
        sidebarCategory = category;
        sideScroll = 0;
        updateRows(false);
    }

    // ----------------------------------------------------------------------- //

    @Override
    public Font font() {
        return font;
    }

    @Override
    public ManualBook book() {
        return manual();
    }

    @Override
    public void openEntry(String target) {
        int hash = target.indexOf('#');
        String entryId = hash < 0 ? target : target.substring(0, hash);
        int pageIndex = hash < 0 ? 0 :
                book().entry(entryId).map(entry -> Math.max(0, entry.anchorPage(target.substring(hash + 1))))
                        .orElse(0);
        go(entryId, pageIndex);
    }

    @Override
    public boolean openItem(ItemStack stack) {
        Optional<ManualLocation> location = ManualAPIImpl.INSTANCE.locate(stack);
        location.ifPresent(found -> go(found.entry(), found.page()));
        return location.isPresent();
    }

    @Override
    public void openCategory(String category) {
        if (search != null) {
            search.setValue("");
        }
        showCategory(category);
    }

    @Override
    public void openUrl(String url) {
        click();
        minecraft.setScreen(new ConfirmLinkScreen(open -> {
            if (open) {
                Util.getPlatform().openUri(url);
            }
            minecraft.setScreen(this);
        }, url, true));
    }

    @Override
    public void tooltip(ItemStack stack) {
        tooltipStack = stack;
    }

    @Override
    public void tooltip(List<Component> lines) {
        tooltipLines = lines;
    }

    private void go(String entryId, int pageIndex) {
        click();
        navigate(entryId, pageIndex);
        layOut();
        updateRows(true);
    }

    private void back() {
        if (!BACK.isEmpty()) {
            click();
            FORWARD.push(new Place(current.entry(), scroll));
            restore(BACK.pop());
        }
    }

    private void forward() {
        if (!FORWARD.isEmpty()) {
            click();
            BACK.push(new Place(current.entry(), scroll));
            restore(FORWARD.pop());
        }
    }

    private void restore(Place place) {
        current = new Place(place.entry(), 0);
        scroll = place.scroll();
        if (query.isBlank() && place.entry() != null) {
            book().entry(place.entry()).ifPresent(entry -> sidebarCategory = entry.category());
        }
        layOut();
        updateRows(true);
    }

    private void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.8f, 0.25f));
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        tooltipStack = ItemStack.EMPTY;
        tooltipLines = null;
        renderBackground(graphics);
        DataPadTheme.drawDevice(graphics, screenX - BEZEL, screenY - BEZEL, screenWidth + 2 * BEZEL,
                screenHeight + 2 * BEZEL, BEZEL);
        DataPadTheme.drawPattern(graphics, screenX, screenY, screenWidth, screenHeight);
        renderTopBar(graphics, mouseX, mouseY);
        renderSidebar(graphics, mouseX, mouseY);
        renderContent(graphics, mouseX, mouseY);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (!tooltipStack.isEmpty()) {
            graphics.renderTooltip(font, tooltipStack, mouseX, mouseY);
        } else if (tooltipLines != null) {
            graphics.renderComponentTooltip(font, tooltipLines, mouseX, mouseY);
        }
    }

    private void renderTopBar(GuiGraphics graphics, int mouseX, int mouseY) {
        int y = screenY + 4;
        int x = screenX + 5;
        arrowButton(graphics, x, y, "<", !BACK.isEmpty(), mouseX, mouseY, DataPadText.BACK);
        arrowButton(graphics, x + 11, y, ">", !FORWARD.isEmpty(), mouseX, mouseY, DataPadText.FORWARD);
        x += 26;

        String app = DataPadText.GUIDE.text().getString().toUpperCase(java.util.Locale.ROOT);
        int appWidth = font.width(app) + 8;
        graphics.fill(x, y - 2, x + appWidth, y + 10, DataPadTheme.SELECTED);
        graphics.drawString(font, app, x + 4, y, DataPadTheme.ACCENT, false);
        x += appWidth + 6;

        String clock = clock();
        int clockX = screenX + screenWidth - 6 - font.width(clock);
        graphics.drawString(font, clock, clockX, y, DataPadTheme.TEXT, false);

        ManualBook book = book();
        Optional<ManualEntry> entry = current.entry() == null ? Optional.empty() : book.entry(current.entry());
        String crumbs = entry.map(found -> book.category(found.category()).map(book::name).orElse("") + "  >  " +
                book.name(found)).orElse(book.bookName());
        graphics.drawString(font, font.plainSubstrByWidth(crumbs, clockX - 8 - x), x, y, DataPadTheme.DIM, false);

        graphics.fill(screenX + 4, screenY + TOP_BAR, screenX + screenWidth - 4, screenY + TOP_BAR + 1,
                DataPadTheme.RULE);
    }

    private void arrowButton(GuiGraphics graphics, int x, int y, String arrow, boolean enabled, int mouseX,
                             int mouseY, DataPadText tooltip) {
        boolean hovered = enabled && GuideBlocks.inside(mouseX, mouseY, x - 2, y - 2, 10, 12);
        if (hovered) {
            graphics.fill(x - 2, y - 2, x + 8, y + 10, DataPadTheme.SELECTED);
            tooltip(List.of(tooltip.text()));
        }
        graphics.drawString(font, arrow, x + 1, y, enabled ? hovered ? DataPadTheme.BRIGHT : DataPadTheme.ACCENT :
                DataPadTheme.FAINT, false);
    }

    private String clock() {
        if (minecraft == null || minecraft.level == null) {
            return "--:--";
        }
        long time = minecraft.level.getDayTime() % 24000;
        int hours = (int) (time / 1000 + 6) % 24;
        int minutes = (int) (time % 1000 * 60 / 1000);
        return String.format(java.util.Locale.ROOT, "%02d:%02d", hours, minutes);
    }

    private void renderSidebar(GuiGraphics graphics, int mouseX, int mouseY) {
        // Search box.
        graphics.fill(sideX, bodyTop, sideX + sideWidth, bodyTop + 14, DataPadTheme.HOVER);
        DataPadTheme.frame(graphics, sideX, bodyTop, sideWidth, 14, search != null && search.isFocused() ?
                DataPadTheme.ACCENT : DataPadTheme.FAINT);
        magnifier(graphics, sideX + 4, bodyTop + 4);
        if (!query.isEmpty()) {
            int clearX = sideX + sideWidth - CLEAR_WIDTH;
            boolean hovered = overClear(mouseX, mouseY);
            if (hovered) {
                graphics.fill(clearX, bodyTop + 1, sideX + sideWidth - 1, bodyTop + 13, DataPadTheme.SELECTED);
                tooltip(List.of(DataPadText.CLEAR_SEARCH.text()));
            }
            cross(graphics, clearX + 4, bodyTop + 4, hovered ? DataPadTheme.BRIGHT : DataPadTheme.DIM);
        }

        int listHeight = bodyBottom - listTop;
        graphics.enableScissor(sideX, listTop, sideX + sideWidth, bodyBottom);
        boolean mouseInList = GuideBlocks.inside(mouseX, mouseY, sideX, listTop, sideWidth, listHeight);
        for (int i = 0; i < rows.size(); i++) {
            int y = listTop + i * ROW - (int) sideScroll;
            if (y + ROW < listTop || y > bodyBottom) {
                continue;
            }
            Row row = rows.get(i);
            boolean hovered = mouseInList && row.action() != null &&
                    GuideBlocks.inside(mouseX, mouseY, sideX, y, sideWidth - 4, ROW);
            if (row.selected()) {
                graphics.fill(sideX, y, sideX + sideWidth - 4, y + ROW - 1, DataPadTheme.SELECTED);
                graphics.fill(sideX, y, sideX + 1, y + ROW - 1, DataPadTheme.ACCENT);
            } else if (hovered) {
                graphics.fill(sideX, y, sideX + sideWidth - 4, y + ROW - 1, DataPadTheme.HOVER);
            }
            int textX = sideX + 4;
            if (!row.icon().isEmpty()) {
                graphics.renderItem(row.icon(), sideX + 2, y + 1);
                textX = sideX + 22;
            }
            int countWidth = row.count() == null ? 0 : font.width(row.count()) + 4;
            String label = font.plainSubstrByWidth(row.label(), sideX + sideWidth - 6 - countWidth - textX);
            int color = row.header() ? DataPadTheme.ACCENT : row.selected() || hovered ? DataPadTheme.BRIGHT :
                    DataPadTheme.TEXT;
            graphics.drawString(font, label, textX, y + 5, color, false);
            if (row.count() != null) {
                graphics.drawString(font, row.count(), sideX + sideWidth - 6 - font.width(row.count()), y + 5,
                        DataPadTheme.DIM, false);
            }
            if (row.header()) {
                graphics.fill(sideX, y + ROW - 2, sideX + sideWidth - 4, y + ROW - 1, DataPadTheme.FAINT);
            }
            if (!label.equals(row.label()) && hovered) {
                tooltip(List.of(Component.literal(row.label())));
            }
        }
        graphics.disableScissor();
        DataPadTheme.scrollbar(graphics, sideX + sideWidth - 2, listTop, listHeight, sideScroll, rows.size() * ROW);
        graphics.fill(sideX + sideWidth + 5, bodyTop, sideX + sideWidth + 6, bodyBottom, DataPadTheme.FAINT);
    }

    /** A 5x5 "x". */
    private static void cross(GuiGraphics graphics, int x, int y, int color) {
        for (int i = 0; i < 5; i++) {
            graphics.fill(x + i, y + i, x + i + 1, y + i + 1, color);
            graphics.fill(x + 4 - i, y + i, x + 5 - i, y + i + 1, color);
        }
    }

    private boolean overClear(double mouseX, double mouseY) {
        return !query.isEmpty() &&
                GuideBlocks.inside(mouseX, mouseY, sideX + sideWidth - CLEAR_WIDTH, bodyTop, CLEAR_WIDTH, 14);
    }

    private static void magnifier(GuiGraphics graphics, int x, int y) {
        DataPadTheme.frame(graphics, x, y, 5, 5, DataPadTheme.DIM);
        graphics.fill(x + 5, y + 5, x + 6, y + 6, DataPadTheme.DIM);
        graphics.fill(x + 6, y + 6, x + 7, y + 7, DataPadTheme.DIM);
    }

    private void renderContent(GuiGraphics graphics, int mouseX, int mouseY) {
        if (page == null) {
            return;
        }
        graphics.enableScissor(contentX - 2, bodyTop, contentX + contentWidth + 2, bodyBottom);
        page.render(graphics, contentX, bodyTop - (int) scroll, bodyTop, bodyBottom, mouseX, mouseY);
        graphics.disableScissor();
        DataPadTheme.scrollbar(graphics, contentX + contentWidth + 5, bodyTop, viewHeight(), scroll, page.height());
    }

    // ----------------------------------------------------------------------- //

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_4) {
            back();
            return true;
        } else if (button == GLFW.GLFW_MOUSE_BUTTON_5) {
            forward();
            return true;
        }
        if (search != null && button == GLFW.GLFW_MOUSE_BUTTON_LEFT && overClear(mouseX, mouseY)) {
            click();
            search.setValue("");
            focusSearch();
            return true;
        }
        if (search != null) {
            if (GuideBlocks.inside(mouseX, mouseY, sideX, bodyTop, sideWidth, 14)) {
                focusSearch();
                if (GuideBlocks.inside(mouseX, mouseY, search.getX(), search.getY(), search.getWidth(),
                        search.getHeight())) {
                    search.mouseClicked(mouseX, mouseY, button);
                }
                return true;
            }
            unfocusSearch();
        }
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return false;
        }
        int y = screenY + 4;
        if (GuideBlocks.inside(mouseX, mouseY, screenX + 3, y - 2, 10, 12)) {
            back();
            return true;
        } else if (GuideBlocks.inside(mouseX, mouseY, screenX + 14, y - 2, 10, 12)) {
            forward();
            return true;
        }
        int listHeight = bodyBottom - listTop;
        if (GuideBlocks.inside(mouseX, mouseY, sideX + sideWidth - 4, listTop, 6, listHeight) &&
                rows.size() * ROW > listHeight) {
            draggingSide = true;
            dragSide(mouseY);
            return true;
        }
        if (GuideBlocks.inside(mouseX, mouseY, sideX, listTop, sideWidth - 4, listHeight)) {
            int index = (int) ((mouseY - listTop + sideScroll) / ROW);
            if (index >= 0 && index < rows.size() && rows.get(index).action() != null) {
                rows.get(index).action().run();
                return true;
            }
            return false;
        }
        if (page != null && GuideBlocks.inside(mouseX, mouseY, contentX + contentWidth + 3, bodyTop, 6,
                viewHeight()) && page.height() > viewHeight()) {
            draggingContent = true;
            dragContent(mouseY);
            return true;
        }
        if (page != null && GuideBlocks.inside(mouseX, mouseY, contentX - 2, bodyTop, contentWidth + 4,
                viewHeight())) {
            return page.click(contentX, bodyTop - (int) scroll, mouseX, mouseY);
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingContent) {
            dragContent(mouseY);
            return true;
        } else if (draggingSide) {
            dragSide(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingContent = draggingSide = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private void dragContent(double mouseY) {
        if (page != null) {
            double fraction = (mouseY - bodyTop) / viewHeight();
            scroll = clampScroll(fraction * page.height() - viewHeight() / 2.0);
        }
    }

    private void dragSide(double mouseY) {
        int listHeight = bodyBottom - listTop;
        double fraction = (mouseY - listTop) / listHeight;
        sideScroll = clampSideScroll(fraction * rows.size() * ROW - listHeight / 2.0);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (mouseX < sideX + sideWidth + 4) {
            sideScroll = clampSideScroll(sideScroll - delta * ROW);
        } else {
            scroll = clampScroll(scroll - delta * SCROLL_STEP);
        }
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        boolean searching = search != null && search.isFocused();
        if (searching) {
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                rows.stream().filter(row -> !row.header() && row.action() != null).findFirst()
                        .ifPresent(row -> row.action().run());
                unfocusSearch();
                return true;
            }
            if (key == GLFW.GLFW_KEY_ESCAPE) {
                unfocusSearch();
                return true;
            }
            return search.keyPressed(key, scanCode, modifiers) || super.keyPressed(key, scanCode, modifiers);
        }
        boolean alt = (modifiers & GLFW.GLFW_MOD_ALT) != 0;
        boolean control = Screen.hasControlDown();
        switch (key) {
            case GLFW.GLFW_KEY_BACKSPACE -> back();
            case GLFW.GLFW_KEY_LEFT -> {
                if (alt) {
                    back();
                }
            }
            case GLFW.GLFW_KEY_RIGHT -> {
                if (alt) {
                    forward();
                }
            }
            case GLFW.GLFW_KEY_UP -> scroll = clampScroll(scroll - SCROLL_STEP);
            case GLFW.GLFW_KEY_DOWN -> scroll = clampScroll(scroll + SCROLL_STEP);
            case GLFW.GLFW_KEY_PAGE_UP -> scroll = clampScroll(scroll - viewHeight() + SCROLL_STEP);
            case GLFW.GLFW_KEY_PAGE_DOWN -> scroll = clampScroll(scroll + viewHeight() - SCROLL_STEP);
            case GLFW.GLFW_KEY_HOME -> scroll = 0;
            case GLFW.GLFW_KEY_END -> scroll = clampScroll(Double.MAX_VALUE);
            case GLFW.GLFW_KEY_F -> {
                if (!control) {
                    return super.keyPressed(key, scanCode, modifiers);
                }
                focusSearch();
            }
            default -> {
                return super.keyPressed(key, scanCode, modifiers);
            }
        }
        return true;
    }

    @Override
    public boolean charTyped(char character, int modifiers) {
        if (search == null) {
            return super.charTyped(character, modifiers);
        }
        if (!search.isFocused()) {
            if (!Character.isLetterOrDigit(character)) {
                return super.charTyped(character, modifiers);
            }
            focusSearch();
            search.setValue("");
        }
        return search.charTyped(character, modifiers);
    }

    private void focusSearch() {
        if (search != null) {
            setFocused(search);
            search.setFocused(true);
        }
    }

    private void unfocusSearch() {
        if (search != null && search.isFocused()) {
            search.setFocused(false);
            setFocused(null);
        }
    }

    @Override
    public void onClose() {
        minecraft.setScreen(previous);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
