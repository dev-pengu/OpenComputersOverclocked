package io.pengudev.opencomputers.integration.appeng;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.blockentity.CableBlockEntity;
import io.pengudev.opencomputers.common.facade.Facades;
import io.pengudev.opencomputers.common.item.FacadeItem;
import io.pengudev.opencomputers.common.recipe.FacadeRecipe;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.gametest.FacadeGameTests;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import appeng.core.definitions.AEItems;

import java.util.List;

/** AE2's facades on cables, replacing ours (the default) or alongside them. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AppEngFacadeGameTests {

    private AppEngFacadeGameTests() {}

    private static ItemStack ae2Facade(Block block) {
        return AEItems.FACADE.asItem().createFacadeForItemUnchecked(new ItemStack(block));
    }

    private static boolean isAE2Facade(ItemStack stack, Block block) {
        return stack.is(AEItems.FACADE.asItem()) &&
                AEItems.FACADE.asItem().getTextureBlockState(stack) == block.defaultBlockState();
    }

    private static PlayerInteractEvent.RightClickBlock click(FakePlayer player, BlockPos pos, Direction side,
                                                             ItemStack held) {
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        return ForgeHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND, pos,
                new BlockHitResult(Vec3.atCenterOf(pos).relative(side, 0.5), side, pos, false));
    }

    private static List<ItemStack> breakAndCollect(GameTestHelper helper, BlockPos pos) {
        helper.getLevel().destroyBlock(pos, true);
        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2));
        drops.forEach(ItemEntity::discard);
        return drops.stream().map(ItemEntity::getItem).toList();
    }

    @GameTest(template = "empty")
    public static void ae2FacadesGoOnCables(GameTestHelper helper) {
        BlockPos relative = new BlockPos(1, 1, 1);
        helper.setBlock(relative, OCBlocks.CABLE.get());
        BlockPos pos = helper.absolutePos(relative);
        CableBlockEntity cable = (CableBlockEntity) helper.getBlockEntity(relative);
        FakePlayer player = FakePlayerFactory.getMinecraft(helper.getLevel());
        player.getInventory().clearContent();
        player.setShiftKeyDown(false);

        ItemStack stone = ae2Facade(Blocks.STONE).copyWithCount(2);
        helper.assertTrue(click(player, pos, Direction.UP, stone).isCanceled(), "AE2 facade not placed");
        helper.assertTrue(stone.getCount() == 1, "not used up");
        helper.assertTrue(cable.facades().get(Direction.UP) == Blocks.STONE.defaultBlockState() &&
                cable.facades().isAE2(Direction.UP), "no AE2 facade on top");
        helper.assertTrue(!click(player, pos, Direction.UP, ae2Facade(Blocks.GLASS)).isCanceled(),
                "placed over a facade");
        // AE2 allows whitelisted non-full blocks; cables don't.
        helper.assertTrue(!click(player, pos, Direction.NORTH, ae2Facade(Blocks.OAK_SLAB)).isCanceled(),
                "slab facade placed");
        helper.assertTrue(cable.facades().get(Direction.NORTH) == null, "slab facade on north");

        // Taken off with a wrench, it's an AE2 facade again.
        player.setShiftKeyDown(true);
        click(player, pos, Direction.UP, new ItemStack(OCItems.WRENCH.get()));
        player.setShiftKeyDown(false);
        helper.assertTrue(cable.facades().get(Direction.UP) == null, "facade still on top");
        helper.assertTrue(isAE2Facade(player.getInventory().getItem(player.getInventory().findSlotMatchingItem(
                ae2Facade(Blocks.STONE))), Blocks.STONE), "AE2 facade not returned");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ae2FacadesReplaceOurs(GameTestHelper helper) {
        helper.assertTrue(Facades.ae2Replaces(), "AE2 facades don't replace ours by default");
        FacadeRecipe recipe = new FacadeRecipe(Constants.resource("facade"), CraftingBookCategory.MISC);
        ItemStack nugget = new ItemStack(Items.IRON_NUGGET);
        helper.assertTrue(!recipe.matches(FacadeGameTests.grid(ItemStack.EMPTY, nugget, ItemStack.EMPTY, nugget,
                new ItemStack(Items.STONE), nugget, ItemStack.EMPTY, nugget, ItemStack.EMPTY), helper.getLevel()),
                "our recipe still crafts");
        helper.assertTrue(recipe.examples(helper.getLevel().registryAccess()).isEmpty(), "recipe examples shown");
        helper.assertTrue(((FacadeItem) OCItems.FACADE.get()).creativeTabStacks().isEmpty(), "facades tab shown");

        // Even our facades (e.g. from before) come off as AE2's.
        BlockPos relative = new BlockPos(1, 1, 1);
        helper.setBlock(relative, OCBlocks.CABLE.get());
        ((CableBlockEntity) helper.getBlockEntity(relative)).setFacade(Direction.UP, Blocks.STONE.defaultBlockState());
        List<ItemStack> drops = breakAndCollect(helper, helper.absolutePos(relative));
        helper.assertTrue(drops.stream().anyMatch(s -> isAE2Facade(s, Blocks.STONE)) &&
                drops.stream().noneMatch(s -> s.is(OCItems.FACADE.get())), "dropped " + drops);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bothFacades(GameTestHelper helper) {
        FacadeGameTests.bothFacades(() -> {
            helper.assertTrue(!((FacadeItem) OCItems.FACADE.get()).creativeTabStacks().isEmpty(), "no facades tab");
            // Each facade comes off as what it was put on as.
            BlockPos relative = new BlockPos(1, 1, 1);
            helper.setBlock(relative, OCBlocks.CABLE.get());
            CableBlockEntity cable = (CableBlockEntity) helper.getBlockEntity(relative);
            cable.setFacade(Direction.UP, Blocks.STONE.defaultBlockState());
            cable.setFacade(Direction.DOWN, Blocks.GLASS.defaultBlockState(), true);
            List<ItemStack> drops = breakAndCollect(helper, helper.absolutePos(relative));
            helper.assertTrue(drops.stream().anyMatch(s -> FacadeItem.facade(s) == Blocks.STONE.defaultBlockState()) &&
                    drops.stream().anyMatch(s -> isAE2Facade(s, Blocks.GLASS)), "dropped " + drops);
        });
        helper.succeed();
    }
}
