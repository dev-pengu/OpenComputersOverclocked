package io.pengudev.opencomputers.integration.create;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.common.blockentity.RedstoneIOBlockEntity;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.server.component.AdvancedRedstoneCard;
import io.pengudev.opencomputers.server.machine.ArgumentsImpl;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.redstone.link.LinkBehaviour;
import com.simibubi.create.content.redstone.link.RedstoneLinkBlock;
import com.simibubi.create.content.redstone.link.RedstoneLinkBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * Redstone links through Create, against the real mod: a card transmitting to a receiving link, and a transmitting
 * link to the card.
 */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CreateGameTests {

    private CreateGameTests() {}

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

    private static Object[] call(AdvancedRedstoneCard card, String method, Object... args) {
        try {
            return (Object[]) AdvancedRedstoneCard.class.getMethod(method, Context.class, Arguments.class)
                    .invoke(card, CONTEXT, new ArgumentsImpl(args));
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    /** Placed as a transmitter, like by players: Create sets up a link when it ticks as one, or changes mode. */
    private static RedstoneLinkBlockEntity link(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos.below(), Blocks.STONE);
        helper.setBlock(pos, AllBlocks.REDSTONE_LINK.getDefaultState()
                .setValue(RedstoneLinkBlock.FACING, Direction.UP));
        return (RedstoneLinkBlockEntity) helper.getBlockEntity(pos);
    }

    private static void setFrequency(RedstoneLinkBlockEntity link, ItemStack first) {
        BlockEntityBehaviour.get(link, LinkBehaviour.TYPE).setFrequency(true, first);
    }

    @GameTest(template = "empty")
    public static void cardsAreRedstoneLinks(GameTestHelper helper) {
        BlockPos host = new BlockPos(0, 1, 1);
        BlockPos transmitter = new BlockPos(2, 1, 0);
        helper.setBlock(host, OCBlocks.REDSTONE_IO.get());
        BlockPos receiving = new BlockPos(2, 1, 2);
        RedstoneLinkBlockEntity receiver = link(helper, receiving);
        RedstoneLinkBlockEntity sender = link(helper, transmitter);

        AdvancedRedstoneCard card = new AdvancedRedstoneCard((RedstoneIOBlockEntity) helper.getBlockEntity(host),
                false, false, false, true);
        NetworkAPIImpl.INSTANCE.joinNewNetwork(card.node());
        try {
            call(card, "setLinkFrequency", "minecraft:no_such_item");
            helper.fail("took an unknown item");
        } catch (RuntimeException e) {
            helper.assertTrue(e.getCause().getCause() instanceof IllegalArgumentException, "threw " + e.getCause());
        }
        call(card, "setLinkFrequency", "minecraft:redstone", null);
        Object[] frequency = call(card, "getLinkFrequency");
        helper.assertTrue("minecraft:redstone".equals(frequency[0]) && frequency[1] == null,
                "frequency " + java.util.Arrays.toString(frequency));

        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(
                        BlockEntityBehaviour.get(helper.getBlockEntity(transmitter), LinkBehaviour.TYPE) != null &&
                                BlockEntityBehaviour.get(receiver, LinkBehaviour.TYPE) != null,
                        "links aren't set up"))
                .thenExecute(() -> {
                    setFrequency(receiver, new ItemStack(Items.REDSTONE));
                    setFrequency(sender, new ItemStack(Items.DIAMOND));
                    helper.setBlock(receiving, helper.getBlockState(receiving)
                            .setValue(RedstoneLinkBlock.RECEIVER, true));
                })
                .thenWaitUntil(() -> helper.assertTrue(
                        BlockEntityBehaviour.get(receiver, LinkBehaviour.TYPE).isListening(), "not receiving"))
                .thenExecute(() -> {
                    call(card, "setLinkOutput", 9);
                    card.update();
                })
                .thenWaitUntil(() -> helper.assertTrue(receiver.getReceivedSignal() == 9,
                        "receiver gets " + receiver.getReceivedSignal()))
                .thenExecute(() -> {
                    card.update();
                    helper.assertTrue(Integer.valueOf(0).equals(call(card, "getLinkInput")[0]),
                            "its own output isn't its input");
                    call(card, "setLinkFrequency", "minecraft:diamond", null);
                    helper.setBlock(transmitter.north(), Blocks.REDSTONE_BLOCK);
                })
                .thenWaitUntil(() -> {
                    card.update();
                    Object input = call(card, "getLinkInput")[0];
                    helper.assertTrue(Integer.valueOf(15).equals(input), "receives " + input);
                })
                .thenWaitUntil(() -> helper.assertTrue(receiver.getReceivedSignal() == 0,
                        "receiver still gets " + receiver.getReceivedSignal() + " after the card changed frequency"))
                .thenSucceed();
    }
}
