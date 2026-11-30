package io.pengudev.opencomputers.integration.wirelessredstone;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.common.blockentity.RedstoneIOBlockEntity;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.server.component.AdvancedRedstoneCard;
import io.pengudev.opencomputers.server.machine.ArgumentsImpl;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import rzk.wirelessredstone.block.entity.RedstoneTransceiverBlockEntity;

/**
 * Wireless redstone through Wireless Redstone (by Razzokk), against the real mod, mainly to catch changes in the
 * internals {@link ModWirelessRedstone} uses: a card transmitting to a receiver, and a transmitter to the card.
 */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WirelessRedstoneGameTests {

    private WirelessRedstoneGameTests() {}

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

    /** Unlikely to be used by other tests in the same (shared) dimension. */
    private static final int FREQUENCY = 48151;

    private static Object call(AdvancedRedstoneCard card, String method, Object... args) throws Exception {
        return AdvancedRedstoneCard.class
                .getMethod(method, Context.class, io.pengudev.opencomputers.api.machine.Arguments.class)
                .invoke(card, CONTEXT, new ArgumentsImpl(args)) instanceof Object[] result ? result[0] : null;
    }

    private static Block block(String name) {
        return ForgeRegistries.BLOCKS.getValue(new ResourceLocation("wirelessredstone", name));
    }

    @GameTest(template = "empty")
    public static void cardsTransmitAndReceive(GameTestHelper helper) throws Exception {
        BlockPos host = new BlockPos(0, 1, 1);
        BlockPos receiver = new BlockPos(2, 1, 1);
        BlockPos transmitter = new BlockPos(2, 1, 0);
        helper.setBlock(host, OCBlocks.REDSTONE_IO.get());
        helper.setBlock(receiver, block("redstone_receiver"));
        helper.setBlock(transmitter, block("redstone_transmitter"));
        ((RedstoneTransceiverBlockEntity) helper.getBlockEntity(receiver)).setFrequency(FREQUENCY);
        ((RedstoneTransceiverBlockEntity) helper.getBlockEntity(transmitter)).setFrequency(FREQUENCY + 1);

        AdvancedRedstoneCard card = new AdvancedRedstoneCard((RedstoneIOBlockEntity) helper.getBlockEntity(host), false,
                false, true, false);
        NetworkAPIImpl.INSTANCE.joinNewNetwork(card.node());
        try {
            call(card, "setWirelessFrequency", 100000);
            helper.fail("took an invalid frequency");
        } catch (java.lang.reflect.InvocationTargetException e) {
            helper.assertTrue(e.getCause() instanceof IllegalArgumentException, "threw " + e.getCause());
        }
        call(card, "setWirelessFrequency", FREQUENCY);
        call(card, "setWirelessOutput", true);
        card.update();

        helper.startSequence()
                .thenWaitUntil(() -> helper.assertBlockProperty(receiver, BlockStateProperties.POWERED, true))
                .thenExecute(() -> {
                    helper.assertTrue(Boolean.TRUE.equals(callUnchecked(card, "getWirelessInput")),
                            "its own output is its input");
                    callUnchecked(card, "setWirelessOutput", false);
                    card.update();
                })
                .thenWaitUntil(() -> helper.assertBlockProperty(receiver, BlockStateProperties.POWERED, false))
                .thenExecute(() -> {
                    callUnchecked(card, "setWirelessFrequency", FREQUENCY + 1);
                    helper.setBlock(transmitter.north(), Blocks.REDSTONE_BLOCK);
                })
                .thenWaitUntil(() -> {
                    card.update();
                    helper.assertTrue(Boolean.TRUE.equals(callUnchecked(card, "getWirelessInput")),
                            "receives the transmitter");
                })
                .thenExecute(() -> {
                    // Gone from the network, it stops transmitting.
                    callUnchecked(card, "setWirelessFrequency", FREQUENCY);
                    callUnchecked(card, "setWirelessOutput", true);
                    card.update();
                    card.node().remove();
                    helper.setBlock(transmitter.north(), Blocks.AIR);
                })
                .thenIdle(2)
                .thenExecute(() -> helper.assertBlockProperty(receiver, BlockStateProperties.POWERED, false))
                .thenSucceed();
    }

    private static Object callUnchecked(AdvancedRedstoneCard card, String method, Object... args) {
        try {
            return call(card, method, args);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
