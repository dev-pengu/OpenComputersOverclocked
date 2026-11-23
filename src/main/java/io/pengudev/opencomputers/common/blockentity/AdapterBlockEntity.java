package io.pengudev.opencomputers.common.blockentity;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.driver.Item;
import io.pengudev.opencomputers.api.driver.SidedBlock;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.internal.Adapter;
import io.pengudev.opencomputers.api.network.Analyzable;
import io.pengudev.opencomputers.api.network.Environment;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.SidedEnvironment;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.common.block.AdapterBlock;
import io.pengudev.opencomputers.common.menu.AdapterMenu;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.server.driver.CompoundBlockEnvironment;
import io.pengudev.opencomputers.server.driver.DriverRegistry;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class AdapterBlockEntity extends ComponentInventoryBlockEntity implements Adapter, Analyzable, DeviceInfo,
                                MenuProvider {

    private static final String TAG_BLOCKS = "oc:adapter.blocks";

    private static final Map<String, String> DEVICE_INFO = Map.of(
            DeviceAttribute.Class, DeviceClass.Bus,
            DeviceAttribute.Description, "Adapter",
            DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
            DeviceAttribute.Product, "Multiplug Ext.1");

    private record BlockData(String name, CompoundTag data) {}

    private final ManagedEnvironment[] blocks = new ManagedEnvironment[6];
    private final SidedBlock[] drivers = new SidedBlock[6];
    private final BlockData[] blocksData = new BlockData[6];

    public AdapterBlockEntity(BlockPos pos, BlockState state) {
        super(OCBlockEntities.ADAPTER.get(), pos, state, 1);
        node = NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network).create();
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return DEVICE_INFO;
    }

    @Override
    public void serverTick() {
        super.serverTick();
        for (ManagedEnvironment block : blocks) {
            if (block != null && block.canUpdate()) {
                try {
                    block.update();
                } catch (RuntimeException e) {
                    OpenComputers.log().warn("Error updating the environment of a block next to an adapter.", e);
                }
            }
        }
        updateComponents();
    }

    public boolean isSideOpen(Direction side) {
        return AdapterBlock.isOpen(getBlockState(), side);
    }

    // ----------------------------------------------------------------------- //

    public void neighborChanged(Direction side) {
        if (node == null || node.network() == null || level == null || level.isClientSide()) {
            return;
        }
        BlockPos pos = worldPosition.relative(side);
        if (!level.isLoaded(pos)) {
            return;
        }
        int index = side.get3DDataValue();
        BlockEntity blockEntity = level.getBlockEntity(pos);
        boolean isEnvironment = blockEntity instanceof Environment || blockEntity instanceof SidedEnvironment;
        SidedBlock driver = isSideOpen(side) && !isEnvironment ?
                DriverRegistry.INSTANCE.driverFor(level, pos, side.getOpposite()) : null;
        if (driver != null && driver.equals(drivers[index]) && blocks[index] != null) {
            return;
        }
        if (blocks[index] != null) {
            remove(index, driver == null);
            if (driver != null) {
                blocksData[index] = null;
            }
        }
        if (driver == null) {
            return;
        }
        ManagedEnvironment environment = driver.createEnvironment(level, pos, side.getOpposite());
        if (environment == null) {
            return;
        }
        String name = nameOf(environment);
        if (blocksData[index] != null && blocksData[index].name().equals(name)) {
            environment.load(blocksData[index].data());
        }
        blocks[index] = environment;
        drivers[index] = driver;
        blocksData[index] = new BlockData(name, new CompoundTag());
        node.connect(environment.node());
    }

    public void neighborChanged() {
        for (Direction side : Direction.values()) {
            neighborChanged(side);
        }
    }

    private void remove(int index, boolean keepState) {
        ManagedEnvironment environment = blocks[index];
        blocks[index] = null;
        drivers[index] = null;
        if (environment.node() != null) {
            if (node != null) {
                node.disconnect(environment.node());
            }
            if (keepState && blocksData[index] != null) {
                environment.save(blocksData[index].data());
            }
            environment.node().remove();
        }
    }

    private static String nameOf(ManagedEnvironment environment) {
        if (environment instanceof CompoundBlockEnvironment compound) {
            return compound.environments().stream().map(e -> e.getClass().getName())
                    .collect(Collectors.joining(","));
        }
        return environment.getClass().getName();
    }

    @Override
    public void onConnect(Node node) {
        super.onConnect(node);
        if (node == this.node) {
            neighborChanged();
        }
    }

    @Override
    public void onDisconnect(Node node) {
        super.onDisconnect(node);
        if (node == this.node) {
            for (int i = 0; i < blocks.length; i++) {
                if (blocks[i] != null) {
                    remove(i, true);
                }
            }
        }
    }

    @Override
    public Node[] onAnalyze(ItemStack analyzer, UseOnContext context) {
        List<Node> nodes = new ArrayList<>();
        for (ManagedEnvironment block : blocks) {
            if (block != null && block.node() != null) {
                nodes.add(block.node());
            }
        }
        ManagedEnvironment upgrade = component(0);
        if (upgrade != null && upgrade.node() != null) {
            nodes.add(upgrade.node());
        }
        return nodes.toArray(Node[]::new);
    }

    // ----------------------------------------------------------------------- //

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        Item driver = driverFor(stack);
        return slot == 0 && driver != null && driver.slot(stack) == Slot.OCSlot.Upgrade;
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        ListTag list = tag.getList(TAG_BLOCKS, Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(list.size(), blocksData.length); i++) {
            CompoundTag block = list.getCompound(i);
            blocksData[i] = block.contains("name") && block.contains("data") ?
                    new BlockData(block.getString("name"), block.getCompound("data")) : null;
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ListTag list = new ListTag();
        for (int i = 0; i < blocks.length; i++) {
            CompoundTag block = new CompoundTag();
            BlockData data = blocksData[i];
            if (data != null) {
                if (blocks[i] != null) {
                    blocks[i].save(data.data());
                }
                block.putString("name", data.name());
                block.put("data", data.data());
            }
            list.add(block);
        }
        tag.put(TAG_BLOCKS, list);
    }

    @Override
    public net.minecraft.network.chat.Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new AdapterMenu(id, inventory, this);
    }

    @Nullable
    ManagedEnvironment block(Direction side) {
        return blocks[side.get3DDataValue()];
    }
}
