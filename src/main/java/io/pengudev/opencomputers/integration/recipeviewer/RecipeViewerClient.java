package io.pengudev.opencomputers.integration.recipeviewer;

import io.pengudev.opencomputers.api.OpenComputersAPI;
import io.pengudev.opencomputers.api.manual.ManualLocation;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewerContent.ComponentDoc;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewerContent.Method;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/** Client side helpers shared by the recipe viewer plugins: laying out docs, drawing and handling the buttons. */
public final class RecipeViewerClient {

    private RecipeViewerClient() {}

    /** Size of the component API pages, for viewers without scrolling. */
    public static final int DOC_WIDTH = 160;
    public static final int DOC_LINES = 11;
    public static final int LINE_HEIGHT = 10;

    public static final int SIGNATURE_COLOR = 0x000000;
    public static final int DESCRIPTION_COLOR = 0x555555;
    public static final int SIGNATURE_COLOR_DARK = 0xFFFFFF;
    public static final int DESCRIPTION_COLOR_DARK = 0xAAAAAA;

    public static final int BUTTON_WIDTH = 100;
    public static final int BUTTON_HEIGHT = 20;

    private static final ResourceLocation WIDGETS = new ResourceLocation("textures/gui/widgets.png");

    public record DocLine(FormattedCharSequence text, boolean signature) {}

    public static RegistryAccess registryAccess() {
        ClientLevel level = Minecraft.getInstance().level;
        return level == null ? RegistryAccess.EMPTY : level.registryAccess();
    }

    public static List<FormattedText> docText(ComponentDoc doc) {
        Style signature = Style.EMPTY.withColor(TextColor.fromRgb(SIGNATURE_COLOR));
        Style description = Style.EMPTY.withColor(TextColor.fromRgb(DESCRIPTION_COLOR));
        List<FormattedText> text = new ArrayList<>();
        for (Method method : doc.methods()) {
            text.add(Component.literal(method.signature()).withStyle(signature));
            if (!method.description().isEmpty()) {
                text.add(Component.literal("  " + method.description()).withStyle(description));
            }
        }
        return text;
    }

    public static List<DocLine> docLines(Font font, ComponentDoc doc, int width) {
        List<DocLine> lines = new ArrayList<>();
        for (Method method : doc.methods()) {
            for (FormattedCharSequence line : font.split(Component.literal(method.signature()), width)) {
                lines.add(new DocLine(line, true));
            }
            if (!method.description().isEmpty()) {
                int indent = font.width("  ");
                for (FormattedCharSequence line : font.split(Component.literal(method.description()),
                        width - indent)) {
                    lines.add(new DocLine(FormattedCharSequence.composite(
                            Component.literal("  ").getVisualOrderText(), line), false));
                }
            }
        }
        return lines;
    }

    public static List<List<DocLine>> pages(List<DocLine> lines, int perPage) {
        List<List<DocLine>> pages = new ArrayList<>();
        List<DocLine> page = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            DocLine line = lines.get(i);
            boolean lastOnPage = page.size() == perPage - 1;
            boolean continues = i + 1 < lines.size() && !lines.get(i + 1).signature();
            if (page.size() == perPage || lastOnPage && line.signature() && continues && !page.isEmpty()) {
                pages.add(page);
                page = new ArrayList<>();
            }
            page.add(line);
        }
        if (!page.isEmpty()) {
            pages.add(page);
        }
        return pages;
    }

    public static void drawButton(GuiGraphics graphics, int x, int y, int width, int height, Component text,
                                  boolean hovered) {
        graphics.blitNineSliced(WIDGETS, x, y, width, height, 20, 4, 200, 20, 0, hovered ? 86 : 66);
        Font font = Minecraft.getInstance().font;
        graphics.drawCenteredString(font, text, x + width / 2, y + (height - 8) / 2, 0xFFFFFF);
    }

    public static void openManual(ManualLocation location, boolean click) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        if (click) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
        }
        OpenComputersAPI.get().manual().open(minecraft.player, location);
    }
}
