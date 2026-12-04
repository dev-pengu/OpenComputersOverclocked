package io.pengudev.opencomputers.client.datapad;

import io.pengudev.opencomputers.common.manual.ManualMarkup;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewers;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.common.crafting.IShapedRecipe;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** The pieces guide pages are made of, laid out for a width, drawn at a position. */
final class GuideBlocks {

    static final int LINE = 10;
    static final int SLOT = 18;

    private GuideBlocks() {}

    interface Block {

        int height();

        void render(GuiGraphics graphics, int x, int y, int mouseX, int mouseY);

        /** Handles a click at the mouse position, the block being at x, y; returns whether it did anything. */
        default boolean click(int x, int y, double mouseX, double mouseY) {
            return false;
        }
    }

    static boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
    }

    // ----------------------------------------------------------------------- //

    /** Wrapped text with markup: links can be hovered and clicked. */
    static final class Text implements Block {

        private record Line(FormattedCharSequence text, int x, int y) {}

        private final GuideContext context;
        private final List<Line> lines = new ArrayList<>();
        private final List<int[]> bullets = new ArrayList<>();
        private final int height;

        Text(GuideContext context, String markup, int width) {
            this.context = context;
            Font font = context.font();
            int y = 0;
            for (ManualMarkup.Paragraph paragraph : ManualMarkup.parse(markup, DataPadTheme.PALETTE).paragraphs()) {
                if (paragraph.spaced()) {
                    y += LINE / 2;
                }
                int indent = paragraph.indent() * 10;
                if (paragraph.bullet()) {
                    bullets.add(new int[] { indent - 7, y });
                }
                for (FormattedCharSequence line : font.split(paragraph.text(), Math.max(20, width - indent))) {
                    lines.add(new Line(line, indent, y));
                    y += LINE;
                }
            }
            this.height = y;
        }

        @Override
        public int height() {
            return height;
        }

        @Override
        public void render(GuiGraphics graphics, int x, int y, int mouseX, int mouseY) {
            Font font = context.font();
            for (int[] bullet : bullets) {
                graphics.fill(x + bullet[0] + 1, y + bullet[1] + 3, x + bullet[0] + 3, y + bullet[1] + 5,
                        DataPadTheme.ACCENT);
            }
            for (Line line : lines) {
                graphics.drawString(font, line.text(), x + line.x(), y + line.y(), DataPadTheme.TEXT, false);
            }
            Style style = styleAt(x, y, mouseX, mouseY);
            if (style != null && style.getClickEvent() != null) {
                ClickEvent event = style.getClickEvent();
                if (event.getAction() == ClickEvent.Action.OPEN_URL) {
                    context.tooltip(List.of(Component.literal(event.getValue())));
                } else {
                    String target = event.getValue();
                    if (target.startsWith(DataPadScreen.API)) {
                        String id = target.substring(DataPadScreen.API.length());
                        int hash = id.indexOf('#');
                        context.tooltip(List.of(Component.literal("component." +
                                (hash < 0 ? id : id.substring(0, hash) + "." + id.substring(hash + 1)))));
                        return;
                    }
                    int hash = target.indexOf('#');
                    context.book().entry(hash < 0 ? target : target.substring(0, hash)).ifPresent(
                            entry -> context.tooltip(List.of(Component.literal(context.book().name(entry)))));
                }
            }
        }

        @Override
        public boolean click(int x, int y, double mouseX, double mouseY) {
            Style style = styleAt(x, y, mouseX, mouseY);
            ClickEvent event = style == null ? null : style.getClickEvent();
            if (event == null) {
                return false;
            }
            if (event.getAction() == ClickEvent.Action.OPEN_URL) {
                context.openUrl(event.getValue());
            } else {
                context.openEntry(event.getValue());
            }
            return true;
        }

        private @Nullable Style styleAt(int x, int y, double mouseX, double mouseY) {
            for (Line line : lines) {
                if (mouseY >= y + line.y() && mouseY < y + line.y() + LINE - 1) {
                    int offset = (int) mouseX - x - line.x();
                    return offset < 0 ? null :
                            context.font().getSplitter().componentStyleAtWidth(line.text(), offset);
                }
            }
            return null;
        }
    }

    /** A heading above a section. */
    record Heading(GuideContext context, Component text, int color) implements Block {

        @Override
        public int height() {
            return LINE + 2;
        }

        @Override
        public void render(GuiGraphics graphics, int x, int y, int mouseX, int mouseY) {
            graphics.drawString(context.font(), text, x, y + 1, color, false);
        }
    }

    /** The entry's title, with its icon, over a rule. */
    record Title(GuideContext context, ItemStack icon, Component text, int width) implements Block {

        @Override
        public int height() {
            return 24;
        }

        @Override
        public void render(GuiGraphics graphics, int x, int y, int mouseX, int mouseY) {
            int textX = x;
            if (!icon.isEmpty()) {
                graphics.renderItem(icon, x, y + 1);
                textX += 22;
            }
            graphics.drawString(context.font(), text, textX, y + 5, DataPadTheme.ACCENT, false);
            graphics.fill(x, y + 19, x + width, y + 20, DataPadTheme.RULE);
        }
    }

    /**
     * An item, large and framed, with its name next to it. Blocks and other items with 3D models turn slowly, and
     * can be turned by dragging them.
     */
    static final class Spotlight implements Block {

        private static final int BOX = 36;
        private static final int BOX_3D = 52;
        private static final float SCALE_3D = 30;
        /** Degrees a second. */
        private static final float SPEED = 30;

        private final GuideContext context;
        private final ItemStack item;
        private final Component title;
        private final boolean turning;
        private float yaw = 45;
        private long last = -1;
        private boolean dragging;

        Spotlight(GuideContext context, ItemStack item, Component title) {
            this.context = context;
            this.item = item;
            this.title = title;
            this.turning = Minecraft.getInstance().getItemRenderer().getModel(item, null, null, 0).isGui3d();
        }

        private int box() {
            return turning ? BOX_3D : BOX;
        }

        @Override
        public int height() {
            return box() + 4;
        }

        @Override
        public void render(GuiGraphics graphics, int x, int y, int mouseX, int mouseY) {
            int box = box();
            boolean hovered = inside(mouseX, mouseY, x, y, box, box);
            graphics.fill(x, y, x + box, y + box, DataPadTheme.SLOT);
            DataPadTheme.frame(graphics, x, y, box, box, hovered && turning || dragging ? DataPadTheme.ACCENT :
                    DataPadTheme.RULE);
            if (turning) {
                long now = Util.getMillis();
                if (last >= 0 && !dragging) {
                    yaw = (yaw + (now - last) * SPEED / 1000) % 360;
                }
                last = now;
                renderTurned(graphics, item, x + box / 2f, y + box / 2f, SCALE_3D, yaw);
            } else {
                graphics.pose().pushPose();
                graphics.pose().translate(x + 2, y + 2, 0);
                graphics.pose().scale(2, 2, 1);
                graphics.renderItem(item, 0, 0);
                graphics.pose().popPose();
            }
            graphics.drawString(context.font(), title, x + box + 8, y + (box - 8) / 2, DataPadTheme.BRIGHT, false);
            if (hovered && !dragging) {
                context.tooltip(item);
            }
        }

        @Override
        public boolean click(int x, int y, double mouseX, double mouseY) {
            if (!turning || !inside(mouseX, mouseY, x, y, box(), box())) {
                return false;
            }
            dragging = true;
            context.drag(dx -> yaw = (float) ((yaw + dx * 2) % 360), () -> dragging = false);
            return true;
        }

        /** Draws the item's model centered on x, y, tilted to show its top and turned by yaw. */
        private static void renderTurned(GuiGraphics graphics, ItemStack stack, float x, float y, float scale,
                                         float yaw) {
            Minecraft minecraft = Minecraft.getInstance();
            BakedModel model = minecraft.getItemRenderer().getModel(stack, minecraft.level, null, 0);
            PoseStack pose = graphics.pose();
            pose.pushPose();
            pose.translate(x, y, 150);
            pose.scale(scale, -scale, scale);
            pose.mulPose(Axis.XP.rotationDegrees(30));
            pose.mulPose(Axis.YP.rotationDegrees(yaw));
            Lighting.setupFor3DItems();
            minecraft.getItemRenderer().render(stack, ItemDisplayContext.NONE, false, pose, graphics.bufferSource(),
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, model);
            graphics.flush();
            pose.popPose();
        }
    }

    /** Tabs, e.g. an item's tiers; choosing one lays the page out again. */
    static final class Tabs implements Block {

        private static final int HEIGHT = 14;

        private final GuideContext context;
        private final List<String> labels;
        private final int chosen;
        private final java.util.function.IntConsumer choose;

        Tabs(GuideContext context, List<String> labels, int chosen, java.util.function.IntConsumer choose) {
            this.context = context;
            this.labels = labels;
            this.chosen = chosen;
            this.choose = choose;
        }

        @Override
        public int height() {
            return HEIGHT + 4;
        }

        private int tabWidth(int index) {
            return context.font().width(labels.get(index)) + 12;
        }

        @Override
        public void render(GuiGraphics graphics, int x, int y, int mouseX, int mouseY) {
            int tx = x;
            for (int i = 0; i < labels.size(); i++) {
                int width = tabWidth(i);
                boolean active = i == chosen;
                boolean hovered = !active && inside(mouseX, mouseY, tx, y, width, HEIGHT);
                graphics.fill(tx, y, tx + width, y + HEIGHT, active ? DataPadTheme.SELECTED : hovered ?
                        DataPadTheme.HOVER : DataPadTheme.SLOT);
                DataPadTheme.frame(graphics, tx, y, width, HEIGHT, active ? DataPadTheme.ACCENT : hovered ?
                        DataPadTheme.RULE : DataPadTheme.FAINT);
                graphics.drawString(context.font(), labels.get(i), tx + 6, y + 3, active ? DataPadTheme.ACCENT :
                        hovered ? DataPadTheme.BRIGHT : DataPadTheme.DIM, false);
                tx += width + 2;
            }
        }

        @Override
        public boolean click(int x, int y, double mouseX, double mouseY) {
            int tx = x;
            for (int i = 0; i < labels.size(); i++) {
                int width = tabWidth(i);
                if (inside(mouseX, mouseY, tx, y, width, HEIGHT)) {
                    if (i != chosen) {
                        choose.accept(i);
                    }
                    return true;
                }
                tx += width + 2;
            }
            return false;
        }
    }

    /** A wrapping row of items, each leading to its own page. */
    static final class Items implements Block {

        private final GuideContext context;
        private final List<ItemStack> items;
        private final int perRow;

        Items(GuideContext context, List<ItemStack> items, int width) {
            this.context = context;
            this.items = items;
            this.perRow = Math.max(1, (width + 2) / (SLOT + 2));
        }

        @Override
        public int height() {
            return (items.size() + perRow - 1) / perRow * (SLOT + 2);
        }

        @Override
        public void render(GuiGraphics graphics, int x, int y, int mouseX, int mouseY) {
            for (int i = 0; i < items.size(); i++) {
                slot(context, graphics, items.get(i), x + i % perRow * (SLOT + 2), y + i / perRow * (SLOT + 2),
                        mouseX, mouseY);
            }
        }

        @Override
        public boolean click(int x, int y, double mouseX, double mouseY) {
            for (int i = 0; i < items.size(); i++) {
                if (inside(mouseX, mouseY, x + i % perRow * (SLOT + 2), y + i / perRow * (SLOT + 2), SLOT, SLOT)) {
                    return context.openItem(items.get(i));
                }
            }
            return false;
        }
    }

    /** A slot with an item, its tooltip on hover. */
    static void slot(GuideContext context, GuiGraphics graphics, ItemStack stack, int x, int y, int mouseX,
                     int mouseY) {
        graphics.fill(x, y, x + SLOT, y + SLOT, DataPadTheme.SLOT);
        DataPadTheme.frame(graphics, x, y, SLOT, SLOT, DataPadTheme.FAINT);
        if (!stack.isEmpty()) {
            graphics.renderItem(stack, x + 1, y + 1);
            graphics.renderItemDecorations(context.font(), stack, x + 1, y + 1);
            if (inside(mouseX, mouseY, x, y, SLOT, SLOT)) {
                graphics.fill(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, 0x3033FF66);
                context.tooltip(stack);
            }
        }
    }

    // ----------------------------------------------------------------------- //

    /**
     * Recipes, side by side when they fit: a crafting grid or a furnace's input, an arrow, the result. Ingredients
     * cycle through what they accept. Recipes the game doesn't have aren't shown, see {@link #of}.
     */
    static final class Recipes implements Block {

        private static final int CRAFTING_WIDTH = 3 * SLOT + 28 + SLOT;
        private static final int SMELTING_WIDTH = SLOT + 28 + SLOT;

        private final GuideContext context;
        private final List<Recipe<?>> recipes;
        private final boolean sideBySide;

        private Recipes(GuideContext context, List<Recipe<?>> recipes, int width) {
            this.context = context;
            this.recipes = recipes;
            this.sideBySide = recipes.size() < 2 ||
                    width >= recipes.stream().mapToInt(Recipes::width).sum() + 16;
        }

        /** The recipes the game has of those, or empty if it has none. */
        static Optional<Recipes> of(GuideContext context, int width, @Nullable ResourceLocation... ids) {
            var level = Minecraft.getInstance().level;
            if (level == null) {
                return Optional.empty();
            }
            List<Recipe<?>> recipes = new ArrayList<>();
            for (ResourceLocation id : ids) {
                if (id != null) {
                    level.getRecipeManager().byKey(id).ifPresent(recipes::add);
                }
            }
            return recipes.isEmpty() ? Optional.empty() : Optional.of(new Recipes(context, recipes, width));
        }

        private static int width(Recipe<?> recipe) {
            return recipe instanceof AbstractCookingRecipe ? SMELTING_WIDTH : CRAFTING_WIDTH;
        }

        private static int height(Recipe<?> recipe) {
            return recipe instanceof AbstractCookingRecipe ? SLOT : 3 * SLOT;
        }

        @Override
        public int height() {
            if (sideBySide) {
                return recipes.stream().mapToInt(Recipes::height).max().orElse(0) + 2;
            }
            return recipes.stream().mapToInt(recipe -> height(recipe) + 6).sum();
        }

        @Override
        public void render(GuiGraphics graphics, int x, int y, int mouseX, int mouseY) {
            forEachSlot(x, y, (stack, sx, sy) -> {
                slot(context, graphics, stack, sx, sy, mouseX, mouseY);
                return false;
            }, (ax, ay, result) -> {
                boolean hovered = overArrow(ax, ay, mouseX, mouseY);
                arrow(graphics, ax, ay, hovered ? DataPadTheme.ACCENT : DataPadTheme.DIM);
                if (hovered) {
                    context.tooltip(List.of(DataPadText.SHOW_RECIPES.text()));
                }
                return false;
            });
        }

        @Override
        public boolean click(int x, int y, double mouseX, double mouseY) {
            return forEachSlot(x, y, (stack, sx, sy) -> !stack.isEmpty() &&
                    inside(mouseX, mouseY, sx, sy, SLOT, SLOT) && context.openItem(stack),
                    (ax, ay, result) -> overArrow(ax, ay, mouseX, mouseY) && RecipeViewers.showRecipes(result));
        }

        /** Whether the mouse is on the arrow, which shows the result's recipes in the recipe viewer, if any. */
        private static boolean overArrow(int x, int y, double mouseX, double mouseY) {
            return RecipeViewers.available() && inside(mouseX, mouseY, x - 3, y - 6, 18, 13);
        }

        private interface SlotVisitor {

            /** Returns true to stop. */
            boolean visit(ItemStack stack, int x, int y);
        }

        private interface ArrowVisitor {

            /** Returns true to stop. */
            boolean visit(int x, int y, ItemStack result);
        }

        private boolean forEachSlot(int x, int y, SlotVisitor slots, ArrowVisitor arrows) {
            var level = Minecraft.getInstance().level;
            if (level == null) {
                return false;
            }
            long cycle = Util.getMillis() / 1000;
            int rx = x, ry = y;
            for (Recipe<?> recipe : recipes) {
                List<Ingredient> ingredients = recipe.getIngredients();
                boolean cooking = recipe instanceof AbstractCookingRecipe;
                int gridWidth = cooking ? 1 : recipe instanceof IShapedRecipe<?> shaped ? shaped.getRecipeWidth() : 3;
                int slotsY = cooking ? ry : ry;
                for (int i = 0; i < (cooking ? 1 : 9); i++) {
                    int column = i % 3, row = i / 3;
                    Ingredient ingredient = Ingredient.EMPTY;
                    if (cooking) {
                        ingredient = ingredients.isEmpty() ? Ingredient.EMPTY : ingredients.get(0);
                    } else if (column < gridWidth) {
                        int index = row * gridWidth + column;
                        ingredient = index < ingredients.size() ? ingredients.get(index) : Ingredient.EMPTY;
                    }
                    if (slots.visit(pick(ingredient, cycle + i), rx + column * SLOT, slotsY + row * SLOT)) {
                        return true;
                    }
                }
                int gridSpan = cooking ? SLOT : 3 * SLOT;
                int middle = ry + height(recipe) / 2;
                ItemStack result = recipe.getResultItem(level.registryAccess());
                if (arrows.visit(rx + gridSpan + 6, middle, result) ||
                        slots.visit(result, rx + gridSpan + 28 - 4, middle - SLOT / 2)) {
                    return true;
                }
                if (sideBySide) {
                    rx += width(recipe) + 16;
                } else {
                    ry += height(recipe) + 6;
                }
            }
            return false;
        }

        private static ItemStack pick(Ingredient ingredient, long cycle) {
            ItemStack[] stacks = ingredient.getItems();
            return stacks.length == 0 ? ItemStack.EMPTY : stacks[(int) (cycle % stacks.length)];
        }

        private static void arrow(GuiGraphics graphics, int x, int y, int color) {
            graphics.fill(x, y, x + 11, y + 1, color);
            for (int i = 1; i <= 3; i++) {
                graphics.fill(x + 11 - i, y - i, x + 12 - i, y + 1 + i, color);
            }
        }
    }

    /** Images, framed, cycling every two seconds; the top left 200x200 of 256x256 textures. */
    record Image(List<ResourceLocation> images, boolean border, int size) implements Block {

        static Image of(List<ResourceLocation> images, boolean border, int width) {
            return new Image(images, border, Math.min(200, width - 2));
        }

        @Override
        public int height() {
            return size + 2;
        }

        @Override
        public void render(GuiGraphics graphics, int x, int y, int mouseX, int mouseY) {
            ResourceLocation image = images.get((int) (Util.getMillis() / 2000 % images.size()));
            graphics.blit(image, x + 1, y + 1, size, size, 0, 0, 200, 200, 256, 256);
            if (border) {
                DataPadTheme.frame(graphics, x, y, size + 2, size + 2, DataPadTheme.RULE);
            }
        }
    }

    /** A button. */
    record Button(GuideContext context, Component text, Runnable action) implements Block {

        @Override
        public int height() {
            return 16;
        }

        private int width() {
            return context.font().width(text) + 12;
        }

        @Override
        public void render(GuiGraphics graphics, int x, int y, int mouseX, int mouseY) {
            boolean hovered = inside(mouseX, mouseY, x, y, width(), 14);
            graphics.fill(x, y, x + width(), y + 14, hovered ? DataPadTheme.SELECTED : DataPadTheme.HOVER);
            DataPadTheme.frame(graphics, x, y, width(), 14, hovered ? DataPadTheme.ACCENT : DataPadTheme.RULE);
            graphics.drawString(context.font(), text, x + 6, y + 3, hovered ? DataPadTheme.BRIGHT :
                    DataPadTheme.TEXT, false);
        }

        @Override
        public boolean click(int x, int y, double mouseX, double mouseY) {
            if (inside(mouseX, mouseY, x, y, width(), 14)) {
                action.run();
                return true;
            }
            return false;
        }
    }

    /** Wrapping chips, an icon and a label each, e.g. related entries. */
    static final class Chips implements Block {

        record Chip(ItemStack icon, String label, Runnable action) {}

        private record Placed(Chip chip, int x, int y, int width) {}

        private static final int HEIGHT = 20;

        private final GuideContext context;
        private final List<Placed> placed = new ArrayList<>();
        private final int height;

        Chips(GuideContext context, List<Chip> chips, int width) {
            this.context = context;
            int cx = 0, cy = 0;
            for (Chip chip : chips) {
                int chipWidth = Math.min(width, 26 + context.font().width(chip.label()));
                if (cx > 0 && cx + chipWidth > width) {
                    cx = 0;
                    cy += HEIGHT + 2;
                }
                placed.add(new Placed(chip, cx, cy, chipWidth));
                cx += chipWidth + 4;
            }
            this.height = chips.isEmpty() ? 0 : cy + HEIGHT;
        }

        @Override
        public int height() {
            return height;
        }

        @Override
        public void render(GuiGraphics graphics, int x, int y, int mouseX, int mouseY) {
            Font font = context.font();
            for (Placed chip : placed) {
                int cx = x + chip.x(), cy = y + chip.y();
                boolean hovered = inside(mouseX, mouseY, cx, cy, chip.width(), HEIGHT);
                graphics.fill(cx, cy, cx + chip.width(), cy + HEIGHT, hovered ? DataPadTheme.SELECTED :
                        DataPadTheme.HOVER);
                DataPadTheme.frame(graphics, cx, cy, chip.width(), HEIGHT, hovered ? DataPadTheme.ACCENT :
                        DataPadTheme.FAINT);
                graphics.renderItem(chip.chip().icon(), cx + 2, cy + 2);
                String label = font.plainSubstrByWidth(chip.chip().label(), chip.width() - 26);
                graphics.drawString(font, label, cx + 21, cy + 6, hovered ? DataPadTheme.BRIGHT : DataPadTheme.TEXT,
                        false);
            }
        }

        @Override
        public boolean click(int x, int y, double mouseX, double mouseY) {
            for (Placed chip : placed) {
                if (inside(mouseX, mouseY, x + chip.x(), y + chip.y(), chip.width(), HEIGHT)) {
                    chip.chip().action().run();
                    return true;
                }
            }
            return false;
        }
    }

    /** Space between sections. */
    record Gap(int height) implements Block {

        @Override
        public void render(GuiGraphics graphics, int x, int y, int mouseX, int mouseY) {}
    }
}
