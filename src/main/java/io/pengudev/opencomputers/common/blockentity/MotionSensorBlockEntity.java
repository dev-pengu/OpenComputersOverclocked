package io.pengudev.opencomputers.common.blockentity;

import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.prefab.BlockEntityEnvironment;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.server.component.MotionSensor;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** The motion sensor block: hosts the {@link MotionSensor} component, for the computers in its network. */
public class MotionSensorBlockEntity extends BlockEntityEnvironment implements EnvironmentHost {

    private final MotionSensor sensor = new MotionSensor(this);

    public MotionSensorBlockEntity(BlockPos pos, BlockState state) {
        super(OCBlockEntities.MOTION_SENSOR.get(), pos, state);
        node = sensor.node();
    }

    @Override
    public void serverTick() {
        super.serverTick();
        sensor.update();
    }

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
        if (level != null && level.getServer() != null) {
            level.getServer().execute(this::setChanged);
        }
    }

    @Override
    public void onConnect(Node node) {}

    @Override
    public void onDisconnect(Node node) {}

    @Override
    public void onMessage(Message message) {}

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        sensor.load(tag);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        sensor.save(tag);
    }
}
