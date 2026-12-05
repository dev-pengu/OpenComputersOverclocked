package io.pengudev.opencomputers.client.datapad.report;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.MultilineTextField;

import java.util.ArrayList;
import java.util.List;

/** Vanilla's multi-line text editing, with its lines and selection as plain indices for own drawing. */
final class PadTextField extends MultilineTextField {

    /** Where a shown line starts and ends in the text. */
    record Line(int begin, int end) {}

    PadTextField(Font font, int width) {
        super(font, width);
    }

    List<Line> lines() {
        List<Line> lines = new ArrayList<>(getLineCount());
        for (StringView view : iterateLines()) {
            lines.add(new Line(view.beginIndex(), view.endIndex()));
        }
        return lines;
    }

    /** The selection, or null if nothing is selected. */
    Line selection() {
        if (!hasSelection()) {
            return null;
        }
        StringView selected = getSelected();
        return new Line(selected.beginIndex(), selected.endIndex());
    }
}
