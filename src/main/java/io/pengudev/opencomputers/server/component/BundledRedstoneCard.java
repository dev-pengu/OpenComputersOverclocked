package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.common.redstone.BundledRedstone;
import io.pengudev.opencomputers.common.redstone.RedstoneAware;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ComputerConfig;

import net.minecraft.core.Direction;

import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * The {@code redstone} component of a tier two redstone card (and the redstone I/O block) with a mod providing
 * {@link BundledRedstone bundled redstone}: a plain redstone card that also reads and sets the 16 colored signals of
 * bundled cables, each in [0, 15]. Colors are numbered like OpenOS's {@code colors} (0 white to 15 black).
 */
public class BundledRedstoneCard extends RedstoneCard {

    private static final Map<String, String> DEVICE_INFO = Map.of(
            DeviceAttribute.Class, DeviceClass.Communication,
            DeviceAttribute.Description, "Advanced redstone controller",
            DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
            DeviceAttribute.Product, "Rb800-M",
            DeviceAttribute.Capacity, "65536",
            DeviceAttribute.Width, "16");

    private static final int COLORS = BundledRedstone.COLORS;

    public BundledRedstoneCard(RedstoneAware redstone) {
        super(redstone);
    }

    public BundledRedstoneCard(RedstoneAware redstone, boolean block) {
        super(redstone, block);
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return DEVICE_INFO;
    }

    // ----------------------------------------------------------------------- //

    @Callback(direct = true,
              doc = "function([side:number[, color:number]]):number or table -- Get the bundled redstone input (all sides, or optionally on the specified side, and of the specified color)")
    public Object[] getBundledInput(Context context, Arguments args) {
        return new Object[] { query(args, true) };
    }

    @Callback(direct = true,
              doc = "function([side:number[, color:number]]):number or table -- Get the bundled redstone output (all sides, or optionally on the specified side, and of the specified color)")
    public Object[] getBundledOutput(Context context, Arguments args) {
        return new Object[] { query(args, false) };
    }

    private Object query(Arguments args, boolean input) {
        return switch (args.count()) {
            case 0 -> sides(input);
            case 1 -> colors(checkSide(args, 0), input);
            case 2 -> value(checkSide(args, 0), checkColor(args, 1), input);
            default -> throw new IllegalArgumentException("too many arguments, expected 0, 1 or 2");
        };
    }

    private Map<Integer, Map<Integer, Integer>> sides(boolean input) {
        Map<Integer, Map<Integer, Integer>> sides = new HashMap<>();
        for (Direction side : Direction.values()) {
            sides.put(side.get3DDataValue(), colors(side, input));
        }
        return sides;
    }

    private Map<Integer, Integer> colors(Direction side, boolean input) {
        Map<Integer, Integer> values = new HashMap<>();
        for (int color = 0; color < COLORS; color++) {
            values.put(color, value(side, color, input));
        }
        return values;
    }

    private int value(Direction side, int color, boolean input) {
        return input ? redstone.getBundledInput(side, color) : redstone.getBundledOutput(side, color);
    }

    @Callback(doc = "function([side:number[, color:number,]] value:number or table):number or table -- Set the bundled redstone output (all sides, or optionally on the specified side, and of the specified color). Returns previous values")
    public Object[] setBundledOutput(Context context, Arguments args) throws Exception {
        Object previous;
        boolean changed = false;
        switch (args.count()) {
            case 3 -> {
                Direction side = checkSide(args, 0);
                int color = checkColor(args, 1);
                previous = redstone.getBundledOutput(side, color);
                int[] values = unchanged();
                values[color] = clamp(args.checkInteger(2));
                changed = redstone.setBundledOutput(side, values);
            }
            case 2 -> {
                Direction side = checkSide(args, 0);
                previous = colors(side, false);
                changed = redstone.setBundledOutput(side, colorValues(args.checkTable(1)));
            }
            case 1 -> {
                previous = sides(false);
                for (Map.Entry<?, ?> entry : ((Map<?, ?>) args.checkTable(0)).entrySet()) {
                    Integer side = index(entry.getKey(), 6);
                    if (side != null && entry.getValue() instanceof Map<?, ?> colors) {
                        changed |= redstone.setBundledOutput(Direction.from3DDataValue(side), colorValues(colors));
                    }
                }
            }
            default -> throw new Exception("invalid number of arguments, expected 1, 2 or 3");
        }
        double delay = ConfigModules.get(ComputerConfig.class).redstoneDelay;
        if (changed && delay > 0) {
            context.pause(delay);
        }
        return new Object[] { previous };
    }

    // ----------------------------------------------------------------------- //

    private static int[] colorValues(Map<?, ?> table) {
        int[] values = unchanged();
        for (Map.Entry<?, ?> entry : table.entrySet()) {
            Integer color = index(entry.getKey(), COLORS);
            if (color != null && entry.getValue() instanceof Number value) {
                values[color] = clamp(value.intValue());
            }
        }
        return values;
    }

    private static int[] unchanged() {
        int[] values = new int[COLORS];
        Arrays.fill(values, -1);
        return values;
    }

    private static @Nullable Integer index(Object key, int count) {
        int index;
        if (key instanceof Number number) {
            index = number.intValue();
        } else if (key instanceof String string) {
            try {
                index = Integer.parseInt(string);
            } catch (NumberFormatException e) {
                return null;
            }
        } else {
            return null;
        }
        return index >= 0 && index < count ? index : null;
    }

    private static int checkColor(Arguments args, int index) {
        int color = args.checkInteger(index);
        if (color < 0 || color >= COLORS) {
            throw new IllegalArgumentException("invalid color");
        }
        return color;
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(BundledRedstone.MAX_SIGNAL, value));
    }
}
