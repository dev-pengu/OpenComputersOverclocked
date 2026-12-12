package io.pengudev.opencomputers.integration.cofh;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.driver.SidedBlock;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.integration.vanilla.ManagedBlockEntityEnvironment;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import cofh.lib.api.control.ISecurable;

/** Security of CoFH blocks: their owner and who may use them. */
public final class DriverSecureTile implements SidedBlock {

    @Override
    public boolean worksWith(Level level, BlockPos pos, Direction side) {
        return level.getBlockEntity(pos) instanceof ISecurable securable && securable.isSecurable();
    }

    @Override
    public ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        return new Environment((ISecurable) level.getBlockEntity(pos));
    }

    public static final class Environment extends ManagedBlockEntityEnvironment<ISecurable> {

        public Environment(ISecurable securable) {
            super(securable, "secure_tile");
        }

        @Callback(doc = "function(name:string):boolean -- Returns whether the player with the given name can access the block. Friends and team access need the player to be online.")
        public Object[] canPlayerAccess(Context context, Arguments args) {
            String name = args.checkString(0);
            if (target.getAccess().isPublic()) {
                return new Object[] { true };
            }
            ServerPlayer player = target instanceof BlockEntity blockEntity && blockEntity.getLevel() != null &&
                    blockEntity.getLevel().getServer() != null ?
                            blockEntity.getLevel().getServer().getPlayerList().getPlayerByName(name) : null;
            if (player != null) {
                return new Object[] { target.canAccess(player) };
            }
            if (name.equalsIgnoreCase(target.getOwnerName())) {
                return new Object[] { true };
            }
            if (target.getAccess().isPrivate()) {
                return new Object[] { false };
            }
            return new Object[] { null, ErrorMessage.PLAYER_NOT_ONLINE };
        }

        @Callback(doc = "function():string -- Returns the type of the access: PUBLIC, PRIVATE, FRIENDS or TEAM.")
        public Object[] getAccess(Context context, Arguments args) {
            return new Object[] { target.getAccess().name() };
        }

        @Callback(doc = "function():string -- Returns the name of the owner.")
        public Object[] getOwnerName(Context context, Arguments args) {
            return new Object[] { target.getOwnerName() };
        }
    }
}
