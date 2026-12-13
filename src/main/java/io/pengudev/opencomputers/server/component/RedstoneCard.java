package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.common.redstone.RedstoneAware;
import io.pengudev.opencomputers.common.redstone.RedstoneChangedEventArgs;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ComputerConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The {@code redstone} component of a redstone card: reads and sets the redstone signals on the sides of its host,
 * and signals {@code redstone_changed} when an input changes. A wake-up threshold starts the computer when an
 * input rises to it.
 * <p>
 * Sides are local to the host, like OpenOS's {@code sides}: 0 bottom, 1 top, 2 back, 3 front, 4 right, 5 left.
 * <p>
 * See {@link AdvancedRedstoneCard} for tier two's bundled and wireless redstone and redstone links.
 */
public class RedstoneCard extends ManagedEnvironment implements DeviceInfo {

    /** The side of wireless redstone's changes (the original's {@code ForgeDirection.UNKNOWN}). */
    public static final int WIRELESS_SIDE = 6;
    /** The side of redstone links' changes. */
    public static final int LINK_SIDE = 7;

    private static final Map<String, String> DEVICE_INFO = Map.of(
            DeviceAttribute.Class, DeviceClass.Communication,
            DeviceAttribute.Description, "Redstone controller",
            DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
            DeviceAttribute.Product, "Rs100-V",
            DeviceAttribute.Capacity, "16",
            DeviceAttribute.Width, "1");

    protected final RedstoneAware redstone;
    /** Whether this is the redstone I/O block's, which is a component for, and wakes, the whole network. */
    private final boolean block;
    private int wakeThreshold;

    public RedstoneCard(RedstoneAware redstone) {
        this(redstone, false);
    }

    public RedstoneCard(RedstoneAware redstone, boolean block) {
        this.redstone = redstone;
        this.block = block;
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network)
                .withComponent("redstone", block ? Visibility.Network : Visibility.Neighbors)
                .create());
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return DEVICE_INFO;
    }

    // ----------------------------------------------------------------------- //

    @Callback(direct = true,
              doc = "function([side:number]):number or table -- Get the redstone input (all sides, or optionally on the specified side)")
    public Object[] getInput(Context context, Arguments args) {
        if (args.count() == 1) {
            return new Object[] { redstone.getInput(checkSide(args, 0)) };
        }
        Map<Integer, Integer> values = new HashMap<>();
        for (Direction side : Direction.values()) {
            values.put(side.get3DDataValue(), redstone.getInput(side));
        }
        return new Object[] { values };
    }

    @Callback(direct = true,
              doc = "function([side:number]):number or table -- Get the redstone output (all sides, or optionally on the specified side)")
    public Object[] getOutput(Context context, Arguments args) {
        if (args.count() == 1) {
            return new Object[] { redstone.getOutput(checkSide(args, 0)) };
        }
        return new Object[] { outputs() };
    }

    private Map<Integer, Integer> outputs() {
        Map<Integer, Integer> values = new HashMap<>();
        for (Direction side : Direction.values()) {
            values.put(side.get3DDataValue(), redstone.getOutput(side));
        }
        return values;
    }

    @Callback(doc = "function([side:number, ]value:number or table):number or table --  Set the redstone output (all sides, or optionally on the specified side). Returns previous values")
    public Object[] setOutput(Context context, Arguments args) throws Exception {
        Object previous;
        boolean changed = false;
        if (args.count() == 2) {
            Direction side = checkSide(args, 0);
            previous = redstone.getOutput(side);
            changed = redstone.setOutput(side, clamp(args.checkInteger(1)));
        } else if (args.count() == 1) {
            previous = outputs();
            for (Map.Entry<?, ?> entry : ((Map<?, ?>) args.checkTable(0)).entrySet()) {
                if (entry.getKey() instanceof Number key && entry.getValue() instanceof Number value) {
                    int index = key.intValue();
                    if (index >= 0 && index < 6) {
                        changed |= redstone.setOutput(Direction.from3DDataValue(index), clamp(value.intValue()));
                    }
                }
            }
        } else {
            throw new Exception("invalid number of arguments, expected 1 or 2");
        }
        double delay = ConfigModules.get(ComputerConfig.class).redstoneDelay;
        if (changed && delay > 0) {
            context.pause(delay);
        }
        return new Object[] { previous };
    }

    @Callback(doc = "function(side:number):number -- Get the comparator input on the specified side.")
    public Object[] getComparatorInput(Context context, Arguments args) {
        Direction side = redstone.toGlobal(checkSide(args, 0));
        Level level = redstone.level();
        BlockPos pos = redstone.redstonePosition().relative(side);
        if (level == null || !level.isLoaded(pos)) {
            return new Object[] { 0 };
        }
        BlockState state = level.getBlockState(pos);
        return new Object[] { state.hasAnalogOutputSignal() ? state.getAnalogOutputSignal(level, pos) : 0 };
    }

    @Callback(direct = true, doc = "function():number -- Get the current wake-up threshold.")
    public synchronized Object[] getWakeThreshold(Context context, Arguments args) {
        return new Object[] { wakeThreshold };
    }

    @Callback(doc = "function(threshold:number):number -- Set the wake-up threshold.")
    public synchronized Object[] setWakeThreshold(Context context, Arguments args) {
        int old = wakeThreshold;
        wakeThreshold = args.checkInteger(0);
        return new Object[] { old };
    }

    protected static Direction checkSide(Arguments args, int index) {
        int side = args.checkInteger(index);
        if (side < 0 || side > 5) {
            throw new IllegalArgumentException(ErrorMessage.INVALID_SIDE);
        }
        return Direction.from3DDataValue(side);
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(15, value));
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void onMessage(Message message) {
        super.onMessage(message);
        if (message.name().equals("redstone.changed") && message.data().length == 1 &&
                message.data()[0] instanceof RedstoneChangedEventArgs change) {
            onRedstoneChanged(change);
        }
    }

    public void onRedstoneChanged(RedstoneChangedEventArgs change) {
        signalChange(change.side().get3DDataValue(), change.oldValue(), change.newValue(), change.color());
    }

    public void signalChange(int side, int oldValue, int newValue, int color) {
        Node node = node();
        if (node == null) {
            return;
        }
        List<Object> signal = new ArrayList<>(List.of("redstone_changed", side, oldValue, newValue));
        if (color >= 0) {
            signal.add(color);
        }
        node.sendToReachable("computer.signal", signal.toArray());
        int threshold;
        synchronized (this) {
            threshold = wakeThreshold;
        }
        if (oldValue < threshold && newValue >= threshold) {
            if (block) {
                node.sendToReachable("computer.start");
            } else {
                node.sendToNeighbors("computer.start");
            }
        }
    }

    @Override
    public synchronized void load(CompoundTag nbt) {
        super.load(nbt);
        wakeThreshold = nbt.getInt("wakeThreshold");
    }

    @Override
    public synchronized void save(CompoundTag nbt) {
        super.save(nbt);
        nbt.putInt("wakeThreshold", wakeThreshold);
    }
}
