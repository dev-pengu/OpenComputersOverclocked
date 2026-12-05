package io.pengudev.opencomputers.client.datapad.report;

import io.pengudev.opencomputers.client.datapad.DataPadTheme;

import net.minecraft.SharedConstants;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * A text box of several lines in the Data Pad's look: vanilla's text editing ({@link PadTextField}) with own
 * drawing, scrolling and focus. The box's width is fixed, so it's made again when the screen is laid out.
 */
final class DataPadTextArea {

    private static final int PAD = 3;
    private static final int LINE = 9;
    /** The share of the limit from which the character count shows. */
    private static final double SHOW_COUNT = 0.8;

    private final Font font;
    private final PadTextField field;
    private final Supplier<Component> placeholder;
    private boolean muted;
    final int x, y, width, height;
    private double scroll;
    private boolean focused;
    private int frame;

    DataPadTextArea(Font font, int x, int y, int width, int height, Supplier<Component> placeholder, int limit,
                    String value, Consumer<String> listener) {
        this.font = font;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.placeholder = placeholder;
        this.field = new PadTextField(font, width - 2 * PAD - 4);
        field.setCharacterLimit(limit);
        field.setValue(value);
        field.setValueListener(text -> {
            if (!muted) {
                listener.accept(text);
            }
        });
        field.setCursorListener(this::scrollToCursor);
    }

    String value() {
        return field.value();
    }

    /** Sets the text without telling the listener, e.g. when the form is cleared. */
    void reset(String value) {
        muted = true;
        field.setValue(value);
        muted = false;
        scroll = 0;
    }

    boolean focused() {
        return focused;
    }

    void focus(boolean focused) {
        this.focused = focused;
        frame = 0;
    }

    boolean inside(double mouseX, double mouseY) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    void tick() {
        frame++;
    }

    private int innerHeight() {
        return field.getLineCount() * LINE;
    }

    private double maxScroll() {
        return Math.max(0, innerHeight() - (height - 2 * PAD));
    }

    private void setScroll(double value) {
        scroll = Mth.clamp(value, 0, maxScroll());
    }

    private void scrollToCursor() {
        int top = field.getLineAtCursor() * LINE;
        if (top < scroll) {
            setScroll(top);
        } else if (top + LINE > scroll + height - 2 * PAD) {
            setScroll(top + LINE - (height - 2 * PAD));
        }
    }

    void render(GuiGraphics graphics, int mouseX, int mouseY) {
        boolean hovered = inside(mouseX, mouseY);
        graphics.fill(x, y, x + width, y + height, hovered && !focused ? DataPadTheme.HOVER : DataPadTheme.SLOT);
        graphics.fill(x, y + height - 1, x + width, y + height, focused ? DataPadTheme.ACCENT : DataPadTheme.RULE);

        int textX = x + PAD;
        int top = y + PAD;
        graphics.enableScissor(x + 1, y + 1, x + width - 1, y + height - 1);
        String text = field.value();
        if (text.isEmpty() && !focused) {
            graphics.drawWordWrap(font, placeholder.get(), textX, top, width - 2 * PAD - 4, DataPadTheme.DIM);
        } else {
            int cursor = field.cursor();
            boolean showCursor = focused && frame / 6 % 2 == 0;
            PadTextField.Line selected = field.selection();
            int lineY = top - (int) scroll;
            // Where a word is broken, the cursor at a line's end is also at the next one's start: drawn there.
            int cursorX = -1, cursorY = 0;
            for (PadTextField.Line line : field.lines()) {
                if (showCursor && cursor >= line.begin() && cursor <= line.end()) {
                    cursorX = textX + font.width(text.substring(line.begin(), cursor));
                    cursorY = lineY;
                }
                if (lineY + LINE >= y && lineY <= y + height) {
                    String shown = text.substring(line.begin(), line.end());
                    if (selected != null && selected.begin() <= line.end() &&
                            selected.end() >= line.begin()) {
                        int from = Math.max(selected.begin(), line.begin()) - line.begin();
                        int to = Math.min(selected.end(), line.end()) - line.begin();
                        int startX = textX + font.width(shown.substring(0, from));
                        int endX = selected.end() > line.end() ? x + width - PAD :
                                textX + font.width(shown.substring(0, to));
                        graphics.fill(startX, lineY - 1, Math.max(endX, startX + 2), lineY + LINE - 1,
                                DataPadTheme.SELECTED_TEXT);
                    }
                    graphics.drawString(font, shown, textX, lineY, DataPadTheme.TEXT, false);
                }
                lineY += LINE;
            }
            if (cursorX >= 0) {
                graphics.fill(cursorX, cursorY - 1, cursorX + 1, cursorY + LINE - 1, DataPadTheme.BRIGHT);
            }
        }
        graphics.disableScissor();

        if (maxScroll() > 0) {
            DataPadTheme.scrollbar(graphics, x + width - 3, y + 1, height - 3, scroll, innerHeight() + 2 * PAD);
        }
        if (field.hasCharacterLimit() && text.length() >= field.characterLimit() * SHOW_COUNT) {
            String count = text.length() + "/" + field.characterLimit();
            graphics.drawString(font, count, x + width - 4 - font.width(count), y - 10,
                    text.length() >= field.characterLimit() ? DataPadTheme.WARNING : DataPadTheme.DIM, false);
        }
    }

    boolean mouseClicked(double mouseX, double mouseY) {
        if (!inside(mouseX, mouseY)) {
            return false;
        }
        field.setSelecting(Screen.hasShiftDown());
        seek(mouseX, mouseY);
        return true;
    }

    void mouseDragged(double mouseX, double mouseY) {
        field.setSelecting(true);
        seek(mouseX, mouseY);
        field.setSelecting(Screen.hasShiftDown());
    }

    boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (!inside(mouseX, mouseY) || maxScroll() <= 0) {
            return false;
        }
        setScroll(scroll - delta * LINE * 2);
        return true;
    }

    private void seek(double mouseX, double mouseY) {
        field.seekCursorToPoint(mouseX - x - PAD, mouseY - y - PAD + scroll);
    }

    boolean keyPressed(int key) {
        frame = 0;
        return field.keyPressed(key);
    }

    boolean charTyped(char character) {
        if (!SharedConstants.isAllowedChatCharacter(character)) {
            return false;
        }
        frame = 0;
        field.insertText(Character.toString(character));
        return true;
    }
}
