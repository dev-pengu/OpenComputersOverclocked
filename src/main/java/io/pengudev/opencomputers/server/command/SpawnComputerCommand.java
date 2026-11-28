package io.pengudev.opencomputers.server.command;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.block.CaseBlock;
import io.pengudev.opencomputers.common.block.KeyboardBlock;
import io.pengudev.opencomputers.common.block.ScreenBlock;
import io.pengudev.opencomputers.common.loot.LootDisks;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.common.registry.OCItems;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import java.util.List;

/**
 * {@code /oc_spawnComputer} (also {@code /oc_sc}): builds a ready to boot computer on the block the player is looking
 * at: a creative case with a creative APU, two tier 3.5 memory, a tier 3 hard disk, a Lua BIOS and an OpenOS floppy,
 * with a tier 2 screen on top of it and a keyboard on top of that, all facing the player. For ops.
 */
public final class SpawnComputerCommand {

    private static final double MAX_DISTANCE = 16;

    private SpawnComputerCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        for (String name : new String[] { "oc_spawnComputer", "oc_sc" }) {
            dispatcher.register(Commands.literal(name)
                    .requires(source -> source.hasPermission(2))
                    .executes(context -> spawn(context.getSource())));
        }
    }

    private static int spawn(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (!(player.pick(MAX_DISTANCE, 1, false) instanceof BlockHitResult hit) ||
                hit.getType() != HitResult.Type.BLOCK) {
            source.sendFailure(Component.literal("You need to be looking at a nearby block."));
            return 0;
        }
        BlockPos casePos = hit.getBlockPos().relative(hit.getDirection());
        if (!spawn(player.serverLevel(), casePos, player.getDirection().getOpposite())) {
            source.sendFailure(Component.literal("Target position obstructed."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Spawned a computer at " + casePos.toShortString() + "."), true);
        return 1;
    }

    public static boolean spawn(ServerLevel level, BlockPos casePos, Direction facing) {
        BlockPos screenPos = casePos.above();
        BlockPos keyboardPos = screenPos.above();
        if (!level.isEmptyBlock(casePos) || !level.isEmptyBlock(screenPos) || !level.isEmptyBlock(keyboardPos)) {
            return false;
        }

        level.setBlock(casePos, OCBlocks.CASE_3.getDefaultState().setValue(CaseBlock.FACING, facing),
                Block.UPDATE_ALL);
        level.setBlock(screenPos, OCBlocks.SCREEN_1.getDefaultState()
                .setValue(ScreenBlock.FACING, facing)
                .setValue(ScreenBlock.YAW, Direction.NORTH), Block.UPDATE_ALL);
        level.setBlock(keyboardPos, OCBlocks.KEYBOARD.getDefaultState()
                .setValue(KeyboardBlock.FACING, Direction.UP)
                .setValue(KeyboardBlock.YAW, facing), Block.UPDATE_ALL);

        if (level.getBlockEntity(casePos) instanceof Container computer) {
            List<ItemStack> parts = List.of(
                    new ItemStack(OCItems.APU2.get()),
                    new ItemStack(OCItems.MEMORY_5.get()),
                    new ItemStack(OCItems.MEMORY_5.get()),
                    new ItemStack(OCItems.HARD_DISK_DRIVE_2.get()),
                    OCItems.EEPROM.get().luaBios(),
                    LootDisks.createItemStack(level.registryAccess(), Constants.resource("openos"),
                            OCItems.FLOPPY_DISK.get()));
            parts.forEach(part -> insert(computer, part));
        }
        return true;
    }

    private static void insert(Container computer, ItemStack part) {
        if (part.isEmpty()) {
            return;
        }
        for (int slot = 0; slot < computer.getContainerSize(); slot++) {
            if (computer.getItem(slot).isEmpty() && computer.canPlaceItem(slot, part)) {
                computer.setItem(slot, part);
                return;
            }
        }
    }
}
