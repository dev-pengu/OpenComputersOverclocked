package io.pengudev.opencomputers.server.command;

import io.pengudev.opencomputers.common.nanomachines.NanomachineController;
import io.pengudev.opencomputers.common.nanomachines.NanomachinesAPIImpl;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import java.util.List;

/**
 * For ops: {@code /oc_nanomachines [player]} (also {@code /oc_nm}) lists how a player's nanomachines are wired, what's
 * on in green; {@code /oc_debugNanomachines} (also {@code /oc_dn}) gives the player nanomachines wired one input per
 * behavior, and lists which is which. Both install nanomachines if the player has none.
 */
public final class NanomachinesCommand {

    private NanomachinesCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        for (String name : new String[] { "oc_nanomachines", "oc_nm" }) {
            dispatcher.register(Commands.literal(name)
                    .requires(source -> source.hasPermission(2))
                    .executes(context -> print(context.getSource(), context.getSource().getPlayerOrException()))
                    .then(Commands.argument("player", EntityArgument.player())
                            .executes(context -> print(context.getSource(),
                                    EntityArgument.getPlayer(context, "player")))));
        }
        for (String name : new String[] { "oc_debugNanomachines", "oc_dn" }) {
            dispatcher.register(Commands.literal(name)
                    .requires(source -> source.hasPermission(2))
                    .executes(context -> debug(context.getSource())));
        }
    }

    private static NanomachineController controller(ServerPlayer player) {
        NanomachinesAPIImpl.INSTANCE.installController(player);
        return NanomachinesAPIImpl.INSTANCE.getController(player);
    }

    private static int print(CommandSourceStack source, ServerPlayer player) {
        NanomachineController controller = controller(player);
        if (controller == null) {
            return 0;
        }
        List<Component> lines = controller.describe();
        if (lines.isEmpty()) {
            source.sendSuccess(() -> Component.literal("No behaviors are wired up."), false);
        }
        lines.forEach(line -> source.sendSuccess(() -> line, false));
        return lines.size();
    }

    private static int debug(CommandSourceStack source) throws CommandSyntaxException {
        NanomachineController controller = controller(source.getPlayerOrException());
        if (controller == null) {
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Debug configuration created, inputs to behaviors:"), false);
        List<Component> lines = controller.debug();
        lines.forEach(line -> source.sendSuccess(() -> line, false));
        return lines.size();
    }
}
