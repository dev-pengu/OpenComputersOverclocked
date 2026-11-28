package io.pengudev.opencomputers.server.command;

import io.pengudev.opencomputers.server.network.WirelessNetworkDebug;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

/**
 * {@code /oc_renderWirelessNetwork [enabled]} (also {@code /oc_wlan}): outlines the wireless endpoints around the
 * player, through walls; see {@link WirelessNetworkDebug}. Toggles without an argument. Per player, for ops.
 */
public final class WirelessRenderingCommand {

    private WirelessRenderingCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        for (String name : new String[] { "oc_renderWirelessNetwork", "oc_wlan" }) {
            dispatcher.register(Commands.literal(name)
                    .requires(source -> source.hasPermission(2))
                    .executes(context -> {
                        ServerPlayer player = context.getSource().getPlayerOrException();
                        return set(context.getSource(), player, !WirelessNetworkDebug.isEnabled(player));
                    })
                    .then(Commands.argument("enabled", BoolArgumentType.bool())
                            .executes(context -> set(context.getSource(),
                                    context.getSource().getPlayerOrException(),
                                    BoolArgumentType.getBool(context, "enabled")))));
        }
    }

    private static int set(CommandSourceStack source, ServerPlayer player, boolean enabled)
                                                                                            throws CommandSyntaxException {
        WirelessNetworkDebug.setEnabled(player, enabled);
        source.sendSuccess(() -> Component.literal(enabled ?
                "Showing wireless endpoints: red for blocks, cyan for drones, tablets and the like." :
                "No longer showing wireless endpoints."), false);
        return 1;
    }
}
