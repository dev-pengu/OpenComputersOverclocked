package io.pengudev.opencomputers.server.command;

import io.pengudev.opencomputers.server.network.DebugNetwork;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import java.util.Optional;

/**
 * {@code /oc_sendDebugMessage <address> [message...]} (also {@code /oc_sdbg}): sends a message to the debug card with
 * the address, which fires a {@code debug_message} signal on its computer, the sender being the command's source
 * (e.g. the player's name). Each word of the message is a value of its own. For ops.
 */
public final class SendDebugMessageCommand {

    private SendDebugMessageCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        for (String name : new String[] { "oc_sendDebugMessage", "oc_sdbg" }) {
            dispatcher.register(command(name));
        }
    }

    private static LiteralArgumentBuilder<CommandSourceStack> command(String name) {
        return Commands.literal(name)
                .requires(source -> source.hasPermission(2))
                .then(Commands.argument("address", StringArgumentType.word())
                        .executes(context -> send(context.getSource(),
                                StringArgumentType.getString(context, "address"), ""))
                        .then(Commands.argument("message", StringArgumentType.greedyString())
                                .executes(context -> send(context.getSource(),
                                        StringArgumentType.getString(context, "address"),
                                        StringArgumentType.getString(context, "message")))));
    }

    private static int send(CommandSourceStack source, String address, String message) {
        Optional<DebugNetwork.DebugNode> endpoint = DebugNetwork.getEndpoint(address);
        if (endpoint.isEmpty()) {
            source.sendFailure(Component.literal("No debug card with address " + address + "."));
            return 0;
        }
        Object[] data = message.isBlank() ? new Object[0] : message.trim().split("\\s+");
        endpoint.get().receivePacket(NetworkAPIImpl.INSTANCE.newPacket(source.getTextName(), address, 0, data));
        return 1;
    }
}
