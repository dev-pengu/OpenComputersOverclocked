package io.pengudev.opencomputers.gametest;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.item.HoverBootsItem;
import io.pengudev.opencomputers.common.registry.OCItems;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Hover boots on powder snow. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HoverBootsGameTests {

    private HoverBootsGameTests() {}

    private static boolean standsOn(GameTestHelper helper, BlockPos snow, Player player) {
        BlockPos absolute = helper.absolutePos(snow);
        player.setPos(absolute.getX() + 0.5, absolute.getY() + 1, absolute.getZ() + 0.5);
        return !helper.getLevel().getBlockState(absolute)
                .getCollisionShape(helper.getLevel(), absolute, CollisionContext.of(player)).isEmpty();
    }

    @GameTest(template = "empty")
    public static void chargedHoverBootsWalkOnPowderSnowAndKeepWarm(GameTestHelper helper) {
        BlockPos snow = new BlockPos(1, 1, 1);
        helper.setBlock(snow, Blocks.POWDER_SNOW);
        Player player = helper.makeMockSurvivalPlayer();
        helper.assertTrue(!standsOn(helper, snow, player), "sinks without boots");
        helper.assertTrue(player.canFreeze(), "freezes without boots");

        ItemStack boots = new ItemStack(OCItems.HOVER_BOOTS.get());
        player.setItemSlot(EquipmentSlot.FEET, boots);
        helper.assertTrue(!standsOn(helper, snow, player), "empty boots sink");
        helper.assertTrue(player.canFreeze(), "empty boots don't keep warm");

        HoverBootsItem.setCharge(player.getItemBySlot(EquipmentSlot.FEET), 100);
        helper.assertTrue(standsOn(helper, snow, player), "charged boots walk on it");
        helper.assertTrue(!player.canFreeze(), "charged boots keep warm");

        player.setShiftKeyDown(true);
        helper.assertTrue(!standsOn(helper, snow, player), "sneaking sinks in");
        helper.succeed();
    }
}
