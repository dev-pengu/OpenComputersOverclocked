package io.pengudev.opencomputers.client.datapad;

import io.pengudev.opencomputers.common.manual.ManualBook;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.DoubleConsumer;

/**
 * What a guide page's blocks need from the Data Pad: drawing text, following links, showing tooltips, dragging, and
 * remembering the tabs chosen.
 */
interface GuideContext {

    Font font();

    ManualBook book();

    /** Opens an entry, {@code "<category>/<entry>"}, optionally with {@code "#<anchor>"}. */
    void openEntry(String target);

    /** Opens the page documenting the item, if there is one; returns whether there is. */
    boolean openItem(ItemStack stack);

    /** Shows the category's entries in the sidebar. */
    void openCategory(String category);

    void openUrl(String url);

    /** The item's tooltip, shown after everything is drawn. */
    void tooltip(ItemStack stack);

    void tooltip(List<Component> lines);

    /** Hands the mouse's horizontal movement to the handler until the button is released, then runs release. */
    void drag(DoubleConsumer handler, Runnable release);

    /** The tab chosen in an entry's tiers page, by the entry's id and the page's index. */
    int tier(String entry, int page);

    /** Chooses a tab of an entry's tiers page, laying the page out again. */
    void chooseTier(String entry, int page, int tier);
}
