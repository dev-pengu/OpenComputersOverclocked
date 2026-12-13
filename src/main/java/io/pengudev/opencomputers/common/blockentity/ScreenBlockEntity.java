package io.pengudev.opencomputers.common.blockentity;

import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.SidedEnvironment;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.BlockEntityEnvironment;
import io.pengudev.opencomputers.common.block.KeyboardBlock;
import io.pengudev.opencomputers.common.block.ScreenBlock;
import io.pengudev.opencomputers.common.block.ScreenFrame;
import io.pengudev.opencomputers.common.block.ScreenMultiBlock;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.common.network.packet.TextBufferPacket;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.component.ScreenTextBuffer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class ScreenBlockEntity extends BlockEntityEnvironment implements SidedEnvironment, EnvironmentHost {

    private static final String TAG_BUFFER = "oc:buffer";

    private final ScreenTextBuffer buffer;
    private final ChangeTracker changes = new ChangeTracker(this);
    private boolean rolesApplied;

    public ScreenBlockEntity(BlockPos pos, BlockState state) {
        super(OCBlockEntities.SCREEN.get(), pos, state);
        int tier = state.getBlock() instanceof ScreenBlock block ? block.tier() : 0;
        buffer = new ScreenTextBuffer(this, tier);
        node = buffer.node();
        buffer.setInputNodes(this::layoutNodes);
    }

    public ScreenTextBuffer buffer() {
        return buffer;
    }

    public int tier() {
        return buffer.tier();
    }

    public Direction facing() {
        return Rotation.facing(getBlockState());
    }

    // ----------------------------------------------------------------------- //
    // Multi-block screens: the origin's buffer is the screen's, the others' are unused.

    /** The screen this block is part of, from the block states. */
    public ScreenMultiBlock.Layout layout() {
        ScreenMultiBlock.Layout layout = level == null ? null : ScreenMultiBlock.layout(level, worldPosition);
        return layout != null ? layout :
                new ScreenMultiBlock.Layout(worldPosition, 1, 1, ScreenFrame.of(getBlockState()));
    }

    public boolean isOrigin() {
        return layout().isOrigin(worldPosition);
    }

    /** The block entity of the screen's origin, whose buffer the screen shows. */
    public ScreenBlockEntity origin() {
        BlockPos origin = layout().origin();
        return level != null && level.getBlockEntity(origin) instanceof ScreenBlockEntity screen ? screen : this;
    }

    private List<Node> layoutNodes() {
        List<Node> nodes = new ArrayList<>();
        for (BlockPos pos : layout().blocks()) {
            if (level != null && level.getBlockEntity(pos) instanceof ScreenBlockEntity screen &&
                    screen.node() != null) {
                nodes.add(screen.node());
            }
        }
        return nodes;
    }

    /**
     * Called on the server when the layout changed: only the origin's buffer is visible to computers, and it's
     * told the screen's size. Other blocks' buffers are cleared.
     */
    public void onLayoutChanged(ScreenMultiBlock.Layout layout) {
        rolesApplied = true;
        if (!(buffer.node() instanceof Component component)) {
            return;
        }
        double screenCost = ConfigModules.get(PowerConfig.class).screenCost;
        if (layout.isOrigin(worldPosition)) {
            component.setVisibility(Visibility.Network);
            buffer.setAspectRatio(layout.width(), layout.height());
            buffer.setEnergyCostPerTick(screenCost * layout.width() * layout.height());
        } else {
            component.setVisibility(Visibility.None);
            buffer.setEnergyCostPerTick(screenCost);
            synchronized (buffer) {
                buffer.setAspectRatio(1, 1);
                buffer.setForegroundColor(0xFFFFFF, false);
                buffer.setBackgroundColor(0x000000, false);
                buffer.fill(0, 0, buffer.getWidth(), buffer.getHeight(), ' ');
            }
        }
    }

    /** Whether a keyboard is next to any block of the screen, so players can type on it. */
    public boolean hasKeyboard() {
        if (level == null) {
            return false;
        }
        for (BlockPos pos : layout().blocks()) {
            for (Direction side : Direction.values()) {
                if (level.getBlockState(pos.relative(side)).getBlock() instanceof KeyboardBlock) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public AABB getRenderBoundingBox() {
        ScreenMultiBlock.Layout layout = layout();
        if (!layout.isOrigin(worldPosition) || (layout.width() == 1 && layout.height() == 1)) {
            return super.getRenderBoundingBox();
        }
        return bounds();
    }

    /** The blocks of the whole multiblock screen this one is part of. */
    public AABB bounds() {
        ScreenMultiBlock.Layout layout = layout();
        BlockPos origin = layout.origin();
        BlockPos corner = layout.frame().offset(origin, layout.width() - 1, layout.height() - 1);
        return new AABB(origin).minmax(new AABB(corner));
    }

    private boolean isKeyboard(Direction side) {
        return level != null && level.isLoaded(worldPosition.relative(side)) &&
                level.getBlockEntity(worldPosition.relative(side)) instanceof KeyboardBlockEntity;
    }

    @Override
    public @Nullable Node sidedNode(Direction side) {
        return side != facing() || isKeyboard(side) ? node : null;
    }

    @Override
    public boolean canConnect(Direction side) {
        return side != facing();
    }

    // ----------------------------------------------------------------------- //

    public void serverTick() {
        super.serverTick();
        changes.apply();
        if (!rolesApplied && node != null && node.network() != null) {
            onLayoutChanged(layout());
        }
        buffer.update();
        byte[] operations = buffer.takePendingOperations();
        if (operations != null && level != null) {
            setChanged();
            NetworkService.sendToAllPlayersTrackingChunk(level.getChunkAt(worldPosition),
                    new TextBufferPacket(worldPosition, operations));
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        buffer.load(tag.getCompound(TAG_BUFFER));
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        CompoundTag bufferNbt = new CompoundTag();
        buffer.save(bufferNbt);
        tag.put(TAG_BUFFER, bufferNbt);
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        tag.put(TAG_BUFFER, buffer.saveClientState());
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        buffer.loadClientState(tag.getCompound(TAG_BUFFER));
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) {
            handleUpdateTag(packet.getTag());
        }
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
}
