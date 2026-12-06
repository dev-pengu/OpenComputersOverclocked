package io.pengudev.opencomputers.gametest;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.machine.Machine;
import io.pengudev.opencomputers.common.blockentity.CaseBlockEntity;
import io.pengudev.opencomputers.common.blockentity.ComputerUsers;
import io.pengudev.opencomputers.common.registry.OCBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Computer users synced to clients, and only users breaking owned computer cases. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ComputerUsersGameTests {

    private ComputerUsersGameTests() {}

    private static boolean breakCanceled(GameTestHelper helper, BlockPos pos, Player player) {
        BlockPos absolute = helper.absolutePos(pos);
        BlockEvent.BreakEvent event = new BlockEvent.BreakEvent(
                helper.getLevel(), absolute, helper.getLevel().getBlockState(absolute), player);
        MinecraftForge.EVENT_BUS.post(event);
        return event.isCanceled();
    }

    @GameTest(template = "empty")
    public static void onlyUsersBreakOwnedCases(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, OCBlocks.CASE_0.get());
        Player player = helper.makeMockSurvivalPlayer();
        helper.runAfterDelay(2, () -> {
            CaseBlockEntity computer = (CaseBlockEntity) helper.getBlockEntity(pos);
            Machine machine = computer.machine();
            helper.assertTrue(machine != null, "case has a machine");
            helper.assertTrue(!breakCanceled(helper, pos, player), "anyone breaks an unowned case");

            // Users can only be added while online, so load them like a saved computer.
            CompoundTag saved = new CompoundTag();
            machine.save(saved);
            ListTag users = new ListTag();
            users.add(StringTag.valueOf("someone-else"));
            saved.put("users", users);
            machine.load(saved);

            helper.assertTrue(breakCanceled(helper, pos, player), "others can't break an owned case");

            ComputerUsers client = new ComputerUsers();
            client.load(computer.getUpdateTag());
            helper.assertTrue(!client.allows(player), "the client knows the player isn't a user");
            helper.succeed();
        });
    }
}
