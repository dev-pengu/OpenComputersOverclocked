package io.pengudev.opencomputers.common.blockentity;

import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.prefab.BlockEntityEnvironment;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.common.network.packet.BlockActivityPacket;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.server.component.Transposer;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

/** The transposer block: hosts the {@link Transposer} component. */
public class TransposerBlockEntity extends BlockEntityEnvironment implements EnvironmentHost, ActivityLight {

    private static final double ACTIVITY_DISTANCE = 64;

    private final Transposer transposer = new Transposer(this, false, this::sendActivity);

    public volatile long lastOperation;

    public TransposerBlockEntity(BlockPos pos, BlockState state) {
        super(OCBlockEntities.TRANSPOSER.get(), pos, state);
        node = transposer.node();
    }

    private void sendActivity() {
        if (level != null && !level.isClientSide()) {
            Vec3 center = Vec3.atCenterOf(worldPosition);
            NetworkService.sendToPlayersNearPoint(new PacketDistributor.TargetPoint(center.x, center.y, center.z,
                    ACTIVITY_DISTANCE, level.dimension()), new BlockActivityPacket(worldPosition));
        }
    }

    @Override
    public void onActivity() {
        lastOperation = System.currentTimeMillis();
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
        transposer.load(tag);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        transposer.save(tag);
    }
}
