package io.pengudev.opencomputers.client.datapad;

import io.pengudev.opencomputers.api.manual.ManualPage;
import io.pengudev.opencomputers.client.datapad.GuideBlocks.Block;
import io.pengudev.opencomputers.common.apidoc.ComponentDoc;
import io.pengudev.opencomputers.common.apidoc.ComponentDocs;
import io.pengudev.opencomputers.common.manual.ManualBook;
import io.pengudev.opencomputers.common.manual.ManualCategory;
import io.pengudev.opencomputers.common.manual.ManualEntry;
import io.pengudev.opencomputers.common.manual.ManualFlags;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * A page of the guide laid out for a width: an entry's pages one after the other, or the landing page. Remembers
 * where each of the entry's pages starts, to scroll to them.
 */
final class GuidePage {

    static final int SECTION_GAP = 8;

    private record Placed(Block block, int y) {}

    private final List<Placed> blocks = new ArrayList<>();
    private final int[] pageStarts;
    private final Map<String, Integer> anchors = new HashMap<>();
    private int height;

    GuidePage(int pages) {
        this.pageStarts = new int[pages];
    }

    int height() {
        return height;
    }

    /** Where the entry's page starts, from the top of this page. */
    /** Marks the current end of the page, to scroll to by name. */
    void anchor(String name) {
        anchors.putIfAbsent(name, height);
    }

    /** Where the named anchor is, or 0. */
    int anchorStart(String name) {
        return anchors.getOrDefault(name, 0);
    }

    int pageStart(int page) {
        return page >= 0 && page < pageStarts.length ? pageStarts[page] : 0;
    }

    void add(Block block) {
        if (block.height() > 0) {
            blocks.add(new Placed(block, height));
            height += block.height();
        }
    }

    void gap(int size) {
        add(new GuideBlocks.Gap(size));
    }

    /** Draws the blocks in view, the page being scrolled so that its top is at y. */
    void render(GuiGraphics graphics, int x, int y, int top, int bottom, int mouseX, int mouseY) {
        boolean mouseInView = mouseY >= top && mouseY < bottom;
        for (Placed placed : blocks) {
            int by = y + placed.y();
            if (by + placed.block().height() >= top && by < bottom) {
                placed.block().render(graphics, x, by, mouseInView ? mouseX : -1, mouseInView ? mouseY : -1);
            }
        }
    }

    boolean click(int x, int y, double mouseX, double mouseY) {
        for (Placed placed : blocks) {
            int by = y + placed.y();
            if (mouseY >= by && mouseY < by + placed.block().height() &&
                    placed.block().click(x, by, mouseX, mouseY)) {
                return true;
            }
        }
        return false;
    }

    // ----------------------------------------------------------------------- //

    static GuidePage landing(GuideContext context, int width) {
        ManualBook book = context.book();
        GuidePage page = new GuidePage(0);
        page.add(new GuideBlocks.Title(context, ItemStack.EMPTY, Component.literal(book.bookName()), width));
        page.add(new GuideBlocks.Text(context, book.bookLandingText(), width));
        List<GuideBlocks.Chips.Chip> bookmarks = new ArrayList<>();
        for (String target : DataPadBookmarks.all()) {
            if (DataPadScreen.exists(target)) {
                bookmarks.add(new GuideBlocks.Chips.Chip(DataPadScreen.icon(target), DataPadScreen.name(target),
                        () -> context.openEntry(target)));
            }
        }
        if (!bookmarks.isEmpty()) {
            page.gap(SECTION_GAP + 2);
            page.add(new GuideBlocks.Heading(context, DataPadText.BOOKMARKS.text(), DataPadTheme.BRIGHT));
            page.gap(2);
            page.add(new GuideBlocks.Chips(context, bookmarks, width));
        }
        page.gap(SECTION_GAP + 2);
        page.add(new GuideBlocks.Heading(context, DataPadText.CATEGORIES.text(), DataPadTheme.BRIGHT));
        page.gap(2);
        List<GuideBlocks.Chips.Chip> chips = new ArrayList<>();
        for (ManualCategory category : book.children(null)) {
            if (GuideIndex.visible(category)) {
                chips.add(new GuideBlocks.Chips.Chip(new ItemStack(category.icon()), book.name(category),
                        () -> context.openCategory(category.id())));
            }
        }
        page.add(new GuideBlocks.Chips(context, chips, width));
        return page;
    }

    static GuidePage entry(GuideContext context, ManualEntry entry, int width) {
        ManualBook book = context.book();
        GuidePage page = new GuidePage(entry.pages().size());
        page.add(new GuideBlocks.Title(context, new ItemStack(entry.icon()), Component.literal(book.name(entry)),
                width));
        page.gap(4);
        components(context, entry, page, width);
        boolean previousWasText = false;
        for (int i = 0; i < entry.pages().size(); i++) {
            ManualPage manualPage = entry.pages().get(i);
            page.pageStarts[i] = page.height;
            if (!ManualFlags.test(manualPage.flag())) {
                continue;
            }
            boolean text = manualPage instanceof ManualPage.Text textPage && textPage.title() == null;
            if (page.blocks.size() > 2) {
                page.gap(text && previousWasText ? GuideBlocks.LINE / 2 : SECTION_GAP);
            }
            page.pageStarts[i] = page.height;
            new Section(context, entry, i, width, page).add(manualPage);
            previousWasText = text;
        }
        page.gap(SECTION_GAP);
        return page;
    }

    /** Adds one of an entry's pages. */
    private record Section(GuideContext context, ManualEntry entry, int index, int width, GuidePage page) {

        private String text(String field, String english) {
            return context.book().pageText(entry, index, field, english);
        }

        private void title(@Nullable String title) {
            if (title != null) {
                page.add(new GuideBlocks.Heading(context, Component.literal(text("title", title)),
                        DataPadTheme.BRIGHT));
            }
        }

        private void body(@Nullable String text) {
            if (text != null) {
                page.add(new GuideBlocks.Text(context, text("text", text), width));
            }
        }

        void add(ManualPage manualPage) {
            if (manualPage instanceof ManualPage.Text text) {
                title(text.title());
                body(text.text());
            } else if (manualPage instanceof ManualPage.Spotlight spotlight) {
                ItemStack stack = new ItemStack(spotlight.item());
                Component name = spotlight.title() != null ? Component.literal(text("title", spotlight.title())) :
                        stack.getHoverName();
                page.add(new GuideBlocks.Spotlight(context, stack, name));
                page.gap(2);
                body(spotlight.text());
            } else if (manualPage instanceof ManualPage.Tiers tiers) {
                tiers(tiers);
            } else if (manualPage instanceof ManualPage.Items items) {
                title(items.title());
                page.add(new GuideBlocks.Items(context, stacks(items.items()), width));
                if (items.text() != null) {
                    page.gap(4);
                }
                body(items.text());
            } else if (manualPage instanceof ManualPage.Crafting crafting) {
                recipes(crafting.title(), crafting.text(), GuideBlocks.Recipes.of(context, width, crafting.recipe(),
                        crafting.recipe2()));
            } else if (manualPage instanceof ManualPage.Smelting smelting) {
                recipes(smelting.title(), smelting.text(), GuideBlocks.Recipes.of(context, width, smelting.recipe(),
                        smelting.recipe2()));
            } else if (manualPage instanceof ManualPage.Image image) {
                title(image.title());
                page.add(GuideBlocks.Image.of(image.images(), image.border(), width));
                if (image.text() != null) {
                    page.gap(4);
                }
                body(image.text());
            } else if (manualPage instanceof ManualPage.Link link) {
                title(link.title());
                body(link.text());
                page.gap(4);
                page.add(new GuideBlocks.Button(context, DataPadText.OPEN_LINK.text(text("link_text",
                        link.linkText())), () -> context.openUrl(link.url())));
            } else if (manualPage instanceof ManualPage.Relations relations) {
                page.add(new GuideBlocks.Heading(context, relations.title() != null ?
                        Component.literal(text("title", relations.title())) : DataPadText.SEE_ALSO.text(),
                        DataPadTheme.BRIGHT));
                body(relations.text());
                page.gap(2);
                List<GuideBlocks.Chips.Chip> chips = new ArrayList<>();
                for (String id : relations.entries()) {
                    context.book().entry(id).ifPresent(related -> chips.add(new GuideBlocks.Chips.Chip(
                            new ItemStack(related.icon()), context.book().name(related),
                            () -> context.openEntry(id))));
                }
                page.add(new GuideBlocks.Chips(context, chips, width));
            }
        }

        /** Tabs for the tiers, then the chosen one's item, text and recipe. */
        private void tiers(ManualPage.Tiers tiers) {
            title(tiers.title());
            List<ManualPage.Tier> all = tiers.tiers();
            int chosen = Math.min(context.tier(entry.id(), index), all.size() - 1);
            List<String> labels = new ArrayList<>();
            for (int i = 0; i < all.size(); i++) {
                labels.add(text("tier." + i + ".label", all.get(i).label()));
            }
            page.add(new GuideBlocks.Tabs(context, labels, chosen, tier -> context.chooseTier(entry.id(), index,
                    tier), width));
            page.gap(4);
            ManualPage.Tier tier = all.get(chosen);
            ItemStack stack = new ItemStack(tier.item());
            page.add(new GuideBlocks.Spotlight(context, stack, stack.getHoverName()));
            if (tier.text() != null) {
                page.gap(2);
                page.add(new GuideBlocks.Text(context, text("tier." + chosen + ".text", tier.text()), width));
            }
            GuideBlocks.Recipes.of(context, width, ManualPage.recipe(tier.item())).ifPresent(recipes -> {
                page.gap(6);
                page.add(recipes);
            });
            for (int i = 0; i < tier.notes().size(); i++) {
                ManualPage.Text note = tier.notes().get(i);
                if (ManualFlags.test(note.flag())) {
                    page.gap(4);
                    page.add(new GuideBlocks.Text(context, text("tier." + chosen + ".note." + i, note.text()),
                            width));
                }
            }
        }

        private void recipes(@Nullable String title, @Nullable String text,
                             Optional<GuideBlocks.Recipes> recipes) {
            if (recipes.isEmpty() && text == null) {
                return;
            }
            title(title);
            recipes.ifPresent(found -> {
                page.add(found);
                if (text != null) {
                    page.gap(4);
                }
            });
            body(text);
        }

        private static List<ItemStack> stacks(List<ItemLike> items) {
            return items.stream().map(ItemStack::new).toList();
        }
    }

    /** Chips leading to the API reference of the components the entry's items provide. */
    private static void components(GuideContext context, ManualEntry entry, GuidePage page, int width) {
        Set<Item> items = new LinkedHashSet<>();
        for (ManualPage manualPage : entry.pages()) {
            if (manualPage instanceof ManualPage.Spotlight spotlight) {
                items.add(spotlight.item().asItem());
            } else if (manualPage instanceof ManualPage.Items row) {
                row.items().forEach(item -> items.add(item.asItem()));
            } else if (manualPage instanceof ManualPage.Tiers tiers) {
                tiers.tiers().forEach(tier -> items.add(tier.item().asItem()));
            }
        }
        entry.mappings().keySet().forEach(item -> items.add(item.asItem()));
        Set<ComponentDoc> docs = new LinkedHashSet<>();
        items.forEach(item -> docs.addAll(ApiIndex.components(item)));
        if (docs.isEmpty()) {
            return;
        }
        List<GuideBlocks.Chips.Chip> chips = new ArrayList<>();
        for (ComponentDoc doc : docs) {
            String target = DataPadScreen.API + ComponentDocs.id(doc);
            chips.add(new GuideBlocks.Chips.Chip(ApiIndex.icon(doc), doc.name(), () -> context.openEntry(target)));
        }
        page.add(new GuideBlocks.Heading(context, DataPadText.COMPONENTS.text(), DataPadTheme.DIM));
        page.add(new GuideBlocks.Chips(context, chips, width));
        page.gap(SECTION_GAP);
    }
}
