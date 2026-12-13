package io.pengudev.opencomputers.gametest;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.common.registry.OCDisassemblerTemplates;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.common.template.DisassemblerTemplate;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Map;

/** Disassembler template selection: priority ordering and the built-in templates. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DisassemblerTemplateGameTests {

    private DisassemblerTemplateGameTests() {}

    private static DisassemblerTemplate matchingAll(int priority) {
        return new DisassemblerTemplate(priority, stack -> true,
                (stack, ingredients) -> DisassemblerTemplate.Result.of(List.of()));
    }

    @GameTest(template = "empty")
    public static void higherPriorityWinsRegardlessOfKey(GameTestHelper helper) {
        DisassemblerTemplate low = matchingAll(DisassemblerTemplate.DEFAULT_PRIORITY);
        DisassemblerTemplate high = matchingAll(10);
        List<DisassemblerTemplate> ordered = OCDisassemblerTemplates.byPriority(Map.of(
                Constants.resource("a"), low,
                Constants.resource("z"), high).entrySet());
        helper.assertTrue(OCDisassemblerTemplates.select(ordered, new ItemStack(Items.STONE)).orElse(null) == high,
                "higher priority template is selected");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void equalPrioritiesBreakTiesByKey(GameTestHelper helper) {
        DisassemblerTemplate first = matchingAll(DisassemblerTemplate.DEFAULT_PRIORITY);
        DisassemblerTemplate second = matchingAll(DisassemblerTemplate.DEFAULT_PRIORITY);
        List<DisassemblerTemplate> ordered = OCDisassemblerTemplates.byPriority(Map.of(
                ResourceLocation.fromNamespaceAndPath("b", "x"), second,
                ResourceLocation.fromNamespaceAndPath("a", "x"), first).entrySet());
        // Identity, not equals: records compare by components, and these share the same non-capturing lambdas.
        helper.assertTrue(ordered.size() == 2 && ordered.get(0) == first && ordered.get(1) == second,
                "ties ordered by ascending key");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void builtInTemplatesMatchTheirItems(GameTestHelper helper) {
        helper.assertTrue(OCDisassemblerTemplates.get(new ItemStack(OCBlocks.ROBOT.asItem())).orElse(null) ==
                OCDisassemblerTemplates.ROBOT, "robot template");
        helper.assertTrue(OCDisassemblerTemplates.get(new ItemStack(OCItems.SERVER_2.asItem())).orElse(null) ==
                OCDisassemblerTemplates.SERVER, "server template");
        helper.assertTrue(OCDisassemblerTemplates.get(new ItemStack(Items.DIRT)).isEmpty(), "no template for dirt");
        helper.succeed();
    }
}
