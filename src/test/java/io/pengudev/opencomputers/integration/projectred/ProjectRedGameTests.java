package io.pengudev.opencomputers.integration.projectred;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.common.blockentity.RedstoneIOBlockEntity;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.common.tool.Wrenches;
import io.pengudev.opencomputers.server.component.AdvancedRedstoneCard;
import io.pengudev.opencomputers.server.machine.ArgumentsImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Map;

/**
 * Bundled redstone through Project Red's bundled cables and its screwdriver as a wrench, against the real mod.
 */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ProjectRedGameTests {

    private ProjectRedGameTests() {}

    /** A computer's context; pausing (for the redstone delay) does nothing. */
    private static final Context CONTEXT = new Context() {

        @Override
        public Node node() {
            return null;
        }

        @Override
        public boolean canInteract(String player) {
            return true;
        }

        @Override
        public boolean isRunning() {
            return true;
        }

        @Override
        public boolean isPaused() {
            return false;
        }

        @Override
        public boolean start() {
            return false;
        }

        @Override
        public boolean pause(double seconds) {
            return false;
        }

        @Override
        public boolean stop() {
            return false;
        }

        @Override
        public void consumeCallBudget(double callCost) {}

        @Override
        public boolean signal(String name, Object... args) {
            return true;
        }
    };

    private static final int RED = 14;

    private static ItemStack item(String id) {
        return new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(id)));
    }

    @GameTest(template = "empty")
    public static void bundledSignalsThroughCable(GameTestHelper helper) {
        BlockPos from = new BlockPos(0, 1, 1);
        BlockPos cable = new BlockPos(1, 1, 1);
        BlockPos to = new BlockPos(2, 1, 1);
        for (BlockPos pos : new BlockPos[] { from, cable, to }) {
            helper.setBlock(pos.below(), Blocks.STONE);
        }
        helper.setBlock(from, OCBlocks.REDSTONE_IO.get());
        helper.setBlock(to, OCBlocks.REDSTONE_IO.get());

        // Place a bundled cable on the stone below, like a player would.
        FakePlayer player = FakePlayerFactory.getMinecraft(helper.getLevel());
        ItemStack wire = item("projectred_transmission:neutral_bundled_wire");
        player.setItemInHand(InteractionHand.MAIN_HAND, wire);
        BlockPos floor = helper.absolutePos(cable.below());
        wire.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false)));
        helper.assertTrue(helper.getLevel().getBlockEntity(helper.absolutePos(cable)) != null, "no cable placed");

        RedstoneIOBlockEntity sender = (RedstoneIOBlockEntity) helper.getBlockEntity(from);
        RedstoneIOBlockEntity receiver = (RedstoneIOBlockEntity) helper.getBlockEntity(to);
        AdvancedRedstoneCard card = (AdvancedRedstoneCard) sender.node().host();
        int east = Direction.EAST.get3DDataValue();

        helper.startSequence()
                .thenExecuteAfter(2, () -> {
                    try {
                        card.setBundledOutput(CONTEXT, new ArgumentsImpl(new Object[] { east, RED, 15 }));
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                })
                // One block of cable weakens Project Red's 255 to 254, which is still a full 15.
                .thenWaitUntil(() -> {
                    int value = receiver.getBundledInput(Direction.WEST, RED);
                    helper.assertTrue(value == 15, "receives " + value + ", not 15");
                })
                .thenExecute(() -> {
                    helper.assertTrue(receiver.getBundledInput(Direction.WEST, 0) == 0, "white is off");
                    try {
                        card.setBundledOutput(CONTEXT, new ArgumentsImpl(new Object[] { east, Map.of(RED, 0) }));
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                })
                .thenWaitUntil(() -> {
                    int value = receiver.getBundledInput(Direction.WEST, RED);
                    helper.assertTrue(value == 0, "still receives " + value);
                })
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void signalScaling(GameTestHelper helper) {
        helper.assertTrue(ModProjectRed.toProjectRed(15) == 255 && ModProjectRed.toProjectRed(1) == 17 &&
                ModProjectRed.toProjectRed(0) == 0, "to Project Red");
        helper.assertTrue(ModProjectRed.fromProjectRed(255) == 15 && ModProjectRed.fromProjectRed(239) == 15 &&
                ModProjectRed.fromProjectRed(238) == 14 && ModProjectRed.fromProjectRed(1) == 1 &&
                ModProjectRed.fromProjectRed(0) == 0, "from Project Red");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void screwdriverIsAWrench(GameTestHelper helper) {
        ItemStack screwdriver = item("projectred_core:screwdriver");
        helper.assertTrue(Wrenches.isWrench(screwdriver), "screwdriver is not a wrench");
        FakePlayer player = FakePlayerFactory.getMinecraft(helper.getLevel());
        Wrenches.used(player, screwdriver, BlockPos.ZERO);
        helper.assertTrue(screwdriver.getDamageValue() == 1, "damage " + screwdriver.getDamageValue());
        helper.assertTrue(!Wrenches.isWrench(new ItemStack(Blocks.STONE)), "stone is a wrench");
        helper.succeed();
    }
}
