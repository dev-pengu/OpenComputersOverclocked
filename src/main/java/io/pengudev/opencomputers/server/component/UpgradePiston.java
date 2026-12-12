package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.internal.Rotatable;
import io.pengudev.opencomputers.api.internal.Tablet;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.piston.MovingPistonBlock;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gameevent.GameEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The {@code piston} component of piston upgrades: pushes the blocks next to the device like a piston would, without
 * a piston head, and without moving entities.
 */
public class UpgradePiston extends ManagedEnvironment implements DeviceInfo {

    private final EnvironmentHost host;
    private final Rotatable rotatable;

    public <T extends EnvironmentHost & Rotatable> UpgradePiston(T host) {
        this.host = host;
        this.rotatable = host;
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network)
                .withComponent("piston")
                .withConnector()
                .create());
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return Map.of(
                DeviceAttribute.Class, DeviceClass.Generic,
                DeviceAttribute.Description, "Piston upgrade",
                DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                DeviceAttribute.Product, "Displacer II+");
    }

    private BlockPos pushOrigin(Direction side) {
        BlockPos pos = BlockPos.containing(host.xPosition(), host.yPosition(), host.zPosition());
        if (side == Direction.DOWN && host instanceof Tablet tablet && tablet.player().getEyeHeight() > 1) {
            return pos.below();
        }
        return pos;
    }

    @Callback(doc = "function([side:number]):boolean -- Tries to push the block on the specified side of the container of the upgrade. Defaults to front.")
    public Object[] push(Context context, Arguments args) {
        int localSide = args.optInteger(0, Direction.SOUTH.get3DDataValue());
        if (localSide < 0 || localSide > 5) {
            throw new IllegalArgumentException(ErrorMessage.INVALID_SIDE);
        }
        Direction side = rotatable.toGlobal(Direction.from3DDataValue(localSide));
        Level level = host.level();
        if (level == null) {
            return new Object[] { false };
        }
        BlockPos origin = pushOrigin(side);
        if (level.isEmptyBlock(origin.relative(side)) ||
                !(node() instanceof Connector connector) ||
                !connector.tryChangeBuffer(-ConfigModules.get(PowerConfig.class).pistonCost)) {
            return new Object[] { false };
        }
        if (!push(level, origin, side)) {
            connector.changeBuffer(ConfigModules.get(PowerConfig.class).pistonCost);
            return new Object[] { false };
        }
        level.playSound(null, host.xPosition(), host.yPosition(), host.zPosition(), SoundEvents.PISTON_EXTEND,
                SoundSource.BLOCKS, 0.5f, level.random.nextFloat() * 0.25f + 0.6f);
        context.pause(0.5);
        return new Object[] { true };
    }

    /**
     * Moves the blocks in front of the origin one block in the direction, like vanilla pistons do when they extend
     * (see {@code PistonBaseBlock.moveBlocks}), without placing a piston head.
     */
    static boolean push(Level level, BlockPos origin, Direction direction) {
        PistonStructureResolver resolver = new PistonStructureResolver(level, origin, direction, true);
        if (!resolver.resolve()) {
            return false;
        }
        Map<BlockPos, BlockState> vacated = new HashMap<>();
        List<BlockPos> toPush = resolver.getToPush();
        List<BlockState> pushedStates = new ArrayList<>();
        for (BlockPos pos : toPush) {
            BlockState state = level.getBlockState(pos);
            pushedStates.add(state);
            vacated.put(pos, state);
        }
        List<BlockPos> toDestroy = resolver.getToDestroy();
        BlockState[] affected = new BlockState[toPush.size() + toDestroy.size()];
        int index = 0;
        for (int i = toDestroy.size() - 1; i >= 0; i--) {
            BlockPos pos = toDestroy.get(i);
            BlockState state = level.getBlockState(pos);
            BlockEntity blockEntity = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;
            Block.dropResources(state, level, pos, blockEntity);
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 18);
            level.gameEvent(GameEvent.BLOCK_DESTROY, pos, GameEvent.Context.of(state));
            if (!state.is(BlockTags.FIRE)) {
                level.addDestroyBlockEffect(pos, state);
            }
            affected[index++] = state;
        }
        for (int i = toPush.size() - 1; i >= 0; i--) {
            BlockPos pos = toPush.get(i);
            BlockState state = level.getBlockState(pos);
            BlockPos target = pos.relative(direction);
            vacated.remove(target);
            BlockState moving = Blocks.MOVING_PISTON.defaultBlockState()
                    .setValue(BlockStateProperties.FACING, direction);
            level.setBlock(target, moving, 68);
            level.setBlockEntity(MovingPistonBlock.newMovingBlockEntity(target, moving, pushedStates.get(i), direction,
                    true, false));
            affected[index++] = state;
        }
        BlockState air = Blocks.AIR.defaultBlockState();
        for (BlockPos pos : vacated.keySet()) {
            level.setBlock(pos, air, 82);
        }
        for (Map.Entry<BlockPos, BlockState> entry : vacated.entrySet()) {
            entry.getValue().updateIndirectNeighbourShapes(level, entry.getKey(), 2);
            air.updateNeighbourShapes(level, entry.getKey(), 2);
            air.updateIndirectNeighbourShapes(level, entry.getKey(), 2);
        }
        index = 0;
        for (int i = toDestroy.size() - 1; i >= 0; i--) {
            BlockState state = affected[index++];
            BlockPos pos = toDestroy.get(i);
            state.updateIndirectNeighbourShapes(level, pos, 2);
            level.updateNeighborsAt(pos, state.getBlock());
        }
        for (int i = toPush.size() - 1; i >= 0; i--) {
            level.updateNeighborsAt(toPush.get(i), affected[index++].getBlock());
        }
        return true;
    }
}
