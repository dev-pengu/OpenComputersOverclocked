package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.FilteredEnvironment;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.common.redstone.BundledRedstone;
import io.pengudev.opencomputers.common.redstone.RedstoneAware;
import io.pengudev.opencomputers.common.redstone.RedstoneLinks;
import io.pengudev.opencomputers.common.redstone.WirelessRedstone;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ComputerConfig;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;

import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * The {@code redstone} component of a tier two redstone card: a plain redstone card with, as far as mods provide
 * them, {@link BundledRedstone bundled redstone} (16 colored signals of bundled cables, each in [0, 15], colors
 * numbered like OpenOS's {@code colors}), {@link WirelessRedstoneCallbacks wireless redstone} and
 * {@link RedstoneLinkCallbacks redstone links}. The methods of what isn't there are hidden. The redstone I/O
 * block's component is one too, with only bundled redstone.
 */
public class AdvancedRedstoneCard extends RedstoneCard
                                  implements FilteredEnvironment, WirelessRedstoneCallbacks, RedstoneLinkCallbacks {

    private static final Map<String, String> BUNDLED_INFO = deviceInfo("Advanced redstone controller", "Rb800-M",
            "65536", "16");
    private static final Map<String, String> WIRELESS_INFO = deviceInfo("Wireless redstone controller", "Rw400-M",
            "1", "1");
    private static final Map<String, String> COMBINED_INFO = deviceInfo("Combined redstone controller", "Rx900-M",
            "65536", "16");

    private static final Set<String> BUNDLED_METHODS = Set.of("getBundledInput", "getBundledOutput",
            "setBundledOutput");
    private static final Set<String> WIRELESS_METHODS = Set.of("getWirelessInput", "getWirelessOutput",
            "setWirelessOutput", "getWirelessFrequency", "setWirelessFrequency");
    private static final Set<String> LINK_METHODS = Set.of("getLinkInput", "getLinkOutput", "setLinkOutput",
            "getLinkFrequency", "setLinkFrequency");

    private static final int COLORS = BundledRedstone.COLORS;

    private final boolean bundled;
    private final @Nullable WirelessRedstoneState wireless;
    private final @Nullable RedstoneLinkState link;

    public AdvancedRedstoneCard(RedstoneAware redstone, boolean block, boolean bundled, boolean wireless,
                                boolean link) {
        super(redstone, block);
        this.bundled = bundled;
        this.wireless = wireless ? new WirelessRedstoneState(redstone, this) : null;
        this.link = link ? new RedstoneLinkState(redstone, this) : null;
    }

    public static RedstoneCard forCard(RedstoneAware redstone) {
        boolean bundled = BundledRedstone.isAvailable();
        boolean wireless = WirelessRedstone.isAvailable();
        boolean link = RedstoneLinks.isAvailable();
        return bundled || wireless || link ? new AdvancedRedstoneCard(redstone, false, bundled, wireless, link) :
                new RedstoneCard(redstone);
    }

    public static RedstoneCard forBlock(RedstoneAware redstone) {
        return BundledRedstone.isAvailable() ? new AdvancedRedstoneCard(redstone, true, true, false, false) :
                new RedstoneCard(redstone, true);
    }

    @Override
    public boolean isCallbackEnabled(String name) {
        return (bundled || !BUNDLED_METHODS.contains(name)) && (wireless != null || !WIRELESS_METHODS.contains(name)) &&
                (link != null || !LINK_METHODS.contains(name));
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        boolean remote = wireless != null || link != null;
        return bundled ? remote ? COMBINED_INFO : BUNDLED_INFO : remote ? WIRELESS_INFO : super.getDeviceInfo();
    }

    private static Map<String, String> deviceInfo(String description, String product, String capacity,
                                                  String width) {
        return Map.of(
                DeviceAttribute.Class, DeviceClass.Communication,
                DeviceAttribute.Description, description,
                DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                DeviceAttribute.Product, product,
                DeviceAttribute.Capacity, capacity,
                DeviceAttribute.Width, width);
    }

    @Override
    public WirelessRedstoneState wireless() {
        return Objects.requireNonNull(wireless);
    }

    @Override
    public RedstoneLinkState link() {
        return Objects.requireNonNull(link);
    }

    // ----------------------------------------------------------------------- //

    @Override
    public boolean canUpdate() {
        return wireless != null || link != null;
    }

    @Override
    public void update() {
        super.update();
        if (wireless != null) {
            wireless.update();
        }
        if (link != null) {
            link.update();
        }
    }

    @Override
    public void onConnect(Node node) {
        super.onConnect(node);
        if (node == node()) {
            if (wireless != null) {
                wireless.onConnect();
            }
            if (link != null) {
                link.onConnect();
            }
        }
    }

    @Override
    public void onDisconnect(Node node) {
        super.onDisconnect(node);
        if (node == node()) {
            if (wireless != null) {
                wireless.onDisconnect();
            }
            if (link != null) {
                link.onDisconnect();
            }
        }
    }

    @Override
    public synchronized void load(CompoundTag nbt) {
        super.load(nbt);
        if (wireless != null) {
            wireless.load(nbt);
        }
        if (link != null) {
            link.load(nbt);
        }
    }

    @Override
    public synchronized void save(CompoundTag nbt) {
        super.save(nbt);
        if (wireless != null) {
            wireless.save(nbt);
        }
        if (link != null) {
            link.save(nbt);
        }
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
            throw new IllegalArgumentException(ErrorMessage.INVALID_COLOR);
        }
        return color;
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(BundledRedstone.MAX_SIGNAL, value));
    }
}
