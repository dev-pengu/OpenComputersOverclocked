package io.pengudev.opencomputers.common.blockentity;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.SidedEnvironment;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.BlockEntityEnvironment;
import io.pengudev.opencomputers.common.block.NetSplitterBlock;
import io.pengudev.opencomputers.common.redstone.RedstoneSides;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * The net splitter: a connector whose sides can be opened and closed, with a wrench or by computers through its
 * {@code net_splitter} component. A redstone signal on any side inverts all of them. Sides start closed.
 */
public class NetSplitterBlockEntity extends BlockEntityEnvironment implements SidedEnvironment, DeviceInfo {

    private static final String TAG_OPEN_SIDES = "oc:openSides";
    private static final String TAG_INVERTED = "oc:isInverted";

    private static final Map<String, String> DEVICE_INFO = Map.of(
            DeviceAttribute.Class, DeviceClass.Network,
            DeviceAttribute.Description, "Ethernet controller",
            DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
            DeviceAttribute.Product, "NetSplits",
            DeviceAttribute.Version, "1.0",
            DeviceAttribute.Width, "6");

    private final boolean[] openSides = new boolean[6];
    private boolean inverted;
    private final RedstoneSides redstone = new RedstoneSides(this, change -> onRedstoneChanged());

    public NetSplitterBlockEntity(BlockPos pos, BlockState state) {
        super(OCBlockEntities.NET_SPLITTER.get(), pos, state);
        node = NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network)
                .withComponent("net_splitter", Visibility.Network)
                .create();
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return DEVICE_INFO;
    }

    @Override
    public void serverTick() {
        super.serverTick();
        redstone.tick();
    }

    public void checkRedstoneInputChanged() {
        redstone.checkInputChanged();
    }

    public boolean isSideOpen(Direction side) {
        return openSides[side.get3DDataValue()] != inverted;
    }

    public void setSideOpen(Direction side, boolean open) {
        if (openSides[side.get3DDataValue()] != open) {
            openSides[side.get3DDataValue()] = open;
            onSidesChanged(SoundEvents.PISTON_EXTEND);
        }
    }

    public void toggleSide(Direction side) {
        setSideOpen(side, !openSides[side.get3DDataValue()]);
    }

    private boolean setSide(Direction side, boolean open) {
        boolean previous = isSideOpen(side);
        setSideOpen(side, inverted != open);
        return previous != open;
    }

    private void onRedstoneChanged() {
        boolean powered = false;
        for (Direction side : Direction.values()) {
            powered |= redstone.getInput(side) > 0;
        }
        if (powered != inverted) {
            inverted = powered;
            onSidesChanged(SoundEvents.PISTON_CONTRACT);
        }
    }

    private void onSidesChanged(SoundEvent sound) {
        setChanged();
        if (level == null || level.isClientSide()) {
            return;
        }
        node.remove();
        NetworkAPIImpl.INSTANCE.joinOrCreateNetwork(this);
        BlockState state = getBlockState();
        for (Direction side : Direction.values()) {
            state = state.setValue(NetSplitterBlock.open(side), isSideOpen(side));
        }
        if (state != getBlockState()) {
            level.setBlock(worldPosition, state, Block.UPDATE_ALL);
        }
        level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, 0.5f,
                level.getRandom().nextFloat() * 0.25f + 0.7f);
    }

    // ----------------------------------------------------------------------- //

    @Override
    public @Nullable Node sidedNode(Direction side) {
        return isSideOpen(side) ? node : null;
    }

    @Override
    public boolean canConnect(Direction side) {
        return isSideOpen(side);
    }

    private Map<Integer, Boolean> currentStatus() {
        Map<Integer, Boolean> sides = new HashMap<>();
        for (Direction side : Direction.values()) {
            sides.put(side.get3DDataValue(), isSideOpen(side));
        }
        return sides;
    }

    @Callback(doc = "function(settings:table):table -- set open state (true/false) of all sides in an array; index by direction. Returns previous states")
    public Object[] setSides(Context context, Arguments args) {
        Map<?, ?> settings = args.checkTable(0);
        Map<Integer, Boolean> previous = currentStatus();
        for (Direction side : Direction.values()) {
            Object value = null;
            for (Map.Entry<?, ?> entry : settings.entrySet()) {
                if (entry.getKey() instanceof Number key && key.intValue() == side.get3DDataValue()) {
                    value = entry.getValue();
                }
            }
            setSide(side, value instanceof Boolean open && open);
        }
        return new Object[] { previous };
    }

    @Callback(direct = true,
              doc = "function():table -- Returns current open/close state of all sides in an array, indexed by direction.")
    public Object[] getSides(Context context, Arguments args) {
        return new Object[] { currentStatus() };
    }

    private Object[] setSide(Arguments args, boolean open) {
        int side = args.checkInteger(0);
        if (side < 0 || side > 5) {
            return new Object[] { null, ErrorMessage.INVALID_DIRECTION };
        }
        return new Object[] { setSide(Direction.from3DDataValue(side), open) };
    }

    @Callback(doc = "function(side: number):boolean -- Open the side, returns true if it changed to open.")
    public Object[] open(Context context, Arguments args) {
        return setSide(args, true);
    }

    @Callback(doc = "function(side: number):boolean -- Close the side, returns true if it changed to close.")
    public Object[] close(Context context, Arguments args) {
        return setSide(args, false);
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        byte sides = tag.getByte(TAG_OPEN_SIDES);
        for (int i = 0; i < 6; i++) {
            openSides[i] = (sides & (1 << i)) != 0;
        }
        inverted = tag.getBoolean(TAG_INVERTED);
        redstone.load(tag);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        byte sides = 0;
        for (int i = 0; i < 6; i++) {
            if (openSides[i]) {
                sides |= (byte) (1 << i);
            }
        }
        tag.putByte(TAG_OPEN_SIDES, sides);
        tag.putBoolean(TAG_INVERTED, inverted);
        redstone.save(tag);
    }
}
