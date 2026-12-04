package io.pengudev.opencomputers.client.datapad;

import io.pengudev.opencomputers.client.datapad.GuideBlocks.Block;
import io.pengudev.opencomputers.common.apidoc.ComponentDoc;
import io.pengudev.opencomputers.common.apidoc.ComponentDocs;
import io.pengudev.opencomputers.common.apidoc.MethodDoc;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The API reference's pages, laid out like reference docs: what the component is, how to get it, then its methods
 * (signature, description, parameters, results), values, signals, an example and related pages, always in that
 * order. Methods can be scrolled to by name, as {@code "api:<component>#<method>"}.
 */
final class ApiPages {

    private static final int INDENT = 8;

    private ApiPages() {}

    static GuidePage landing(GuideContext context, int width) {
        GuidePage page = new GuidePage(0);
        page.add(new GuideBlocks.Title(context, ItemStack.EMPTY, DataPadText.API_TITLE.text(), width));
        page.add(new GuideBlocks.Text(context, DataPadText.API_INTRO.text().getString(), width));
        page.gap(GuidePage.SECTION_GAP + 2);
        page.add(new GuideBlocks.Heading(context, DataPadText.GROUPS.text(), DataPadTheme.BRIGHT));
        page.gap(2);
        List<GuideBlocks.Chips.Chip> chips = new ArrayList<>();
        for (ComponentDocs.Group group : ComponentDocs.groups()) {
            if (!ComponentDocs.in(group.id()).isEmpty()) {
                chips.add(new GuideBlocks.Chips.Chip(new ItemStack(group.icon()), group.name(),
                        () -> context.openCategory(group.id())));
            }
        }
        page.add(new GuideBlocks.Chips(context, chips, width));
        return page;
    }

    static GuidePage component(GuideContext context, ComponentDoc doc, int width) {
        GuidePage page = new GuidePage(0);
        String id = ComponentDocs.id(doc);
        page.add(new GuideBlocks.Title(context, ApiIndex.icon(doc), Component.literal(doc.name()), width));
        page.gap(2);
        page.add(new GuideBlocks.Text(context, doc.summary(), width));

        // How to get it.
        section(context, page, DataPadText.GET_IT.text());
        page.add(new GuideBlocks.Text(context, DataPadText.GET_IT_TEXT.text(doc.name()).getString() +
                (doc.obtain() == null ? "" : "$(br2)" + doc.obtain()), width));
        List<ItemStack> providers = ApiIndex.providers(doc);
        if (!providers.isEmpty()) {
            page.gap(4);
            page.add(new GuideBlocks.Heading(context, DataPadText.PROVIDED_BY.text(), DataPadTheme.DIM));
            page.add(new GuideBlocks.Items(context, providers, width));
        }

        // Methods.
        List<MethodDoc> methods = doc.methods();
        if (!methods.isEmpty()) {
            section(context, page, DataPadText.METHODS.text(methods.size()));
            page.add(new GuideBlocks.Text(context, index(id, methods), width));
            page.gap(6);
            methods(context, page, methods, width);
        }

        // Values.
        if (!doc.values().isEmpty()) {
            section(context, page, DataPadText.VALUES.text());
            for (ComponentDoc.Value value : doc.values()) {
                page.anchor("value:" + value.name());
                page.add(new GuideBlocks.Heading(context, Component.literal(value.name()), DataPadTheme.BRIGHT));
                page.add(new GuideBlocks.Text(context, value.summary(), width));
                page.gap(6);
                methods(context, page, value.methods(), width);
            }
        }

        // Signals.
        if (!doc.signals().isEmpty()) {
            section(context, page, DataPadText.SIGNALS.text());
            page.add(new GuideBlocks.Text(context, DataPadText.SIGNALS_TEXT.text().getString(), width));
            page.gap(6);
            for (ComponentDoc.Signal signal : doc.signals()) {
                page.add(new Signature(context, "$(l)$(thing)" + signal.name() + "$()$(code)(" +
                        signal.arguments() + ")$()", null, width));
                page.gap(2);
                page.add(new Indented(new GuideBlocks.Text(context, signal.description(), width - INDENT),
                        INDENT));
                page.gap(6);
            }
        }

        // Example.
        if (doc.example() != null) {
            section(context, page, DataPadText.EXAMPLE.text());
            page.add(new Code(context, doc.example(), width));
        }

        // Related pages.
        List<GuideBlocks.Chips.Chip> chips = new ArrayList<>();
        for (String entry : doc.guide()) {
            context.book().entry(entry).ifPresent(found -> chips.add(new GuideBlocks.Chips.Chip(
                    new ItemStack(found.icon()), context.book().name(found), () -> context.openEntry(entry))));
        }
        if (!chips.isEmpty()) {
            section(context, page, DataPadText.SEE_ALSO.text());
            page.add(new GuideBlocks.Chips(context, chips, width));
        }
        page.gap(GuidePage.SECTION_GAP);
        return page;
    }

    private static void section(GuideContext context, GuidePage page, Component title) {
        page.gap(GuidePage.SECTION_GAP + 4);
        page.add(new GuideBlocks.Heading(context, title, DataPadTheme.ACCENT));
        page.gap(2);
    }

    /** Links to the methods, separated by dots. */
    private static String index(String id, List<MethodDoc> methods) {
        StringBuilder text = new StringBuilder();
        for (MethodDoc method : methods) {
            if (!text.isEmpty()) {
                text.append("  ");
            }
            text.append("$(l:api:").append(id).append('#').append(method.name()).append(')')
                    .append(method.name()).append("$(/l)");
        }
        return text.toString();
    }

    private static void methods(GuideContext context, GuidePage page, List<MethodDoc> methods, int width) {
        for (MethodDoc method : methods) {
            page.anchor(method.name());
            String signature = "$(l)$(thing)" + method.name() + "$()$(code)(" + method.arguments() + ")" +
                    (method.returns().isEmpty() ? "" : ":" + method.returns()) + "$()";
            String badge = method.direct() ? method.limit() < Integer.MAX_VALUE ?
                    DataPadText.DIRECT_LIMIT.text(method.limit()).getString() : DataPadText.DIRECT.text().getString() :
                    null;
            page.add(new Signature(context, signature, badge, width));
            page.gap(2);
            page.add(new Indented(new GuideBlocks.Text(context, details(method), width - INDENT), INDENT));
            page.gap(8);
        }
    }

    /** The description, parameters, results and the variants having it. */
    private static String details(MethodDoc method) {
        StringBuilder text = new StringBuilder(method.description());
        for (MethodDoc.Param param : method.params()) {
            text.append("$(li)$(item)").append(param.name()).append(param.varargs() ? "..." : "").append("$()");
            if (!param.type().isEmpty()) {
                text.append("  $(code)").append(param.type()).append("$()");
            }
            if (param.optional()) {
                text.append("  $(o)").append(DataPadText.OPTIONAL.text().getString());
                if (!param.fallback().isEmpty()) {
                    text.append(", ").append(DataPadText.DEFAULT.text(param.fallback()).getString());
                }
                text.append("$()");
            }
        }
        if (!method.returns().isEmpty()) {
            text.append("$(li)$(o)").append(DataPadText.RETURNS.text().getString()).append("$()  $(code)")
                    .append(method.returns()).append("$()");
        }
        if (!method.variants().isEmpty()) {
            text.append("$(br2)$(o)").append(DataPadText.ONLY.text(String.join(", ", method.variants()))
                    .getString()).append("$()");
        }
        return text.toString();
    }

    // ----------------------------------------------------------------------- //

    /** A method's or signal's signature, with a bar on the left and an optional badge on the right. */
    private static final class Signature implements Block {

        private final GuideContext context;
        private final GuideBlocks.Text text;
        private final String badge;
        private final int width;

        Signature(GuideContext context, String markup, String badge, int width) {
            this.context = context;
            this.badge = badge == null ? null : badge.toUpperCase(Locale.ROOT);
            this.width = width;
            int badgeWidth = this.badge == null ? 0 : context.font().width(this.badge) + 10;
            this.text = new GuideBlocks.Text(context, markup, width - 6 - badgeWidth);
        }

        @Override
        public int height() {
            return text.height() + 4;
        }

        @Override
        public void render(GuiGraphics graphics, int x, int y, int mouseX, int mouseY) {
            graphics.fill(x, y, x + width, y + height(), DataPadTheme.HOVER);
            graphics.fill(x, y, x + 2, y + height(), DataPadTheme.RULE);
            text.render(graphics, x + 6, y + 2, mouseX, mouseY);
            if (badge != null) {
                Font font = context.font();
                int badgeX = x + width - font.width(badge) - 6;
                graphics.fill(badgeX - 3, y + 1, x + width - 2, y + 11, DataPadTheme.SELECTED);
                graphics.drawString(font, badge, badgeX, y + 2, DataPadTheme.ACCENT, false);
            }
        }

        @Override
        public boolean click(int x, int y, double mouseX, double mouseY) {
            return text.click(x + 6, y + 2, mouseX, mouseY);
        }
    }

    /** A block moved to the right. */
    private record Indented(Block block, int indent) implements Block {

        @Override
        public int height() {
            return block.height();
        }

        @Override
        public void render(GuiGraphics graphics, int x, int y, int mouseX, int mouseY) {
            block.render(graphics, x + indent, y, mouseX, mouseY);
        }

        @Override
        public boolean click(int x, int y, double mouseX, double mouseY) {
            return block.click(x + indent, y, mouseX, mouseY);
        }
    }

    /** Lua code, line by line, in a box; long lines are cut off. */
    private static final class Code implements Block {

        private final GuideContext context;
        private final List<String> lines;
        private final int width;

        Code(GuideContext context, String code, int width) {
            this.context = context;
            this.width = width;
            this.lines = code.lines().map(line -> context.font().plainSubstrByWidth(line.replace("\t", "  "),
                    width - 12)).toList();
        }

        @Override
        public int height() {
            return lines.size() * GuideBlocks.LINE + 10;
        }

        @Override
        public void render(GuiGraphics graphics, int x, int y, int mouseX, int mouseY) {
            graphics.fill(x, y, x + width, y + height(), DataPadTheme.SLOT);
            DataPadTheme.frame(graphics, x, y, width, height(), DataPadTheme.FAINT);
            for (int i = 0; i < lines.size(); i++) {
                graphics.drawString(context.font(), lines.get(i), x + 6, y + 5 + i * GuideBlocks.LINE,
                        DataPadTheme.CODE, false);
            }
        }
    }
}
