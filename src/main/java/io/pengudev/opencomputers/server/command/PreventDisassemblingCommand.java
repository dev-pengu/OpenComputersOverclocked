package io.pengudev.opencomputers.server.command;

import io.pengudev.opencomputers.common.blockentity.DisassemblerBlockEntity;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import org.jetbrains.annotations.Nullable;

/**
 * {@code /oc_preventDisassembling [true|false]} (also {@code /oc_nodis} and {@code /oc_prevdis}): sets whether the
 * item in the player's hand can be taken apart in a disassembler, or toggles it. For ops.
 */
public final class PreventDisassemblingCommand {

    private PreventDisassemblingCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        for (String name : new String[] { "oc_preventDisassembling", "oc_nodis", "oc_prevdis" }) {
            dispatcher.register(command(name));
        }
    }

    private static LiteralArgumentBuilder<CommandSourceStack> command(String name) {
        return Commands.literal(name)
                .requires(source -> source.hasPermission(2))
                .executes(context -> apply(context.getSource().getPlayerOrException(), null))
                .then(Commands.argument("prevent", BoolArgumentType.bool())
                        .executes(context -> apply(context.getSource().getPlayerOrException(),
                                BoolArgumentType.getBool(context, "prevent"))));
    }

    private static int apply(ServerPlayer player, @Nullable Boolean prevent) throws CommandSyntaxException {
        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty()) {
            return 0;
        }
        CompoundTag tag = stack.getOrCreateTag();
        boolean value = prevent != null ? prevent : !tag.getBoolean(DisassemblerBlockEntity.TAG_UNDISASSEMBLABLE);
        if (value) {
            tag.putBoolean(DisassemblerBlockEntity.TAG_UNDISASSEMBLABLE, true);
        } else {
            tag.remove(DisassemblerBlockEntity.TAG_UNDISASSEMBLABLE);
            if (tag.isEmpty()) {
                stack.setTag(null);
            }
        }
        return 1;
    }
}
