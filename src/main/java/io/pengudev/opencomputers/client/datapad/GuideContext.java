package io.pengudev.opencomputers.client.datapad;

import io.pengudev.opencomputers.common.manual.ManualBook;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** What a guide page's blocks need from the Data Pad: drawing text, following links, showing tooltips. */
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
}
