package io.pengudev.opencomputers.common.blockentity;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.BlockEntityEnvironment;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;

/**
 * The capacitor: stores energy for its network. It stores more for each capacitor next to it, and half that for
 * each one two blocks away, in a straight line.
 */
public class CapacitorBlockEntity extends BlockEntityEnvironment implements DeviceInfo {

    private int lastComparatorOutput = -1;

    public CapacitorBlockEntity(BlockPos pos, BlockState state) {
        this(OCBlockEntities.CAPACITOR.get(), pos, state);
    }

    protected CapacitorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        node = NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network).withConnector(maxCapacity()).create();
    }

    protected static double maxCapacity() {
        PowerConfig config = ConfigModules.get(PowerConfig.class);
        return config.capacitorBuffer + config.capacitorAdjacencyBonus * 9;
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return Map.of(
                DeviceAttribute.Class, DeviceClass.Power,
                DeviceAttribute.Description, "Battery",
                DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                DeviceAttribute.Product, "CapBank3x",
                DeviceAttribute.Capacity, String.valueOf(maxCapacity()));
    }

    @Override
    public void serverTick() {
        super.serverTick();
        if (level.getGameTime() % 10 == 0) {
            int output = comparatorOutput();
            if (output != lastComparatorOutput) {
                lastComparatorOutput = output;
                level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
            }
        }
    }

    public int comparatorOutput() {
        if (node instanceof Connector connector && connector.localBufferSize() > 0) {
            return (int) Math.round(15 * connector.localBuffer() / connector.localBufferSize());
        }
        return 0;
    }

    @Override
    public void onConnect(Node node) {
        super.onConnect(node);
        if (node == this.node) {
            recomputeCapacity(true);
        }
    }

    @Override
    public void onDisconnect(Node node) {}

    @Override
    public void onMessage(Message message) {}

    public void recomputeCapacity(boolean updateSecondNeighbors) {
        if (level == null || level.isClientSide() || !(node instanceof Connector connector)) {
            return;
        }
        PowerConfig config = ConfigModules.get(PowerConfig.class);
        double capacity = config.capacitorBuffer;
        for (Direction side : Direction.values()) {
            if (isCapacitor(worldPosition.relative(side))) {
                capacity += config.capacitorAdjacencyBonus;
            }
            BlockPos second = worldPosition.relative(side, 2);
            if (isCapacitor(second)) {
                capacity += config.capacitorAdjacencyBonus / 2;
                if (updateSecondNeighbors && level.getBlockEntity(second) instanceof CapacitorBlockEntity other) {
                    other.recomputeCapacity(false);
                }
            }
        }
        connector.setLocalBufferSize(capacity);
    }

    private boolean isCapacitor(BlockPos pos) {
        return level.isLoaded(pos) && level.getBlockEntity(pos) instanceof CapacitorBlockEntity other &&
                !other.isRemoved();
    }
}
