package io.pengudev.opencomputers.gametest;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.blockentity.CaseBlockEntity;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.server.driver.item.DriverRedstoneCard;
import io.pengudev.opencomputers.util.ItemStacks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * The item list helpers machines use every tick, e.g. to check for a redstone card. Game tests rather than unit
 * tests, since item stacks need the game's registries.
 */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ItemStacksGameTests {

    private ItemStacksGameTests() {}

    private static List<ItemStack> list(Iterable<ItemStack> stacks) {
        List<ItemStack> result = new ArrayList<>();
        stacks.forEach(result::add);
        return result;
    }

    @GameTest(template = "empty")
    public static void copyNonEmptySkipsEmptySlotsAndKeepsTheStacks(GameTestHelper helper) {
        ItemStack stone = new ItemStack(Items.STONE);
        ItemStack dirt = new ItemStack(Items.DIRT);
        NonNullList<ItemStack> slots = NonNullList.withSize(6, ItemStack.EMPTY);
        helper.assertTrue(ItemStacks.copyNonEmpty(slots).isEmpty(), "only empty slots: nothing");

        slots.set(1, stone);
        slots.set(4, dirt);
        List<ItemStack> copy = ItemStacks.copyNonEmpty(slots);

        helper.assertTrue(copy.size() == 2 && copy.get(0) == stone && copy.get(1) == dirt,
                "the stacks, in order, without empties, and the same stacks rather than copies of them");
        slots.set(1, ItemStack.EMPTY);
        slots.set(2, new ItemStack(Items.GRAVEL));
        helper.assertTrue(copy.size() == 2 && copy.get(0) == stone, "later changes to the inventory don't show");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void anyWorksWithFindsARedstoneCardInAnySlot(GameTestHelper helper) {
        NonNullList<ItemStack> slots = NonNullList.withSize(4, ItemStack.EMPTY);
        slots.set(0, new ItemStack(Items.REDSTONE));
        helper.assertTrue(!ItemStacks.anyWorksWith(slots, DriverRedstoneCard.INSTANCE), "redstone dust isn't a card");

        slots.set(3, new ItemStack(OCItems.REDSTONE_CARD_0.get()));

        helper.assertTrue(ItemStacks.anyWorksWith(slots, DriverRedstoneCard.INSTANCE),
                "finds the card in the last slot");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void caseReportsOnlyItsInstalledParts(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, OCBlocks.CASE_0.get());
        CaseBlockEntity computer = (CaseBlockEntity) helper.getBlockEntity(pos);
        helper.assertTrue(!computer.internalComponents().iterator().hasNext(), "a new case has no parts");

        ItemStack card = new ItemStack(OCItems.REDSTONE_CARD_0.get());
        computer.setItem(1, card);

        List<ItemStack> parts = list(computer.internalComponents());
        computer.setItem(1, ItemStack.EMPTY);
        helper.assertTrue(parts.size() == 1 && parts.get(0) == card,
                "the case reports the card, not its empty slots, and the list stays as it was");
        helper.succeed();
    }
}
