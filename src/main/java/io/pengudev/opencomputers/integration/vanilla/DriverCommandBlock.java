package io.pengudev.opencomputers.integration.vanilla;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.driver.NamedBlock;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.api.prefab.DriverSidedBlockEntity;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.IntegrationConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BaseCommandBlock;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.CommandBlockEntity;

public final class DriverCommandBlock extends DriverSidedBlockEntity {

    @Override
    public Class<?> getBlockEntityClass() {
        return CommandBlockEntity.class;
    }

    @Override
    public boolean worksWith(Level level, BlockPos pos, Direction side) {
        return ConfigModules.get(IntegrationConfig.class).enableCommandBlockDriver &&
                super.worksWith(level, pos, side);
    }

    @Override
    public ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        return new Environment((CommandBlockEntity) level.getBlockEntity(pos));
    }

    public static final class Environment extends ManagedBlockEntityEnvironment<CommandBlockEntity>
                                          implements NamedBlock {

        public Environment(CommandBlockEntity commandBlock) {
            super(commandBlock, "command_block");
        }

        @Override
        public String preferredName() {
            return "command_block";
        }

        @Callback(direct = true, doc = "function():string -- Get the command currently set in this command block.")
        public Object[] getCommand(Context context, Arguments args) {
            return new Object[] { target.getCommandBlock().getCommand() };
        }

        @Callback(doc = "function(value:string) -- Set the specified command for the command block.")
        public Object[] setCommand(Context context, Arguments args) {
            target.getCommandBlock().setCommand(args.checkString(0));
            target.setChanged();
            Level level = target.getLevel();
            if (level != null) {
                level.sendBlockUpdated(target.getBlockPos(), target.getBlockState(), target.getBlockState(),
                        Block.UPDATE_ALL);
            }
            return new Object[] { true };
        }

        @Callback(doc = "function():number -- Execute the currently set command. This has a slight delay to allow the command block to properly update.")
        public Object[] executeCommand(Context context, Arguments args) {
            context.pause(0.1);
            Level level = target.getLevel();
            if (level == null || level.getServer() == null || !level.getServer().isCommandBlockEnabled()) {
                return new Object[] { null, ErrorMessage.COMMAND_BLOCKS_DISABLED };
            }
            BaseCommandBlock commandBlock = target.getCommandBlock();
            commandBlock.performCommand(level);
            return new Object[] { commandBlock.getSuccessCount(), commandBlock.getLastOutput().getString() };
        }
    }
}
