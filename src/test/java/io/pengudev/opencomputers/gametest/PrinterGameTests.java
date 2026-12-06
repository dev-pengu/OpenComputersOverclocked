package io.pengudev.opencomputers.gametest;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.common.block.PrintBlock;
import io.pengudev.opencomputers.common.blockentity.PrintBlockEntity;
import io.pengudev.opencomputers.common.blockentity.PrinterBlockEntity;
import io.pengudev.opencomputers.common.item.PrintItem;
import io.pengudev.opencomputers.common.print.PrintData;
import io.pengudev.opencomputers.common.print.PrintShape;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PrinterConfig;
import io.pengudev.opencomputers.server.machine.ArgumentsImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** The 3D printer printing, and prints being placed, switched, powered and broken. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PrinterGameTests {

    private PrinterGameTests() {}

    private static Object[] call(PrinterBlockEntity printer, String method, Object... args) throws Exception {
        return (Object[]) PrinterBlockEntity.class
                .getMethod(method, io.pengudev.opencomputers.api.machine.Context.class,
                        io.pengudev.opencomputers.api.machine.Arguments.class)
                .invoke(printer, null, new ArgumentsImpl(args));
    }

    private static PrintData slab() {
        return PrintData.EMPTY.withShape(new PrintShape(0, 0, 0, 16, 8, 16, "stone", null), false)
                .withShape(new PrintShape(0, 0, 0, 16, 16, 16, "stone", null), true);
    }

    private static ItemStack printStack(PrintData data) {
        ItemStack stack = new ItemStack(OCItems.PRINT.get());
        data.writeTo(stack);
        return stack;
    }

    /** Places a print item at a position, as a player looking north would (so it faces south). */
    private static void place(GameTestHelper helper, BlockPos relative, ItemStack stack) {
        Player player = helper.makeMockPlayer();
        player.setYRot(180);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos below = helper.absolutePos(relative).below();
        stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(below).add(0, 0.5, 0), Direction.UP, below, false)));
    }

    private static AABB shapeBounds(GameTestHelper helper, BlockPos relative) {
        BlockPos pos = helper.absolutePos(relative);
        return helper.getLevel().getBlockState(pos).getShape(helper.getLevel(), pos, CollisionContext.empty())
                .bounds();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void printerPrintsCommittedModels(GameTestHelper helper) throws Exception {
        // Game tests run in parallel: don't change shared settings like ignorePower, other tests would see them.
        // The print speed only matters to printers.
        PrinterConfig config = ConfigModules.get(PrinterConfig.class);
        double tickAmount = config.printerTickAmount;
        config.printerTickAmount = config.printCost;

        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, OCBlocks.PRINTER.get());
        PrinterBlockEntity printer = (PrinterBlockEntity) helper.getBlockEntity(pos);
        call(printer, "setLabel", "Slab");
        call(printer, "addShape", 0, 0, 0, 16, 8, 16, "stone");
        call(printer, "addShape", 0, 0, 0, 16, 16, 16, "stone", true);
        Object[] committed = call(printer, "commit", 2.0);
        helper.assertTrue(Boolean.TRUE.equals(committed[0]), "commit failed: " + List.of(committed));
        printer.setItem(PrinterBlockEntity.SLOT_MATERIAL, new ItemStack(OCItems.CHAMELIUM.get(), 8));
        printer.setItem(PrinterBlockEntity.SLOT_INK, new ItemStack(OCItems.INK_CARTRIDGE.get()));
        // Its energy, once it has joined its network on its first tick.
        helper.runAfterDelay(2, () -> ((Connector) printer.node()).changeBuffer(1000));

        helper.succeedWhen(() -> {
            ItemStack output = printer.getItem(PrinterBlockEntity.SLOT_OUTPUT);
            helper.assertTrue(output.getCount() == 2, "expected 2 prints, got " + output);
            PrintData data = PrintItem.data(output);
            helper.assertTrue("Slab".equals(data.label()), "label " + data.label());
            helper.assertTrue(data.off().size() == 1 && data.on().size() == 1, "shapes " + data);
            helper.assertTrue(printer.getItem(PrinterBlockEntity.SLOT_INK).is(OCItems.INK_CARTRIDGE_EMPTY.get()),
                    "empty cartridge left behind");
            helper.assertTrue(!printer.isPrinting(), "done after two");
            config.printerTickAmount = tickAmount;
        });
    }

    @GameTest(template = "empty")
    public static void printsSwitchStatesWhenUsedAndDropThemselves(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos.below(), Blocks.STONE);
        ItemStack stack = printStack(slab().withLabel("Slab"));
        place(helper, pos, stack.copy());

        helper.assertBlockPresent(OCBlocks.PRINT.get(), pos);
        PrintBlockEntity print = (PrintBlockEntity) helper.getBlockEntity(pos);
        helper.assertTrue(print.data().equals(PrintItem.data(stack)), "data copied from the item");
        helper.assertTrue(shapeBounds(helper, pos).maxY == 0.5, "off: a slab");

        BlockPos absolute = helper.absolutePos(pos);
        BlockState state = helper.getLevel().getBlockState(absolute);
        Player player = helper.makeMockPlayer();
        state.use(helper.getLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false));
        helper.assertBlockProperty(pos, PrintBlock.ACTIVE, true);
        helper.assertTrue(shapeBounds(helper, pos).maxY == 1, "on: a full block");

        helper.getLevel().destroyBlock(absolute, true, player);
        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(absolute).inflate(2));
        helper.assertTrue(drops.size() == 1 && ItemStack.isSameItemSameTags(drops.get(0).getItem(), stack),
                "drops the same print: " + drops);
        helper.succeed();
    }

    /** Broken by a survival player, with an empty hand or a pickaxe, a print drops itself. */
    @GameTest(template = "empty")
    public static void survivalPlayersGetPrintsBack(GameTestHelper helper) {
        for (ItemStack tool : List.of(ItemStack.EMPTY, new ItemStack(Items.IRON_PICKAXE))) {
            BlockPos pos = new BlockPos(1, 1, 1);
            helper.setBlock(pos.below(), Blocks.STONE);
            ItemStack stack = printStack(slab().withLabel("Slab"));
            place(helper, pos, stack.copy());
            BlockPos absolute = helper.absolutePos(pos);

            Player player = helper.makeMockSurvivalPlayer();
            player.setItemInHand(InteractionHand.MAIN_HAND, tool.copy());
            // What ServerPlayerGameMode.destroyBlock does, without its packets (mock players have no connection).
            BlockState state = helper.getLevel().getBlockState(absolute);
            var blockEntity = helper.getLevel().getBlockEntity(absolute);
            state.getBlock().playerWillDestroy(helper.getLevel(), absolute, state, player);
            helper.getLevel().removeBlock(absolute, false);
            helper.assertTrue(player.hasCorrectToolForDrops(state), "drops when broken with " + tool);
            state.getBlock().playerDestroy(helper.getLevel(), player, absolute, state, blockEntity, tool.copy());

            List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                    new AABB(absolute).inflate(2));
            helper.assertTrue(drops.size() == 1 && ItemStack.isSameItemSameTags(drops.get(0).getItem(), stack),
                    "with " + tool + " drops the same print: " + drops);
            drops.forEach(ItemEntity::discard);
            player.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void printsFollowRedstoneAndEmitIt(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos.below(), Blocks.STONE);
        place(helper, pos, printStack(slab()));
        helper.setBlock(pos.east(), Blocks.REDSTONE_BLOCK);
        helper.assertBlockProperty(pos, PrintBlock.ACTIVE, true);
        helper.setBlock(pos.east(), Blocks.AIR);
        helper.assertBlockProperty(pos, PrintBlock.ACTIVE, false);

        BlockPos emitter = new BlockPos(1, 1, 0);
        helper.setBlock(emitter.below(), Blocks.STONE);
        place(helper, emitter, printStack(PrintData.EMPTY
                .withShape(new PrintShape(0, 0, 0, 16, 16, 16, "stone", null), false).withRedstoneLevel(9)));
        int signal = helper.getLevel().getSignal(helper.absolutePos(emitter), Direction.WEST);
        helper.assertTrue(signal == 9, "emits its level: " + signal);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void beaconBasePrintsPlaceTheBeaconBaseBlock(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos.below(), Blocks.STONE);
        place(helper, pos, printStack(slab().withBeaconBase(true).withLightLevel(12)));

        BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
        helper.assertTrue(state.is(OCBlocks.BEACON_PRINT.get()), "placed " + state);
        helper.assertTrue(state.is(BlockTags.BEACON_BASE_BLOCKS), "in the beacon base tag");
        helper.assertTrue(state.getLightEmission() == 12, "light " + state.getLightEmission());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void printsCanBeRecycled(GameTestHelper helper) {
        PrintData data = slab();
        int value = PrinterBlockEntity.materialValue(printStack(data));
        int expected = (int) (data.materialCost() * ConfigModules.get(PrinterConfig.class).recycleRate);
        helper.assertTrue(value == expected && value > 0, "recycled for " + value + ", expected " + expected);
        helper.succeed();
    }
}
