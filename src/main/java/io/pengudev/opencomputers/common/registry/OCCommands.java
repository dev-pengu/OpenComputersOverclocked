package io.pengudev.opencomputers.common.registry;

import io.pengudev.opencomputers.server.command.*;

import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;

import com.mojang.brigadier.CommandDispatcher;

public class OCCommands {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext buildContext) {
        DebugWhitelistCommand.register(dispatcher);
        PreventDisassemblingCommand.register(dispatcher);
        SendDebugMessageCommand.register(dispatcher);
        SpawnComputerCommand.register(dispatcher);
        SpawnComputerCommand.register(dispatcher);
        NetworkProfilingCommand.register(dispatcher);
        WirelessRenderingCommand.register(dispatcher);
        NanomachinesCommand.register(dispatcher);
    }
}
