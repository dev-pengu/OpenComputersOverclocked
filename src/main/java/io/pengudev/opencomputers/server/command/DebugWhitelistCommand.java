package io.pengudev.opencomputers.server.command;

import io.pengudev.opencomputers.server.debug.DebugCardAccess;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;

import java.util.function.BiConsumer;

/**
 * {@code /oc_debugWhitelist}: manages who may use debug cards when whitelisting is enabled. Anyone may revoke their
 * own cards; ops may also manage the list.
 */
public final class DebugWhitelistCommand {

    private DebugWhitelistCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("oc_debugWhitelist")
                .then(Commands.literal("revoke")
                        .executes(context -> withWhitelist(context,
                                (source, whitelist) -> revoke(source, whitelist, source.getTextName())))
                        .then(Commands.argument("player", StringArgumentType.word())
                                .requires(source -> source.hasPermission(2))
                                .executes(context -> withWhitelist(context,
                                        (source, whitelist) -> revoke(source, whitelist,
                                                StringArgumentType.getString(context,
                                                        "player"))))))
                .then(Commands.literal("list")
                        .requires(source -> source.hasPermission(2))
                        .executes(context -> withWhitelist(context, (source, whitelist) -> {
                            if (whitelist.players().isEmpty()) {
                                fail(source, "There are no currently whitelisted players.");
                            } else {
                                succeed(source, "Currently whitelisted players: " +
                                        String.join(", ", whitelist.players()));
                            }
                        })))
                .then(Commands.literal("add")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("player", StringArgumentType.word())
                                .executes(context -> withWhitelist(context, (source, whitelist) -> {
                                    whitelist.add(StringArgumentType.getString(context, "player"));
                                    succeed(source, "Player was added to whitelist.");
                                }))))
                .then(Commands.literal("remove")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("player", StringArgumentType.word())
                                .executes(context -> withWhitelist(context, (source, whitelist) -> {
                                    whitelist.remove(StringArgumentType.getString(context, "player"));
                                    succeed(source, "Player was removed from whitelist.");
                                })))));
    }

    private static int withWhitelist(CommandContext<CommandSourceStack> context,
                                     BiConsumer<CommandSourceStack, DebugCardAccess.Whitelist> action) {
        DebugCardAccess.Whitelist whitelist = DebugCardAccess.whitelistIfEnabled();
        if (whitelist == null) {
            fail(context.getSource(), "Debug card whitelisting is not enabled.");
            return 0;
        }
        action.accept(context.getSource(), whitelist);
        return 1;
    }

    private static void revoke(CommandSourceStack source, DebugCardAccess.Whitelist whitelist, String player) {
        if (whitelist.isWhitelisted(player)) {
            whitelist.invalidate(player);
            succeed(source, "All debug cards of " + player + " were invalidated.");
        } else {
            fail(source, player + " is not whitelisted to use debug cards.");
        }
    }

    private static void succeed(CommandSourceStack source, String message) {
        source.sendSuccess(() -> Component.literal(message).withStyle(ChatFormatting.GREEN), false);
    }

    private static void fail(CommandSourceStack source, String message) {
        source.sendFailure(Component.literal(message));
    }
}
