package io.pengudev.opencomputers.gametest;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.driver.Item;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.server.driver.item.DriverRedstoneCard;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Reading an item's component data must not change the stack: an item with an (empty) tag no longer stacks or
 * matches recipes and recipe viewer entries with the same item without one.
 */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ItemDataTagGameTests {

    private ItemDataTagGameTests() {}

    @GameTest(template = "empty")
    public static void readingDataLeavesAStackWithoutDataUnchanged(GameTestHelper helper) {
        ItemStack stack = new ItemStack(OCItems.REDSTONE_CARD_0.get());
        CompoundTag data = DriverRedstoneCard.INSTANCE.dataTag(stack);

        helper.assertTrue(data.isEmpty(), "no data yet: an empty compound");
        helper.assertTrue(stack.getTag() == null, "reading doesn't give the stack a tag");
        helper.assertTrue(ItemStack.isSameItemSameTags(stack, new ItemStack(OCItems.REDSTONE_CARD_0.get())),
                "still matches a fresh stack of the same item");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void creatingDataAttachesItAndReadingThenSeesIt(GameTestHelper helper) {
        ItemStack stack = new ItemStack(OCItems.REDSTONE_CARD_0.get());
        DriverRedstoneCard.INSTANCE.getOrCreateDataTag(stack).putString("key", "value");

        helper.assertTrue(stack.getTagElement(Item.DATA_TAG) != null, "the data is stored under oc:data");
        helper.assertTrue("value".equals(DriverRedstoneCard.INSTANCE.dataTag(stack).getString("key")),
                "reading returns what was written");
        helper.assertTrue(DriverRedstoneCard.INSTANCE.dataTag(stack) == DriverRedstoneCard.INSTANCE
                .getOrCreateDataTag(stack), "once it exists, both return the stack's own compound");
        helper.succeed();
    }
}
