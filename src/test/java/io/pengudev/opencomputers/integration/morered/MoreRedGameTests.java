package io.pengudev.opencomputers.integration.morered;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.common.blockentity.RedstoneIOBlockEntity;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.server.component.AdvancedRedstoneCard;
import io.pengudev.opencomputers.server.machine.ArgumentsImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import commoble.morered.api.MoreRedAPI;

import java.util.Map;

/**
 * Bundled redstone through More Red's cables, against the real mod: two redstone I/O blocks with a bundled cable
 * between them.
 */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MoreRedGameTests {

    private MoreRedGameTests() {}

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

    @GameTest(template = "empty")
    public static void bundledSignalsThroughCable(GameTestHelper helper) throws Exception {
        BlockPos from = new BlockPos(0, 1, 1);
        BlockPos cable = new BlockPos(1, 1, 1);
        BlockPos to = new BlockPos(2, 1, 1);
        for (BlockPos pos : new BlockPos[] { from, cable, to }) {
            helper.setBlock(pos.below(), Blocks.STONE);
        }
        helper.setBlock(from, OCBlocks.REDSTONE_IO.get());
        helper.setBlock(to, OCBlocks.REDSTONE_IO.get());
        Block cableBlock = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("morered", "bundled_network_cable"));
        BooleanProperty onFloor = (BooleanProperty) cableBlock.getStateDefinition().getProperty("down");
        helper.setBlock(cable, cableBlock.defaultBlockState().setValue(onFloor, true));

        RedstoneIOBlockEntity sender = (RedstoneIOBlockEntity) helper.getBlockEntity(from);
        RedstoneIOBlockEntity receiver = (RedstoneIOBlockEntity) helper.getBlockEntity(to);
        helper.assertTrue(sender.node().host() instanceof AdvancedRedstoneCard,
                "redstone I/O block's component is " + sender.node().host());
        AdvancedRedstoneCard card = (AdvancedRedstoneCard) sender.node().host();
        int east = Direction.EAST.get3DDataValue();

        card.setBundledOutput(CONTEXT, new ArgumentsImpl(new Object[] { east, RED, 15 }));
        int emitted = sender.getCapability(MoreRedAPI.CHANNELED_POWER_CAPABILITY, Direction.EAST)
                .map(power -> power.getPowerOnChannel(helper.getLevel(), helper.absolutePos(cable),
                        cableBlock.defaultBlockState(), null, RED))
                .orElse(-1);
        helper.assertTrue(emitted == 31, "emits " + emitted + " to More Red");

        // One block of cable weakens More Red's 31 to 30, which is still a full 15.
        int arriving = 15;
        helper.startSequence()
                .thenWaitUntil(() -> {
                    int value = receiver.getBundledInput(Direction.WEST, RED);
                    helper.assertTrue(value == arriving, "receives " + value + ", not " + arriving);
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
}
