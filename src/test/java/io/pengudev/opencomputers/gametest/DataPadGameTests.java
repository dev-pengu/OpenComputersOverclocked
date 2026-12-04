package io.pengudev.opencomputers.gametest;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.manual.ManualLocation;
import io.pengudev.opencomputers.api.manual.ManualPage;
import io.pengudev.opencomputers.common.manual.ManualAPIImpl;
import io.pengudev.opencomputers.common.manual.ManualBook;
import io.pengudev.opencomputers.common.manual.ManualEntry;
import io.pengudev.opencomputers.common.manual.ManualFlags;
import io.pengudev.opencomputers.common.recipe.RecipeSet;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.common.registry.OCManuals;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** The manual the Data Pad shows: built and checked, items lead to their pages, recipes it shows exist. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DataPadGameTests {

    private DataPadGameTests() {}

    @GameTest(template = "empty")
    public static void itemsAndBlocksLeadToTheirPages(GameTestHelper helper) {
        ManualAPIImpl manual = ManualAPIImpl.INSTANCE;
        equal(helper, manual.locate(new ItemStack(OCItems.DATA_PAD.get())),
                Optional.of(new ManualLocation("getting_started/data_pad")), "Data Pad's page");
        equal(helper, manual.locate(new ItemStack(OCBlocks.CASE_2.get())).map(ManualLocation::entry),
                Optional.of("computers/case"), "tier 3 case's page (a mapping)");
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, OCBlocks.CAPACITOR.get());
        equal(helper, manual.locate(helper.getLevel(), helper.absolutePos(pos)).map(ManualLocation::entry),
                Optional.of("power/capacitor"), "capacitor block's page");
        helper.assertTrue(manual.locate(new ItemStack(net.minecraft.world.item.Items.STONE)).isEmpty(),
                "stone has no page");
        helper.succeed();
    }

    private static void equal(GameTestHelper helper, Object actual, Object expected, String what) {
        helper.assertTrue(expected.equals(actual), what + ": expected " + expected + ", got " + actual);
    }

    /** Recipe pages showing for the server's recipe set show recipes the game has. */
    @GameTest(template = "empty")
    public static void shownRecipesExist(GameTestHelper helper) {
        ManualBook book = OCManuals.MANUAL.get();
        ManualFlags.setRecipeSet(RecipeSet.active());
        var recipes = helper.getLevel().getRecipeManager();
        List<String> missing = new ArrayList<>();
        for (ManualEntry entry : book.entries()) {
            if (!ManualFlags.test(entry.flag())) {
                continue;
            }
            for (ManualPage page : entry.pages()) {
                if (!ManualFlags.test(page.flag())) {
                    continue;
                }
                List<ResourceLocation> ids = new ArrayList<>();
                if (page instanceof ManualPage.Crafting crafting) {
                    ids.add(crafting.recipe());
                    ids.add(crafting.recipe2());
                } else if (page instanceof ManualPage.Smelting smelting) {
                    ids.add(smelting.recipe());
                    ids.add(smelting.recipe2());
                }
                ids.stream().filter(id -> id != null && recipes.byKey(id).isEmpty())
                        .forEach(id -> missing.add(entry.id() + ": " + id));
            }
        }
        helper.assertTrue(missing.isEmpty(), "Recipes the manual shows but the game doesn't have: " + missing);
        helper.succeed();
    }
}
