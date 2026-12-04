package io.pengudev.opencomputers.integration.create.computer;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.common.recipe.CustomTags;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.server.driver.CompoundBlockEnvironment;
import io.pengudev.opencomputers.server.driver.DriverRegistry;
import io.pengudev.opencomputers.server.machine.ArgumentsImpl;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllDisplaySources;
import com.simibubi.create.AllItems;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.simibubi.create.compat.computercraft.AbstractComputerBehaviour;
import com.simibubi.create.compat.computercraft.events.KineticsChangeEvent;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkBlock;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Create's blocks with computer support as components, display links, contraptions and wrenches,
 * against the real mod (with ComputerCraft, so its peripherals are wrapped).
 */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CreateComputerGameTests {

    private CreateComputerGameTests() {}

    private static Object[] call(Object environment, String method, Object... args) {
        try {
            return (Object[]) environment.getClass().getMethod(method, Context.class, Arguments.class)
                    .invoke(environment, null, new ArgumentsImpl(args));
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    private static OCComputerBehaviour behaviour(GameTestHelper helper, BlockPos pos) {
        var behaviour = BlockEntityBehaviour.get((SmartBlockEntity) helper.getBlockEntity(pos),
                AbstractComputerBehaviour.TYPE);
        helper.assertTrue(behaviour instanceof OCComputerBehaviour, "behaviour is " + behaviour);
        return (OCComputerBehaviour) behaviour;
    }

    /** Records the signals sent on its network. */
    private static final class Listener extends io.pengudev.opencomputers.api.prefab.ManagedEnvironment {

        final List<Object[]> signals = new ArrayList<>();

        Listener() {
            setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network).create());
        }

        @Override
        public void onMessage(Message message) {
            if (message.name().equals("computer.signal")) {
                signals.add(message.data());
            }
        }
    }

    @GameTest(template = "empty")
    public static void componentsControlCreatesBlocks(GameTestHelper helper) {
        BlockPos relative = new BlockPos(1, 1, 1);
        helper.setBlock(relative, AllBlocks.ROTATION_SPEED_CONTROLLER.getDefaultState());
        BlockPos pos = helper.absolutePos(relative);
        OCComputerBehaviour behaviour = behaviour(helper, relative);

        // One component, ours: ComputerCraft's peripheral of the block is left out.
        var driver = DriverRegistry.INSTANCE.driverFor(helper.getLevel(), pos, Direction.UP);
        helper.assertTrue(driver != null, "no driver");
        ManagedEnvironment environment = driver.createEnvironment(helper.getLevel(), pos, Direction.UP);
        List<?> environments = environment instanceof CompoundBlockEnvironment compound ?
                compound.environments() : List.of(environment);
        helper.assertTrue(environments.size() == 1 &&
                environments.get(0) instanceof KineticEnvironments.SpeedController,
                "environments " + environments);
        Object controller = environments.get(0);

        helper.assertFalse(behaviour.hasAttachedComputer(), "attached before joining a network");
        NetworkAPIImpl.INSTANCE.joinNewNetwork(((ManagedEnvironment) controller).node());
        helper.assertTrue(behaviour.hasAttachedComputer(), "not attached on a network");
        call(controller, "setTargetSpeed", 64);
        Object speed = call(controller, "getTargetSpeed")[0];
        helper.assertTrue(speed instanceof Number n && n.intValue() == 64, "speed " + speed);
        // ComputerCraft's computers still get Create's peripheral, through the wrapped behaviour.
        helper.assertTrue(behaviour.getPeripheralCapability().isPresent(), "no ComputerCraft peripheral");

        ((ManagedEnvironment) controller).node().remove();
        helper.assertFalse(behaviour.hasAttachedComputer(), "still attached after leaving the network");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void eventsAreSignals(GameTestHelper helper) {
        BlockPos relative = new BlockPos(1, 1, 1);
        helper.setBlock(relative, AllBlocks.SPEEDOMETER.getDefaultState());
        OCComputerBehaviour behaviour = behaviour(helper, relative);
        var gauge = (com.simibubi.create.content.kinetics.gauge.SpeedGaugeBlockEntity) helper.getBlockEntity(
                relative);
        var speedometer = new KineticEnvironments.Speedometer(gauge);
        Listener listener = new Listener();
        NetworkAPIImpl.INSTANCE.joinNewNetwork(listener.node());
        listener.node().connect(speedometer.node());

        behaviour.prepareComputerEvent(new KineticsChangeEvent(32, 256, 16, false));
        behaviour.prepareComputerEvent(new KineticsChangeEvent(32, 256, 512, true));
        helper.assertTrue(listener.signals.size() == 2, "signals " + listener.signals.size());
        Object[] change = listener.signals.get(0);
        helper.assertTrue("speed_change".equals(change[0]) && change[1] instanceof Number n && n.intValue() == 32,
                "signal " + Arrays.toString(change));
        Object[] overstressed = listener.signals.get(1);
        helper.assertTrue(overstressed[1] instanceof Number n && n.intValue() == 0,
                "overstressed signal " + Arrays.toString(overstressed));
        speedometer.node().remove();
        listener.node().remove();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void stockFilters(GameTestHelper helper) {
        BigItemStack stone = new BigItemStack(new ItemStack(Items.STONE), 200);
        helper.assertTrue(ItemFilters.matches(stone, Tables.normalize(Map.of("name", "stone"))) == 200,
                "plain name");
        helper.assertTrue(ItemFilters.matches(stone, Tables.normalize(Map.of("name", "minecraft:dirt"))) == 0,
                "other name");
        helper.assertTrue(ItemFilters.matches(stone, Tables.normalize(Map.of("count",
                Map.of("_op", ">=", "value", 100.0)))) == 200, "count operator");
        helper.assertTrue(ItemFilters.matches(stone, Tables.normalize(Map.of("name",
                Map.of("_op", "glob", "value", "minecraft:st*")))) == 200, "glob");
        BigItemStack logs = new BigItemStack(new ItemStack(Items.OAK_LOG), 3);
        helper.assertTrue(ItemFilters.matches(logs, Tables.normalize(Map.of("tags",
                Map.of("minecraft:logs", true)))) == 3, "tags");
        helper.assertTrue(ItemFilters.matches(stone, Tables.normalize(Map.of("name",
                Map.of("_op", "any", "value", Map.of(1.0, "minecraft:dirt", 2.0, "minecraft:stone"))))) == 200,
                "any of a list");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void displayLinksShowWhatComputersWrite(GameTestHelper helper) {
        // A display link on an adapter, targeting a sign, shows what computers wrote.
        BlockPos adapter = new BlockPos(0, 1, 0);
        BlockPos link = new BlockPos(0, 2, 0);
        BlockPos sign = new BlockPos(2, 1, 0);
        helper.setBlock(adapter, OCBlocks.ADAPTER.get());
        helper.setBlock(link, AllBlocks.DISPLAY_LINK.getDefaultState().setValue(DisplayLinkBlock.FACING,
                Direction.UP));
        helper.setBlock(sign, Blocks.OAK_SIGN);
        var linkEntity = (DisplayLinkBlockEntity) helper.getBlockEntity(link);
        linkEntity.target(helper.absolutePos(sign));
        linkEntity.activeSource = AllDisplaySources.COMPUTER.get();
        helper.assertTrue(DisplaySource.getAll(helper.getLevel(), helper.absolutePos(adapter))
                .contains(AllDisplaySources.COMPUTER.get()), "adapters aren't computer sources");

        var environment = new DisplayEnvironments.DisplayLink(linkEntity);
        NetworkAPIImpl.INSTANCE.joinNewNetwork(environment.node());
        call(environment, "setCursorPos", 1, 1);
        call(environment, "write", "hello");
        call(environment, "setCursorPos", 3, 2);
        call(environment, "write", "world");
        Object[] size = call(environment, "getSize");
        helper.assertTrue(size[0] instanceof Number rows && rows.intValue() == 4, "size " + Arrays.toString(size));
        call(environment, "update");
        var text = ((SignBlockEntity) helper.getBlockEntity(sign)).getFrontText();
        String first = text.getMessage(0, false).getString();
        String second = text.getMessage(1, false).getString();
        helper.assertTrue("hello".equals(first) && "  world".equals(second),
                "sign shows '" + first + "', '" + second + "'");
        environment.node().remove();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void contraptionsAndWrenches(GameTestHelper helper) {
        BlockPos relative = new BlockPos(1, 1, 1);
        helper.setBlock(relative, OCBlocks.CASE_0.get());
        BlockPos pos = helper.absolutePos(relative);
        helper.assertTrue(helper.getBlockState(relative).is(CustomTags.RELOCATION_NOT_SUPPORTED), "not tagged");
        helper.assertFalse(BlockMovementChecks.isMovementAllowed(helper.getBlockState(relative), helper.getLevel(),
                pos), "contraptions would move it");

        // Sneak + right-click with Create's wrench removes it.
        FakePlayer player = FakePlayerFactory.getMinecraft(helper.getLevel());
        player.setItemInHand(InteractionHand.MAIN_HAND, AllItems.WRENCH.asStack());
        player.setShiftKeyDown(true);
        var event = ForgeHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND, pos,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        player.setShiftKeyDown(false);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.assertTrue(event.isCanceled(), "the wrench wasn't used");
        helper.assertBlockPresent(Blocks.AIR, relative);
        helper.succeed();
    }
}
