package io.pengudev.opencomputers.server.command;

import io.pengudev.opencomputers.common.network.NetworkService;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;

/**
 * {@code /oc_profileNetwork [enabled]} (also {@code /oc_pn}): logs every packet the mod sends, with its size and where
 * it's going, to the log. Toggles without an argument. For ops of level 3.
 */
public final class NetworkProfilingCommand {

    private NetworkProfilingCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        for (String name : new String[] { "oc_profileNetwork", "oc_pn" }) {
            dispatcher.register(Commands.literal(name)
                    .requires(source -> source.hasPermission(3))
                    .executes(context -> set(context.getSource(), !NetworkService.isProfiling()))
                    .then(Commands.argument("enabled", BoolArgumentType.bool())
                            .executes(context -> set(context.getSource(),
                                    BoolArgumentType.getBool(context, "enabled")))));
        }
    }

    private static int set(CommandSourceStack source, boolean enabled) {
        NetworkService.setProfiling(enabled);
        source.sendSuccess(() -> Component.literal(enabled ?
                "Network profiling enabled, packets are logged to the server log." :
                "Network profiling disabled."), true);
        return 1;
    }
}
