package io.pengudev.opencomputers.client.datapad;

import io.pengudev.opencomputers.api.manual.ManualLocation;
import io.pengudev.opencomputers.api.manual.ManualPage;
import io.pengudev.opencomputers.client.datapad.report.BugReportApp;
import io.pengudev.opencomputers.common.apidoc.ComponentDoc;
import io.pengudev.opencomputers.common.apidoc.ComponentDocs;
import io.pengudev.opencomputers.common.manual.ManualAPIImpl;
import io.pengudev.opencomputers.common.manual.ManualBook;
import io.pengudev.opencomputers.common.manual.ManualCategory;
import io.pengudev.opencomputers.common.manual.ManualEntry;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.common.registry.OCManuals;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewers;

import net.minecraft.ChatFormatting;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.DoubleConsumer;

/**
 * The Data Pad: a handheld device with three apps, the guide (the manual), the component API reference and bug
 * reports ({@link BugReportApp}). In the first two, a sidebar
 * lists categories or groups, their entries or components, or search results; the page shows as one scrolling page.
 * Links, items and history (back, forward, across both apps) lead around; pages can be bookmarked. Where it was
 * left is kept until the game closes, bookmarks for good. Items can be looked up in the recipe viewer, if any.
 */
public final class DataPadScreen extends Screen implements GuideContext, BugReportApp.Host {

    private static final int MAX_WIDTH = 600;
    private static final int MAX_HEIGHT = 360;
    private static final int BEZEL = 8;
    private static final int TOP_BAR = 16;
    private static final int ROW = 18;
    private static final int SCROLL_STEP = 20;
    private static final int CLEAR_WIDTH = 13;

    /** Targets in the API reference: this, then a component's id; alone, the reference's landing page. */
    static final String API = "api:";
    /** The target of the bug report app. */
    static final String REPORT = "report:";

    /**
     * A place in the Data Pad scrolled to a position: a guide entry ({@code "<category>/<entry>"}), the guide's
     * landing page for null, or a page of the API reference ({@link #API}).
     */
    private record Place(@Nullable String target, double scroll) {}

    // Kept between openings.
    private static Place current = new Place(null, 0);
    private static final Deque<Place> BACK = new ArrayDeque<>();
    private static final Deque<Place> FORWARD = new ArrayDeque<>();
    private static @Nullable String lastGuide;
    private static String lastApi = API;
    private static @Nullable String sidebarCategory;
    private static @Nullable String sidebarGroup;
    private static String guideQuery = "";
    private static String apiQuery = "";
    private static double scroll;
    /** The page of the entry to scroll to once it's laid out, or -1. */
    private static int pendingPage = -1;
    /** The anchor to scroll to once the page is laid out, e.g. a method's name, or null. */
    private static @Nullable String pendingAnchor;
    /** The tabs chosen in tiers pages, by {@code "<entry>#<page>"}. */
    private static final Map<String, Integer> TIERS = new HashMap<>();
    /** Whether the sidebar lists the bookmarks. */
    private static boolean sidebarBookmarks;

    private final @Nullable Screen previous;

    // Layout.
    private int screenX, screenY, screenWidth, screenHeight;
    private int sideX, sideWidth, listTop, bodyTop, bodyBottom;
    private int contentX, contentWidth;
    private int guideTabX, apiTabX, reportTabX, tabsEnd;

    private @Nullable EditBox search;
    private @Nullable GuidePage page;
    private @Nullable BugReportApp report;
    private final List<Row> rows = new ArrayList<>();
    private double sideScroll;
    private boolean draggingContent, draggingSide;

    private ItemStack tooltipStack = ItemStack.EMPTY;
    private @Nullable List<Component> tooltipLines;
    /** The item under the mouse when last drawn, for the recipe viewer's keys. */
    private ItemStack hoveredStack = ItemStack.EMPTY;
    /** The item the recipe viewer had nothing for, and when, to say so in its tooltip for a while. */
    private ItemStack viewerFailedStack = ItemStack.EMPTY;
    private long viewerFailedAt;
    private @Nullable DoubleConsumer dragHandler;
    private @Nullable Runnable dragRelease;

    private DataPadScreen(@Nullable Screen previous) {
        super(DataPadText.TITLE.text());
        this.previous = previous;
    }

    /** Opens the page documenting the item, with the item's tab chosen if it's on a tiers page. */
    public static void openFor(ItemStack stack) {
        ManualAPIImpl.INSTANCE.locate(stack).ifPresent(location -> open(location, stack));
    }

    /** Opens the location, with the item's tab chosen if it's a tiers page with the item. */
    public static void open(ManualLocation location, ItemStack stack) {
        chooseTierFor(location, stack);
        open(location);
    }

    /** Chooses the item's tab, if the location is a tiers page with it. */
    private static void chooseTierFor(ManualLocation location, ItemStack stack) {
        manual().entry(location.entry()).ifPresent(entry -> {
            if (location.page() >= 0 && location.page() < entry.pages().size() &&
                    entry.pages().get(location.page()) instanceof ManualPage.Tiers tiers) {
                for (int i = 0; i < tiers.tiers().size(); i++) {
                    if (stack.is(tiers.tiers().get(i).item().asItem())) {
                        TIERS.put(entry.id() + "#" + location.page(), i);
                    }
                }
            }
        });
    }

    public static void open(@Nullable ManualLocation location) {
        Minecraft minecraft = Minecraft.getInstance();
        Screen previous = minecraft.screen instanceof DataPadScreen pad ? pad.previous : minecraft.screen;
        if (location != null) {
            navigate(location.entry(), location.page(), null);
        }
        minecraft.setScreen(new DataPadScreen(previous));
    }

    static ManualBook manual() {
        return OCManuals.MANUAL.get();
    }

    static boolean isApi(@Nullable String target) {
        return target != null && target.startsWith(API);
    }

    private static boolean isApi() {
        return isApi(current.target());
    }

    static boolean isReport(@Nullable String target) {
        return REPORT.equals(target);
    }

    private static boolean isReport() {
        return isReport(current.target());
    }

    private static String query() {
        return isApi() ? apiQuery : guideQuery;
    }

    /** Goes to a target, scrolled to a page of the entry or to an anchor; does nothing for unknown targets. */
    private static void navigate(@Nullable String target, int page, @Nullable String anchor) {
        if (isApi(target)) {
            String id = target.substring(API.length());
            if (!id.isEmpty() && ComponentDocs.byId(id).isEmpty()) {
                return;
            }
        } else if (target != null && !isReport(target) && manual().entry(target).isEmpty()) {
            return;
        }
        if (!java.util.Objects.equals(target, current.target())) {
            BACK.push(new Place(current.target(), scroll));
            FORWARD.clear();
            current = new Place(target, 0);
        }
        pendingPage = page;
        pendingAnchor = anchor;
        arrived(target);
    }

    /** Remembers where each app was left, and has the sidebar show where the target is. */
    private static void arrived(@Nullable String target) {
        if (isReport(target)) {
            return;
        }
        if (isApi(target)) {
            lastApi = target;
            String id = target.substring(API.length());
            if (apiQuery.isBlank() && !id.isEmpty()) {
                ComponentDocs.byId(id).ifPresent(doc -> sidebarGroup = doc.group());
            }
        } else {
            lastGuide = target;
            if (guideQuery.isBlank() && target != null) {
                manual().entry(target).ifPresent(entry -> sidebarCategory = entry.category());
            }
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
        search.setValue(query());
        search.setResponder(this::onSearch);
        addRenderableWidget(search);

        guideTabX = screenX + 31;
        apiTabX = guideTabX + tabWidth(DataPadText.GUIDE) + 2;
        reportTabX = apiTabX + tabWidth(DataPadText.API) + 2;
        tabsEnd = reportTabX + tabWidth(DataPadText.REPORT);

        report = new BugReportApp(this, sideX, bodyTop, screenX + screenWidth - 5 - sideX, bodyBottom - bodyTop);

        layOut();
        updateRows(true);
    }

    private void layOut() {
        String target = current.target();
        if (search != null) {
            search.visible = !isReport(target);
        }
        if (isReport(target)) {
            page = null;
            pendingAnchor = null;
            pendingPage = -1;
            scroll = 0;
            return;
        }
        if (isApi(target)) {
            String id = target.substring(API.length());
            page = ComponentDocs.byId(id).map(doc -> ApiPages.component(this, doc, contentWidth))
                    .orElseGet(() -> ApiPages.landing(this, contentWidth));
        } else {
            Optional<ManualEntry> entry = target == null ? Optional.empty() : book().entry(target);
            page = entry.map(found -> GuidePage.entry(this, found, contentWidth))
                    .orElseGet(() -> GuidePage.landing(this, contentWidth));
        }
        if (pendingAnchor != null) {
            scroll = page.anchorStart(pendingAnchor);
        } else if (pendingPage >= 0) {
            scroll = pendingPage == 0 ? 0 : page.pageStart(pendingPage);
        }
        pendingAnchor = null;
        pendingPage = -1;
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
        if (isApi()) {
            apiQuery = value;
        } else {
            guideQuery = value;
        }
        sideScroll = 0;
        updateRows(false);
    }

    private void updateRows(boolean revealSelected) {
        rows.clear();
        if (isReport()) {
            sideScroll = 0;
            return;
        }
        if (isApi()) {
            apiRows();
        } else {
            guideRows();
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

    private void apiRows() {
        if (apiQuery.isBlank() && bookmarkRows()) {
            return;
        }
        if (!apiQuery.isBlank()) {
            List<ComponentDoc> results = ApiIndex.search(apiQuery);
            rows.add(resultsRow(results.size()));
            results.forEach(doc -> rows.add(componentRow(doc)));
            return;
        }
        Optional<ComponentDocs.Group> group = sidebarGroup == null ? Optional.empty() :
                ComponentDocs.group(sidebarGroup);
        if (group.isEmpty()) {
            bookmarksRow();
            for (ComponentDocs.Group shown : ComponentDocs.groups()) {
                int count = ComponentDocs.in(shown.id()).size();
                if (count > 0) {
                    rows.add(new Row(new ItemStack(shown.icon()), shown.name(), String.valueOf(count), false, false,
                            () -> showGroup(shown.id())));
                }
            }
        } else {
            rows.add(new Row(ItemStack.EMPTY, "< " + group.get().name(), null, true, false, () -> showGroup(null)));
            ComponentDocs.in(group.get().id()).forEach(doc -> rows.add(componentRow(doc)));
        }
    }

    private Row componentRow(ComponentDoc doc) {
        String target = API + ComponentDocs.id(doc);
        return new Row(ApiIndex.icon(doc), doc.name(), null, false, target.equals(current.target()),
                () -> openEntry(target));
    }

    private Row resultsRow(int count) {
        return new Row(ItemStack.EMPTY, (count == 0 ? DataPadText.NO_RESULTS.text() :
                DataPadText.RESULTS.text(count)).getString(), null, true, false, null);
    }

    /** The row leading to the bookmarks, at the top of either app's list, when there are any. */
    private void bookmarksRow() {
        long count = DataPadBookmarks.all().stream().filter(DataPadScreen::exists).count();
        if (count > 0) {
            rows.add(new Row(new ItemStack(OCItems.DATA_PAD.get()), DataPadText.BOOKMARKS.text().getString(),
                    String.valueOf(count), false, false, () -> showBookmarks(true)));
        }
    }

    /** Lists the bookmarks, of both apps, if the sidebar shows them; returns whether it does. */
    private boolean bookmarkRows() {
        if (!sidebarBookmarks) {
            return false;
        }
        rows.add(new Row(ItemStack.EMPTY, "< " + DataPadText.BOOKMARKS.text().getString(), null, true, false,
                () -> showBookmarks(false)));
        for (String target : DataPadBookmarks.all()) {
            if (exists(target)) {
                rows.add(new Row(icon(target), name(target), null, false, target.equals(current.target()),
                        () -> openEntry(target)));
            }
        }
        return true;
    }

    private void showBookmarks(boolean shown) {
        sidebarBookmarks = shown;
        sideScroll = 0;
        updateRows(false);
    }

    /** Whether the target is a guide entry or component page there is, e.g. still, for a bookmark. */
    static boolean exists(String target) {
        return isApi(target) ? ComponentDocs.byId(target.substring(API.length())).isPresent() :
                manual().entry(target).isPresent();
    }

    /** A guide entry's or component page's name. */
    static String name(String target) {
        if (isApi(target)) {
            return ComponentDocs.byId(target.substring(API.length())).map(ComponentDoc::name).orElse(target);
        }
        return manual().entry(target).map(entry -> manual().name(entry)).orElse(target);
    }

    /** A guide entry's or component page's icon. */
    static ItemStack icon(String target) {
        if (isApi(target)) {
            return ComponentDocs.byId(target.substring(API.length())).map(ApiIndex::icon).orElse(ItemStack.EMPTY);
        }
        return manual().entry(target).map(entry -> new ItemStack(entry.icon())).orElse(ItemStack.EMPTY);
    }

    /** The page shown, if it can be bookmarked: a guide entry or a component's page, not a landing page. */
    private static @Nullable String bookmarkable() {
        String target = current.target();
        return target == null || target.equals(API) || isReport(target) ? null : target;
    }

    private void toggleBookmark() {
        String target = bookmarkable();
        if (target != null) {
            click();
            DataPadBookmarks.toggle(target);
            updateRows(false);
        }
    }

    private void showGroup(@Nullable String group) {
        sidebarBookmarks = false;
        sidebarGroup = group;
        sideScroll = 0;
        updateRows(false);
    }

    private void guideRows() {
        ManualBook book = book();
        if (guideQuery.isBlank() && bookmarkRows()) {
            return;
        }
        if (!guideQuery.isBlank()) {
            List<ManualEntry> results = GuideIndex.search(book, guideQuery);
            rows.add(resultsRow(results.size()));
            for (ManualEntry entry : results) {
                rows.add(entryRow(book, entry));
            }
        } else {
            Optional<ManualCategory> category = sidebarCategory == null ? Optional.empty() :
                    book.category(sidebarCategory);
            if (category.isEmpty()) {
                bookmarksRow();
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
                entry.id().equals(current.target()), () -> openEntry(entry.id()));
    }

    private void showCategory(@Nullable String category) {
        sidebarBookmarks = false;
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

    /** Opens a guide entry or API page, with {@code #<anchor>} scrolled to a page anchor or a method. */
    @Override
    public void openEntry(String target) {
        int hash = target.indexOf('#');
        String base = hash < 0 ? target : target.substring(0, hash);
        String anchor = hash < 0 ? null : target.substring(hash + 1);
        if (isApi(base)) {
            go(base, 0, anchor);
            return;
        }
        int pageIndex = anchor == null ? 0 :
                book().entry(base).map(entry -> Math.max(0, entry.anchorPage(anchor))).orElse(0);
        go(base, pageIndex, null);
    }

    @Override
    public boolean openItem(ItemStack stack) {
        Optional<ManualLocation> location = ManualAPIImpl.INSTANCE.locate(stack);
        location.ifPresent(found -> {
            chooseTierFor(found, stack);
            go(found.entry(), found.page(), null);
        });
        return location.isPresent();
    }

    /** Shows a guide category or an API group in the sidebar, whichever app is open. */
    @Override
    public void openCategory(String category) {
        if (search != null) {
            search.setValue("");
        }
        if (isApi()) {
            showGroup(category);
        } else {
            showCategory(category);
        }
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

    @Override
    public void drag(DoubleConsumer handler, Runnable release) {
        dragHandler = handler;
        dragRelease = release;
    }

    @Override
    public int tier(String entry, int page) {
        return TIERS.getOrDefault(entry + "#" + page, 0);
    }

    @Override
    public void chooseTier(String entry, int page, int tier) {
        click();
        TIERS.put(entry + "#" + page, tier);
        layOut();
    }

    private void go(@Nullable String target, int pageIndex, @Nullable String anchor) {
        click();
        boolean switching = isApi(target) != isApi();
        navigate(target, pageIndex, anchor);
        changed(switching);
    }

    /** Lays the page out again after moving, and the sidebar, with the app's search if the app changed. */
    private void changed(boolean switchedApp) {
        if (switchedApp && search != null) {
            search.setValue(query());
            sideScroll = 0;
        }
        layOut();
        updateRows(true);
    }

    /** Switches to the guide or the API reference, where it was left. */
    private void switchApp(boolean api) {
        if (api != isApi() || isReport()) {
            go(api ? lastApi : lastGuide, 0, null);
        }
    }

    private void openReport() {
        if (!isReport()) {
            go(REPORT, 0, null);
        }
    }

    private void back() {
        if (!BACK.isEmpty()) {
            click();
            FORWARD.push(new Place(current.target(), scroll));
            restore(BACK.pop());
        }
    }

    private void forward() {
        if (!FORWARD.isEmpty()) {
            click();
            BACK.push(new Place(current.target(), scroll));
            restore(FORWARD.pop());
        }
    }

    private void restore(Place place) {
        boolean switching = isApi(place.target()) != isApi();
        current = new Place(place.target(), 0);
        scroll = place.scroll();
        arrived(place.target());
        changed(switching);
    }

    @Override
    public void click() {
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
        if (isReport() && report != null) {
            report.render(graphics, mouseX, mouseY);
        } else {
            renderSidebar(graphics, mouseX, mouseY);
            renderContent(graphics, mouseX, mouseY);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
        hoveredStack = tooltipStack;
        if (!tooltipStack.isEmpty()) {
            List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(minecraft, tooltipStack));
            if (RecipeViewers.available()) {
                boolean failed = Util.getMillis() - viewerFailedAt < 3000 &&
                        ItemStack.isSameItemSameTags(viewerFailedStack, tooltipStack);
                lines.add(failed ? DataPadText.VIEWER_NOTHING.text().withStyle(ChatFormatting.RED) :
                        DataPadText.VIEWER_HINT.text().withStyle(ChatFormatting.DARK_GREEN));
            }
            graphics.renderTooltip(font, lines, tooltipStack.getTooltipImage(), mouseX, mouseY);
        } else if (tooltipLines != null) {
            graphics.renderComponentTooltip(font, tooltipLines, mouseX, mouseY);
        }
    }

    private void renderTopBar(GuiGraphics graphics, int mouseX, int mouseY) {
        int y = screenY + 4;
        int x = screenX + 5;
        arrowButton(graphics, x, y, "<", !BACK.isEmpty(), mouseX, mouseY, DataPadText.BACK);
        arrowButton(graphics, x + 11, y, ">", !FORWARD.isEmpty(), mouseX, mouseY, DataPadText.FORWARD);
        tab(graphics, guideTabX, y, DataPadText.GUIDE, !isApi(), mouseX, mouseY);
        tab(graphics, apiTabX, y, DataPadText.API, isApi(), mouseX, mouseY);
        tab(graphics, reportTabX, y, DataPadText.REPORT, isReport(), mouseX, mouseY);
        x = tabsEnd + 8;

        String clock = clock();
        int clockX = screenX + screenWidth - 6 - font.width(clock);
        graphics.drawString(font, clock, clockX, y, DataPadTheme.TEXT, false);
        if (bookmarkable() != null) {
            clockX = starX();
            boolean marked = DataPadBookmarks.has(bookmarkable());
            boolean hovered = overStar(mouseX, mouseY);
            if (hovered) {
                graphics.fill(clockX - 2, y - 2, clockX + 10, y + 10, DataPadTheme.SELECTED);
                tooltip(List.of((marked ? DataPadText.UNBOOKMARK : DataPadText.BOOKMARK).text()));
            }
            star(graphics, clockX + 1, y, marked, hovered ? DataPadTheme.BRIGHT : marked ? DataPadTheme.ACCENT :
                    DataPadTheme.DIM);
        }

        String crumbs = crumbs();
        graphics.drawString(font, font.plainSubstrByWidth(crumbs, clockX - 8 - x), x, y, DataPadTheme.DIM, false);

        graphics.fill(screenX + 4, screenY + TOP_BAR, screenX + screenWidth - 4, screenY + TOP_BAR + 1,
                DataPadTheme.RULE);
    }

    /** Where the Data Pad is, for the top bar: category or group, then the page. */
    private String crumbs() {
        String target = current.target();
        if (isReport(target)) {
            return DataPadText.REPORT_TITLE.text().getString();
        }
        if (isApi(target)) {
            return ComponentDocs.byId(target.substring(API.length())).map(doc -> ComponentDocs.group(doc.group())
                    .map(ComponentDocs.Group::name).orElse("") + "  >  " + doc.name())
                    .orElse(DataPadText.API_TITLE.text().getString());
        }
        ManualBook book = book();
        Optional<ManualEntry> entry = target == null ? Optional.empty() : book.entry(target);
        return entry.map(found -> book.category(found.category()).map(book::name).orElse("") + "  >  " +
                book.name(found)).orElse(book.bookName());
    }

    private int starX() {
        return screenX + screenWidth - 6 - font.width(clock()) - 16;
    }

    private boolean overStar(double mouseX, double mouseY) {
        return bookmarkable() != null && GuideBlocks.inside(mouseX, mouseY, starX() - 2, screenY + 2, 12, 12);
    }

    /** A 7x7 star, filled or an outline. */
    private static void star(GuiGraphics graphics, int x, int y, boolean filled, int color) {
        String[] shape = { "   #   ", "  ###  ", "#######", " ##### ", "  ###  ", " ## ## ", "##   ##" };
        String[] outline = { "   #   ", "  # #  ", "##   ##", " #   # ", "  # #  ", " ## ## ", "##   ##" };
        String[] rows = filled ? shape : outline;
        for (int row = 0; row < rows.length; row++) {
            for (int column = 0; column < rows[row].length(); column++) {
                if (rows[row].charAt(column) == '#') {
                    graphics.fill(x + column, y + row, x + column + 1, y + row + 1, color);
                }
            }
        }
    }

    private int tabWidth(DataPadText name) {
        return font.width(name.text().getString().toUpperCase(java.util.Locale.ROOT)) + 8;
    }

    private void tab(GuiGraphics graphics, int x, int y, DataPadText name, boolean active, int mouseX, int mouseY) {
        String label = name.text().getString().toUpperCase(java.util.Locale.ROOT);
        int width = tabWidth(name);
        boolean hovered = !active && GuideBlocks.inside(mouseX, mouseY, x, y - 2, width, 12);
        if (active || hovered) {
            graphics.fill(x, y - 2, x + width, y + 10, active ? DataPadTheme.SELECTED : DataPadTheme.HOVER);
        }
        graphics.drawString(font, label, x + 4, y, active ? DataPadTheme.ACCENT : hovered ? DataPadTheme.BRIGHT :
                DataPadTheme.DIM, false);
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
        if (!query().isEmpty()) {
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
        return !query().isEmpty() &&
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
        if (isReport() && report != null) {
            if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && topBarClicked(mouseX, mouseY)) {
                return true;
            }
            return report.mouseClicked(mouseX, mouseY, button);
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
        if (topBarClicked(mouseX, mouseY)) {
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

    /** Handles a click on the top bar's buttons and tabs; returns whether it was on one. */
    private boolean topBarClicked(double mouseX, double mouseY) {
        int y = screenY + 4;
        if (GuideBlocks.inside(mouseX, mouseY, screenX + 3, y - 2, 10, 12)) {
            back();
        } else if (GuideBlocks.inside(mouseX, mouseY, screenX + 14, y - 2, 10, 12)) {
            forward();
        } else if (GuideBlocks.inside(mouseX, mouseY, guideTabX, y - 2, apiTabX - guideTabX, 12)) {
            switchApp(false);
        } else if (GuideBlocks.inside(mouseX, mouseY, apiTabX, y - 2, reportTabX - apiTabX, 12)) {
            switchApp(true);
        } else if (GuideBlocks.inside(mouseX, mouseY, reportTabX, y - 2, tabsEnd - reportTabX, 12)) {
            openReport();
        } else if (overStar(mouseX, mouseY)) {
            toggleBookmark();
        } else {
            return false;
        }
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (isReport() && report != null && report.mouseDragged(mouseX, mouseY)) {
            return true;
        }
        if (dragHandler != null) {
            dragHandler.accept(dragX);
            return true;
        }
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
        if (report != null) {
            report.mouseReleased();
        }
        if (dragRelease != null) {
            dragRelease.run();
        }
        dragHandler = null;
        dragRelease = null;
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
        if (isReport() && report != null) {
            return report.mouseScrolled(mouseX, mouseY, delta);
        }
        if (mouseX < sideX + sideWidth + 4) {
            sideScroll = clampSideScroll(sideScroll - delta * ROW);
        } else {
            scroll = clampScroll(scroll - delta * SCROLL_STEP);
        }
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (isReport() && report != null) {
            if (report.keyPressed(key, scanCode, modifiers)) {
                return true;
            }
            boolean alt = (modifiers & GLFW.GLFW_MOD_ALT) != 0;
            if (key == GLFW.GLFW_KEY_BACKSPACE || alt && key == GLFW.GLFW_KEY_LEFT) {
                back();
                return true;
            } else if (alt && key == GLFW.GLFW_KEY_RIGHT) {
                forward();
                return true;
            }
            return super.keyPressed(key, scanCode, modifiers);
        }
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
        if (viewerKey(key) && !control) {
            if (!(key == GLFW.GLFW_KEY_R ? RecipeViewers.showRecipes(hoveredStack) :
                    RecipeViewers.showUses(hoveredStack))) {
                viewerFailedStack = hoveredStack.copy();
                viewerFailedAt = Util.getMillis();
            }
            return true;
        }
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
            case GLFW.GLFW_KEY_D -> {
                if (!control) {
                    return super.keyPressed(key, scanCode, modifiers);
                }
                toggleBookmark();
            }
            default -> {
                return super.keyPressed(key, scanCode, modifiers);
            }
        }
        return true;
    }

    @Override
    public boolean charTyped(char character, int modifiers) {
        if (isReport() && report != null) {
            return report.charTyped(character, modifiers);
        }
        if (search == null) {
            return super.charTyped(character, modifiers);
        }
        if (!search.isFocused()) {
            char lower = Character.toLowerCase(character);
            if ((lower == 'r' || lower == 'u') && !hoveredStack.isEmpty() && RecipeViewers.available()) {
                return true;
            }
            if (!Character.isLetterOrDigit(character)) {
                return super.charTyped(character, modifiers);
            }
            focusSearch();
            search.setValue("");
        }
        return search.charTyped(character, modifiers);
    }

    /** Whether the key is one of the recipe viewer's, over an item, with a viewer installed. */
    private boolean viewerKey(int key) {
        return (key == GLFW.GLFW_KEY_R || key == GLFW.GLFW_KEY_U) && !hoveredStack.isEmpty() &&
                RecipeViewers.available();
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
    public void tick() {
        if (report != null) {
            report.tick();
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
