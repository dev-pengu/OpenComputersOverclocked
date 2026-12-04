package io.pengudev.opencomputers.client.datapad;

import io.pengudev.opencomputers.client.datapad.GuideBlocks.Block;
import io.pengudev.opencomputers.common.apidoc.ComponentDoc;
import io.pengudev.opencomputers.common.apidoc.ComponentDocs;
import io.pengudev.opencomputers.common.apidoc.MethodDoc;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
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
            methods(context, page, doc, methods, width);
        }

        // Values.
        if (!doc.values().isEmpty()) {
            section(context, page, DataPadText.VALUES.text());
            for (ComponentDoc.Value value : doc.values()) {
                page.anchor("value:" + value.name());
                page.add(new GuideBlocks.Heading(context, Component.literal(value.name()), DataPadTheme.BRIGHT));
                page.add(new GuideBlocks.Text(context, value.summary(), width));
                page.gap(6);
                methods(context, page, doc, value.methods(), width);
            }
        }

        // Errors of every method.
        List<ComponentDoc.Error> general = doc.errors().stream().filter(error -> error.method() == null).toList();
        if (!general.isEmpty()) {
            section(context, page, DataPadText.ERRORS.text());
            StringBuilder text = new StringBuilder(DataPadText.ERRORS_TEXT.text().getString());
            general.forEach(error -> text.append(error(error)));
            page.add(new GuideBlocks.Text(context, text.toString(), width));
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

    private static void methods(GuideContext context, GuidePage page, ComponentDoc doc, List<MethodDoc> methods,
                                int width) {
        for (MethodDoc method : methods) {
            page.anchor(method.name());
            String signature = "$(l)$(thing)" + method.name() + "$()$(code)(" + method.arguments() + ")" +
                    (method.returns().isEmpty() ? "" : ":" + method.returns()) + "$()";
            String badge = method.direct() ? method.limit() < Integer.MAX_VALUE ?
                    DataPadText.DIRECT_LIMIT.text(method.limit()).getString() : DataPadText.DIRECT.text().getString() :
                    null;
            page.add(new Signature(context, signature, badge, width));
            page.gap(2);
            page.add(new Indented(new GuideBlocks.Text(context, details(doc, method), width - INDENT), INDENT));
            page.gap(8);
        }
    }

    /** The description, parameters, results, errors and the variants having it. */
    private static String details(ComponentDoc doc, MethodDoc method) {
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
        doc.errors(method.name()).forEach(error -> text.append(error(error)));
        if (!method.variants().isEmpty()) {
            text.append("$(br2)$(o)").append(DataPadText.ONLY.text(String.join(", ", method.variants()))
                    .getString()).append("$()");
        }
        return text.toString();
    }

    /** A list item: what's raised or returned, and when. */
    private static String error(ComponentDoc.Error error) {
        String result = error.raised() ? "\"" + error.message() + "\"" : "nil, \"" + error.message() + "\"";
        DataPadText kind = error.raised() ? DataPadText.RAISES : DataPadText.FAILS;
        return "$(li)$(o)" + kind.text().getString() + "$()  $(code)" + result + "$()  " + error.when();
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

    /**
     * Lua code in a box, under a header with a button copying it. Lines too long for the box wrap at a space, or
     * anywhere if they have none, and carry on indented further than they started.
     */
    private static final class Code implements Block {

        private static final int PAD = 6;
        private static final int HEADER = 13;
        private static final String LANGUAGE = "LUA";

        private record Line(String text, int indent) {}

        private final GuideContext context;
        private final String code;
        private final List<Line> lines = new ArrayList<>();
        private final int width;
        private long copiedAt = -1;

        Code(GuideContext context, String code, int width) {
            this.context = context;
            this.code = code;
            this.width = width;
            Font font = context.font();
            int room = width - PAD * 2;
            for (String source : code.replace("\t", "  ").lines().toList()) {
                String rest = source.stripLeading();
                int indent = font.width(source.substring(0, source.length() - rest.length()));
                int wrapped = indent + font.width("    ");
                int lineIndent = indent;
                do {
                    String part = font.plainSubstrByWidth(rest, Math.max(room - lineIndent, font.width("W")));
                    if (part.isEmpty()) {
                        part = rest.substring(0, 1);
                    } else if (part.length() < rest.length()) {
                        int space = part.lastIndexOf(' ');
                        if (space > 0) {
                            part = part.substring(0, space + 1);
                        }
                    }
                    lines.add(new Line(part.stripTrailing(), lineIndent));
                    rest = rest.substring(part.length()).stripLeading();
                    lineIndent = wrapped;
                } while (!rest.isEmpty());
            }
        }

        @Override
        public int height() {
            return HEADER + lines.size() * GuideBlocks.LINE + 8;
        }

        @Override
        public void render(GuiGraphics graphics, int x, int y, int mouseX, int mouseY) {
            Font font = context.font();
            graphics.fill(x, y, x + width, y + height(), DataPadTheme.SLOT);
            DataPadTheme.frame(graphics, x, y, width, height(), DataPadTheme.FAINT);
            graphics.fill(x + 1, y + HEADER, x + width - 1, y + HEADER + 1, DataPadTheme.FAINT);
            graphics.drawString(font, LANGUAGE, x + PAD, y + 3, DataPadTheme.DIM, false);

            boolean copied = copiedAt >= 0 && Util.getMillis() - copiedAt < 1500;
            String button = button(copied);
            int buttonX = x + width - PAD - font.width(button);
            boolean hovered = overButton(x, y, mouseX, mouseY);
            if (hovered) {
                graphics.fill(buttonX - 3, y + 1, x + width - 2, y + HEADER, DataPadTheme.SELECTED);
            }
            graphics.drawString(font, button, buttonX, y + 3,
                    copied ? DataPadTheme.ACCENT : hovered ? DataPadTheme.BRIGHT : DataPadTheme.DIM, false);

            int lineY = y + HEADER + 5;
            for (Line line : lines) {
                graphics.drawString(font, line.text(), x + PAD + line.indent(), lineY, DataPadTheme.CODE, false);
                lineY += GuideBlocks.LINE;
            }
        }

        @Override
        public boolean click(int x, int y, double mouseX, double mouseY) {
            if (!overButton(x, y, mouseX, mouseY)) {
                return false;
            }
            Minecraft minecraft = Minecraft.getInstance();
            minecraft.keyboardHandler.setClipboard(code);
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.8f,
                    0.25f));
            copiedAt = Util.getMillis();
            return true;
        }

        private String button(boolean copied) {
            return (copied ? DataPadText.COPIED : DataPadText.COPY).text().getString().toUpperCase(Locale.ROOT);
        }

        private boolean overButton(int x, int y, double mouseX, double mouseY) {
            Font font = context.font();
            int buttonWidth = Math.max(font.width(button(false)), font.width(button(true))) + PAD + 3;
            return GuideBlocks.inside(mouseX, mouseY, x + width - buttonWidth, y, buttonWidth, HEADER);
        }
    }
}
