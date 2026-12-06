package io.pengudev.opencomputers.common.blockentity;

import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.SidedEnvironment;
import io.pengudev.opencomputers.api.prefab.BlockEntityEnvironment;
import io.pengudev.opencomputers.common.block.KeyboardBlock;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.server.component.Keyboard;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

public class KeyboardBlockEntity extends BlockEntityEnvironment implements SidedEnvironment, EnvironmentHost {

    private static final String TAG_KEYBOARD = "oc:keyboard";

    private final Keyboard keyboard;
    private final ChangeTracker changes = new ChangeTracker(this);

    public KeyboardBlockEntity(BlockPos pos, BlockState state) {
        super(OCBlockEntities.KEYBOARD.get(), pos, state);
        keyboard = new Keyboard(this);
        node = keyboard.node();
    }

    public Keyboard keyboard() {
        return keyboard;
    }

    private Direction facing() {
        return getBlockState().hasProperty(KeyboardBlock.FACING) ? getBlockState().getValue(KeyboardBlock.FACING) :
                Direction.UP;
    }

    @Override
    public @Nullable Node sidedNode(Direction side) {
        return side != facing() ? node : null;
    }

    @Override
    public boolean canConnect(Direction side) {
        return side != facing();
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        keyboard.load(tag.getCompound(TAG_KEYBOARD));
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        CompoundTag keyboardNbt = new CompoundTag();
        keyboard.save(keyboardNbt);
        tag.put(TAG_KEYBOARD, keyboardNbt);
    }

    // ----------------------------------------------------------------------- //
    // EnvironmentHost

    @Override
    public Level level() {
        return level;
    }

    @Override
    public double xPosition() {
        return worldPosition.getX() + 0.5;
    }

    @Override
    public double yPosition() {
        return worldPosition.getY() + 0.5;
    }

    @Override
    public double zPosition() {
        return worldPosition.getZ() + 0.5;
    }

    @Override
    public void markDirty() {
        changes.markChanged();
    }

    @Override
    public void serverTick() {
        super.serverTick();
        changes.apply();
    }
}
