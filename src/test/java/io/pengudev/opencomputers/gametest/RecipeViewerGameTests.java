package io.pengudev.opencomputers.gametest;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.facade.Facades;
import io.pengudev.opencomputers.common.item.FacadeItem;
import io.pengudev.opencomputers.common.recipe.ExampleRecipes;
import io.pengudev.opencomputers.common.recipe.FacadeRecipe;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ClientConfig;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewerContent;
import io.pengudev.opencomputers.integration.recipeviewer.RecipeViewerContent.ComponentDoc;

import net.minecraft.core.RegistryAccess;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/** What the recipe viewer integrations show: examples of the special recipes, component docs, hidden items. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RecipeViewerGameTests {

    private RecipeViewerGameTests() {}

    private static TransientCraftingContainer grid(List<Ingredient> ingredients) {
        AbstractContainerMenu menu = new AbstractContainerMenu(null, -1) {

            @Override
            public ItemStack quickMoveStack(Player player, int slot) {
                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player player) {
                return true;
            }
        };
        TransientCraftingContainer grid = new TransientCraftingContainer(menu, 3, 3);
        for (int i = 0; i < ingredients.size(); i++) {
            ItemStack[] items = ingredients.get(i).getItems();
            grid.setItem(i, items.length == 0 ? ItemStack.EMPTY : items[0].copy());
        }
        return grid;
    }

    private static ItemStack unnamed(ItemStack stack) {
        ItemStack copy = stack.copy();
        copy.resetHoverName();
        return copy;
    }

    /** Every example of a special recipe is one it crafts, with the result it shows. */
    @GameTest(template = "empty")
    public static void examplesCraft(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RegistryAccess access = level.registryAccess();
        List<String> problems = new ArrayList<>();
        int count = 0;
        for (CraftingRecipe recipe : level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            if (!(recipe instanceof ExampleRecipes provider)) {
                continue;
            }
            List<CraftingRecipe> examples = provider.examples(access);
            // The facade recipe is off (no examples) while AE2's facades replace ours.
            if (examples.isEmpty() && !(recipe instanceof FacadeRecipe && Facades.ae2Replaces())) {
                problems.add(recipe.getId() + ": no examples");
            }
            for (CraftingRecipe example : examples) {
                count++;
                TransientCraftingContainer grid = grid(example.getIngredients());
                ItemStack shown = example.getResultItem(access);
                if (!recipe.matches(grid, level)) {
                    problems.add(example.getId() + ": doesn't match");
                    continue;
                }
                ItemStack crafted = recipe.assemble(grid, access);
                // Linked cards get a random tunnel, robots a random name.
                boolean same = recipe.getId().getPath().equals("linked_card_pair") ?
                        ItemStack.isSameItem(crafted, shown) : ItemStack.isSameItemSameTags(unnamed(crafted),
                                unnamed(shown));
                if (!same || crafted.getCount() != shown.getCount()) {
                    problems.add(example.getId() + ": crafts " + crafted + crafted.getTag() + ", shows " + shown +
                            shown.getTag());
                }
            }
        }
        helper.assertTrue(problems.isEmpty(), String.join("; ", problems));
        helper.assertTrue(count == RecipeViewerContent.examples(level.getRecipeManager(), access).size(),
                "examples differ");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void componentDocs(GameTestHelper helper) {
        List<ComponentDoc> docs = RecipeViewerContent.componentDocs(helper.getLevel().registryAccess());
        for (ItemStack stack : List.of(new ItemStack(OCItems.INTERNET_CARD.get()),
                new ItemStack(OCItems.GRAPHICS_CARD_0.get()),
                new ItemStack(OCBlocks.CASE_0.get()), new ItemStack(OCBlocks.ROBOT.get()),
                new ItemStack(OCItems.DRONE.get()), new ItemStack(OCBlocks.HOLOGRAM_0.get()))) {
            ComponentDoc doc = docs.stream()
                    .filter(d -> d.items().stream().anyMatch(item -> item.is(stack.getItem())))
                    .findFirst().orElse(null);
            helper.assertTrue(doc != null && !doc.methods().isEmpty(), "no docs for " + stack);
        }
        ComponentDoc gpu = docs.stream()
                .filter(d -> d.items().stream().anyMatch(item -> item.is(OCItems.GRAPHICS_CARD_0.get())))
                .findFirst().orElseThrow();
        helper.assertTrue(gpu.items().stream().anyMatch(item -> item.is(OCItems.GRAPHICS_CARD_2.get())),
                "tiers not grouped");
        helper.assertTrue(gpu.methods().stream().anyMatch(m -> m.signature().startsWith("set(") &&
                !m.description().isEmpty()), "gpu.set not documented: " + gpu.methods());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hiddenItems(GameTestHelper helper) {
        List<ItemStack> hidden = RecipeViewerContent.hidden();
        for (ItemStack stack : List.of(new ItemStack(OCItems.DRONE.get()), new ItemStack(OCBlocks.ROBOT.get()),
                new ItemStack(OCItems.TABLET.get()), new ItemStack(OCItems.PRINT.get()))) {
            helper.assertTrue(hidden.stream().anyMatch(h -> ItemStack.isSameItemSameTags(h, stack)),
                    "not hidden: " + stack);
        }
        for (ItemStack stack : List.of(new ItemStack(OCItems.FLOPPY_DISK.get()), new ItemStack(OCItems.EEPROM.get()),
                new ItemStack(OCBlocks.CABLE.get()))) {
            helper.assertTrue(hidden.stream().noneMatch(h -> ItemStack.isSameItemSameTags(h, stack)),
                    "hidden: " + stack);
        }
        helper.succeed();
    }

    /** With condenseFacades, recipe viewers show only the stone facade; otherwise every one. */
    @GameTest(template = "empty")
    public static void condensedFacades(GameTestHelper helper) {
        ClientConfig config = ConfigModules.get(ClientConfig.class);
        boolean condense = config.condenseFacades;
        FacadeGameTests.bothFacades(() -> {
            try {
                config.condenseFacades = true;
                List<ItemStack> hidden = RecipeViewerContent.hidden();
                helper.assertTrue(isHidden(hidden, FacadeItem.stack(Blocks.GLASS)), "glass facade shown");
                helper.assertTrue(!isHidden(hidden, FacadeItem.stack(RecipeViewerContent.CONDENSED_FACADE)),
                        "condensed facade hidden");
                config.condenseFacades = false;
                helper.assertTrue(!isHidden(RecipeViewerContent.hidden(), FacadeItem.stack(Blocks.GLASS)),
                        "glass facade hidden without condensing");
            } finally {
                config.condenseFacades = condense;
            }
        });
        helper.succeed();
    }

    private static boolean isHidden(List<ItemStack> hidden, ItemStack stack) {
        return hidden.stream().anyMatch(h -> ItemStack.isSameItemSameTags(h, stack));
    }
}
