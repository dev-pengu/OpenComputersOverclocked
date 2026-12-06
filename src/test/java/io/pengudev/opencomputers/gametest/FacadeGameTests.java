package io.pengudev.opencomputers.gametest;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.block.CableBlock;
import io.pengudev.opencomputers.common.blockentity.CableBlockEntity;
import io.pengudev.opencomputers.common.facade.FacadeSet;
import io.pengudev.opencomputers.common.facade.Facades;
import io.pengudev.opencomputers.common.item.FacadeItem;
import io.pengudev.opencomputers.common.recipe.FacadeRecipe;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.IntegrationConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Facades on cables: which blocks, placing, wrench removal, connecting through, saving, drops and the recipe. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FacadeGameTests {

    private FacadeGameTests() {}

    /**
     * Runs the test with our facades alongside AE2's: with AE2 present they replace ours by default. Restores the
     * config after, so it must run synchronously (game tests run in parallel).
     */
    public static void bothFacades(Runnable test) {
        IntegrationConfig config = ConfigModules.get(IntegrationConfig.class);
        boolean useAE2Facades = config.useAE2Facades;
        config.useAE2Facades = false;
        try {
            test.run();
        } finally {
            config.useAE2Facades = useAE2Facades;
        }
    }

    private static FakePlayer player(GameTestHelper helper) {
        FakePlayer player = FakePlayerFactory.getMinecraft(helper.getLevel());
        player.getInventory().clearContent();
        player.setShiftKeyDown(false);
        return player;
    }

    /** Uses the facade on the cable's side, like a player clicking that face. */
    private static InteractionResult place(GameTestHelper helper, Player player, BlockPos pos, Direction side,
                                           ItemStack facade) {
        player.setItemInHand(InteractionHand.MAIN_HAND, facade);
        Vec3 hit = Vec3.atCenterOf(pos).relative(side, 0.5);
        return facade.onItemUseFirst(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(hit, side, pos, false)));
    }

    private static CableBlockEntity cable(GameTestHelper helper, BlockPos relative) {
        return (CableBlockEntity) helper.getBlockEntity(relative);
    }

    @GameTest(template = "empty")
    public static void validBlocks(GameTestHelper helper) {
        for (var block : List.of(Blocks.STONE, Blocks.GLASS, Blocks.RED_STAINED_GLASS, Blocks.OAK_PLANKS,
                Blocks.GRASS_BLOCK)) {
            helper.assertTrue(Facades.isValid(block), block + " can't be a facade");
        }
        for (var block : List.of(Blocks.CHEST, Blocks.FURNACE, Blocks.OAK_SLAB, Blocks.TORCH, Blocks.AIR,
                OCBlocks.CABLE.get(), Blocks.OAK_STAIRS)) {
            helper.assertTrue(!Facades.isValid(block), block + " can be a facade");
        }
        helper.assertTrue(FacadeItem.facade(new ItemStack(OCItems.FACADE.get())) == null, "facade without block");
        helper.assertTrue(FacadeItem.facade(FacadeItem.stack(Blocks.STONE)) == Blocks.STONE.defaultBlockState(),
                "stone facade");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void placeAndWrenchOff(GameTestHelper helper) {
        bothFacades(() -> {
            BlockPos relative = new BlockPos(1, 1, 1);
            helper.setBlock(relative, OCBlocks.CABLE.get());
            BlockPos pos = helper.absolutePos(relative);
            FakePlayer player = player(helper);

            ItemStack stone = FacadeItem.stack(Blocks.STONE).copyWithCount(2);
            helper.assertTrue(place(helper, player, pos, Direction.UP, stone).consumesAction(), "not placed");
            helper.assertTrue(stone.getCount() == 1, "not used up");
            helper.assertTrue(cable(helper, relative).facades().get(Direction.UP) == Blocks.STONE.defaultBlockState(),
                    "no facade on top");
            helper.assertTrue(place(helper, player, pos, Direction.UP, FacadeItem.stack(Blocks.GLASS)) ==
                    InteractionResult.PASS, "placed over a facade");
            helper.assertTrue(place(helper, player, pos, Direction.NORTH, FacadeItem.stack(Blocks.GLASS))
                    .consumesAction(), "glass not placed on another side");

            AABB shape = helper.getLevel().getBlockState(pos).getShape(helper.getLevel(), pos, CollisionContext.empty())
                    .bounds();
            helper.assertTrue(shape.maxY == 1 && shape.minZ == 0, "shape without facades: " + shape);

            // Sneak + wrench on the top facade takes it off into the inventory, and leaves the cable.
            player.setShiftKeyDown(true);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OCItems.WRENCH.get()));
            var event = ForgeHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND, pos,
                    new BlockHitResult(Vec3.atCenterOf(pos).relative(Direction.UP, 0.5), Direction.UP, pos, false));
            helper.assertTrue(event.isCanceled(), "wrench didn't take the facade");
            helper.assertTrue(cable(helper, relative).facades().get(Direction.UP) == null, "facade still on top");
            helper.assertTrue(cable(helper, relative).facades().get(Direction.NORTH) != null, "other facade gone");
            helper.assertTrue(player.getInventory().countItem(OCItems.FACADE.get()) == 1, "facade not returned");
            helper.assertTrue(helper.getLevel().getBlockState(pos).is(OCBlocks.CABLE.get()), "cable removed");

            // Not on a facade: the wrench is left alone (it removes the cable itself).
            var bare = ForgeHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND, pos,
                    new BlockHitResult(Vec3.atCenterOf(pos), Direction.EAST, pos, false));
            helper.assertTrue(!bare.isCanceled(), "wrench taken over off facades");
            player.setShiftKeyDown(false);
        });
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void connectsThroughFacades(GameTestHelper helper) {
        BlockPos a = new BlockPos(0, 1, 1);
        BlockPos b = new BlockPos(1, 1, 1);
        helper.setBlock(a, OCBlocks.CABLE.get());
        FakePlayer player = player(helper);
        place(helper, player, helper.absolutePos(a), Direction.EAST, FacadeItem.stack(Blocks.STONE));
        helper.setBlock(b, OCBlocks.CABLE.get());
        place(helper, player, helper.absolutePos(b), Direction.WEST, FacadeItem.stack(Blocks.GLASS));
        helper.startSequence()
                .thenWaitUntil(() -> {
                    helper.assertTrue(helper.getBlockState(a).getValue(CableBlock.CONNECTIONS.get(Direction.EAST)),
                            "not connected");
                    helper.assertTrue(cable(helper, a).node().network() != null &&
                            cable(helper, a).node().network() == cable(helper, b).node().network(),
                            "not one network");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void savedAndSynced(GameTestHelper helper) {
        BlockPos relative = new BlockPos(1, 1, 1);
        helper.setBlock(relative, OCBlocks.CABLE.get());
        CableBlockEntity cable = cable(helper, relative);
        cable.setFacade(Direction.DOWN, Blocks.STONE.defaultBlockState());
        cable.setFacade(Direction.EAST, Blocks.GLASS.defaultBlockState());
        FacadeSet facades = cable.facades();

        CompoundTag saved = cable.saveWithoutMetadata();
        CableBlockEntity loaded = new CableBlockEntity(cable.getBlockPos(), cable.getBlockState());
        loaded.load(saved);
        helper.assertTrue(loaded.facades().equals(facades), "saved " + saved);

        CableBlockEntity synced = new CableBlockEntity(cable.getBlockPos(), cable.getBlockState());
        synced.handleUpdateTag(cable.getUpdateTag());
        helper.assertTrue(synced.facades().equals(facades), "synced");
        helper.assertTrue(synced.getModelData().get(CableBlockEntity.FACADES) == synced.facades(), "model data");

        // Blocks that can no longer be facades are dropped on load.
        CompoundTag bad = new CompoundTag();
        bad.putString("up", "minecraft:chest");
        helper.assertTrue(FacadeSet.load(bad).isEmpty(), "loaded a chest facade");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void breakingDropsEverything(GameTestHelper helper) {
        bothFacades(() -> {
            BlockPos relative = new BlockPos(1, 1, 1);
            helper.setBlock(relative, OCBlocks.CABLE.get());
            CableBlockEntity cable = cable(helper, relative);
            cable.setFacade(Direction.UP, Blocks.STONE.defaultBlockState());
            cable.setFacade(Direction.SOUTH, Blocks.GLASS.defaultBlockState());
            BlockPos pos = helper.absolutePos(relative);
            helper.getLevel().destroyBlock(pos, true);
            List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2));
            long facades = drops.stream().filter(e -> e.getItem().is(OCItems.FACADE.get())).count();
            long cables = drops.stream().filter(e -> e.getItem().is(OCBlocks.CABLE.get().asItem())).count();
            drops.forEach(ItemEntity::discard);
            helper.assertTrue(facades == 2 && cables == 1, "dropped " + facades + " facades, " + cables + " cables");
        });
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void recipe(GameTestHelper helper) {
        bothFacades(() -> {
            FacadeRecipe recipe = new FacadeRecipe(Constants.resource("facade"), CraftingBookCategory.MISC);
            var access = helper.getLevel().registryAccess();
            ItemStack nugget = new ItemStack(Items.IRON_NUGGET);
            var grid = grid(ItemStack.EMPTY, nugget, ItemStack.EMPTY, nugget, new ItemStack(Items.STONE), nugget,
                    ItemStack.EMPTY, nugget, ItemStack.EMPTY);
            helper.assertTrue(recipe.matches(grid, helper.getLevel()), "stone doesn't match");
            ItemStack result = recipe.assemble(grid, access);
            helper.assertTrue(result.getCount() == 4 && FacadeItem.facade(result) == Blocks.STONE.defaultBlockState(),
                    "crafted " + result);
            helper.assertTrue(!recipe.matches(grid(ItemStack.EMPTY, nugget, ItemStack.EMPTY, nugget,
                    new ItemStack(Items.CHEST), nugget, ItemStack.EMPTY, nugget, ItemStack.EMPTY), helper.getLevel()),
                    "chest matches");
            helper.assertTrue(!recipe.matches(grid(nugget, nugget, ItemStack.EMPTY, nugget,
                    new ItemStack(Items.STONE), nugget, ItemStack.EMPTY, nugget, ItemStack.EMPTY), helper.getLevel()),
                    "extra nugget matches");
        });
        helper.succeed();
    }

    public static TransientCraftingContainer grid(ItemStack... stacks) {
        TransientCraftingContainer grid = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {

            @Override
            public ItemStack quickMoveStack(Player player, int slot) {
                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player player) {
                return true;
            }
        }, 3, 3);
        for (int i = 0; i < stacks.length; i++) {
            grid.setItem(i, stacks[i].copy());
        }
        return grid;
    }
}
