package io.pengudev.opencomputers.server.component.gpu;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.internal.TextBuffer;
import io.pengudev.opencomputers.api.internal.TextBuffer.ColorDepth;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.machine.LimitReachedException;
import io.pengudev.opencomputers.api.machine.Machine;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.GraphicsCardConfig;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.util.PackedColor;
import io.pengudev.opencomputers.util.ScreenTiers;
import io.pengudev.opencomputers.util.TextBufferData;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The {@code gpu} component: draws to the screen it's bound to, and to buffers in its video memory, which it can
 * copy to the screen ({@code bitblt}).
 * <p>
 * Drawing callbacks are direct, unlike most callbacks with side effects, since screens would be painfully sluggish
 * otherwise. They lock the graphics card, then the screen, so the screen's state is consistent while it's saved.
 */
public class GraphicsCard extends ManagedEnvironment implements DeviceInfo {

    // Call budget costs per tier.
    private static final double[] SET_BACKGROUND_COSTS = { 1.0 / 32, 1.0 / 64, 1.0 / 128 };
    private static final double[] SET_FOREGROUND_COSTS = { 1.0 / 32, 1.0 / 64, 1.0 / 128 };
    private static final double[] SET_PALETTE_COLOR_COSTS = { 1.0 / 2, 1.0 / 8, 1.0 / 16 };
    private static final double[] SET_COSTS = { 1.0 / 64, 1.0 / 128, 1.0 / 256 };
    private static final double[] COPY_COSTS = { 1.0 / 16, 1.0 / 32, 1.0 / 64 };
    private static final double[] FILL_COSTS = { 1.0 / 32, 1.0 / 64, 1.0 / 128 };

    private static final String TAG_SCREEN = "screen";
    private static final String TAG_BUFFER_INDEX = "bufferIndex";
    private static final String TAG_VIDEO_RAM = "videoRam";
    private static final String TAG_PAGES = "pages";
    private static final String TAG_PAGE_INDEX = "page_idx";
    private static final String TAG_PAGE_DATA = "page_data";

    protected final int tier;
    private final int maxWidth;
    private final int maxHeight;
    private final ColorDepth maxDepth;

    private @Nullable String screenAddress;
    private @Nullable TextBuffer screenInstance;
    private int bufferIndex = VideoRam.RESERVED_SCREEN_INDEX;
    private final VideoRam videoRam = new VideoRam(this::onBufferRamDestroy);

    /** Set when a bitblt went over budget once, so the next one pauses instead of failing again. */
    private boolean budgetExhausted;

    private Map<String, String> deviceInfo;

    /**
     * @param tier the tier, in [0, 2]
     */
    public GraphicsCard(int tier) {
        this.tier = Math.max(0, Math.min(2, tier));
        this.maxWidth = ScreenTiers.maxWidth(this.tier);
        this.maxHeight = ScreenTiers.maxHeight(this.tier);
        this.maxDepth = ScreenTiers.maxDepth(this.tier);
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Neighbors)
                .withComponent("gpu")
                .withConnector()
                .create());
    }

    public int tier() {
        return tier;
    }

    // ----------------------------------------------------------------------- //

    @Override
    public Map<String, String> getDeviceInfo() {
        if (deviceInfo == null) {
            deviceInfo = Map.of(
                    DeviceAttribute.Class, DeviceClass.Display,
                    DeviceAttribute.Description, "Graphics controller",
                    DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                    DeviceAttribute.Product, "MPG" + (tier + 1) * 1000 + " GTZ",
                    DeviceAttribute.Capacity, capacityInfo(),
                    DeviceAttribute.Width, widthInfo(),
                    DeviceAttribute.Clock, clockInfo());
        }
        return deviceInfo;
    }

    protected String capacityInfo() {
        return String.valueOf(maxWidth * maxHeight);
    }

    protected String widthInfo() {
        return String.valueOf(PackedColor.bits(maxDepth));
    }

    protected String clockInfo() {
        return clock(SET_BACKGROUND_COSTS[tier]) + "/" + clock(SET_FOREGROUND_COSTS[tier]) + "/" +
                clock(SET_PALETTE_COLOR_COSTS[tier]) + "/" + clock(SET_COSTS[tier]) + "/" +
                clock(COPY_COSTS[tier]) + "/" + clock(FILL_COSTS[tier]);
    }

    private static int clock(double cost) {
        return (int) (2000 / cost) / 100;
    }

    // ----------------------------------------------------------------------- //

    @FunctionalInterface
    private interface BufferFunction {

        Object[] apply(TextBuffer buffer) throws Exception;
    }

    /** Runs the function on the screen (index 0, locked while running) or a video memory buffer. */
    private Object[] buffer(int index, BufferFunction function) throws Exception {
        if (index == VideoRam.RESERVED_SCREEN_INDEX) {
            TextBuffer screen = screenInstance;
            if (screen == null) {
                return new Object[] { null, "no screen" };
            }
            synchronized (screen) {
                return function.apply(screen);
            }
        }
        GpuTextBuffer buffer = videoRam.get(index);
        if (buffer == null) {
            return new Object[] { null, "invalid buffer index" };
        }
        return function.apply(buffer);
    }

    private Object[] buffer(BufferFunction function) throws Exception {
        return buffer(bufferIndex, function);
    }

    /** Applies the costs of drawing to the screen; drawing to video memory is free. */
    private boolean consumeCosts(int index, Context context, double budgetCost, int units, double factor) {
        if (index != VideoRam.RESERVED_SCREEN_INDEX) {
            return true;
        }
        context.consumeCallBudget(budgetCost);
        return consumePower(units, factor);
    }

    private boolean consumePower(double units, double cost) {
        return !(node() instanceof Connector connector) || connector.tryChangeBuffer(-units * cost);
    }

    private static PowerConfig power() {
        return ConfigModules.get(PowerConfig.class);
    }

    /** A per character cost: the configured costs are for a whole tier 1 screen. */
    private static double perCharacter(double cost) {
        return Math.max(0, cost) / ScreenTiers.basicScreenPixels();
    }

    private double totalVideoRam() {
        return maxWidth * maxHeight * ConfigModules.get(GraphicsCardConfig.class).vramSize(tier);
    }

    private double bitbltCost() {
        return ConfigModules.get(GraphicsCardConfig.class).bitbltCost * Math.pow(2, tier);
    }

    private ColorDepth supportedDepth(TextBuffer screen) {
        return ColorDepth.values()[Math.min(maxDepth.ordinal(), screen.getMaximumColorDepth().ordinal())];
    }

    /** Resets the screen to the best resolution and depth both support, white on black. */
    private void resetScreen(TextBuffer screen) {
        screen.setResolution(Math.min(maxWidth, screen.getMaximumWidth()),
                Math.min(maxHeight, screen.getMaximumHeight()));
        screen.setColorDepth(supportedDepth(screen));
        screen.setForegroundColor(0xFFFFFF);
        screen.setBackgroundColor(0x000000);
    }

    // ----------------------------------------------------------------------- //
    // Video memory

    @Callback(direct = true,
              doc = "function(): number -- returns the index of the currently selected buffer. 0 is reserved for the screen. Can return 0 even when there is no screen")
    public synchronized Object[] getActiveBuffer(Context context, Arguments args) {
        return new Object[] { bufferIndex };
    }

    @Callback(direct = true,
              doc = "function(index: number): number -- Sets the active buffer to `index`. 1 is the first vram buffer and 0 is reserved for the screen. returns nil for invalid index (0 is always valid)")
    public synchronized Object[] setActiveBuffer(Context context, Arguments args) {
        int previous = bufferIndex;
        int index = args.checkInteger(0);
        if (index != VideoRam.RESERVED_SCREEN_INDEX && videoRam.get(index) == null) {
            return new Object[] { null, "invalid buffer index" };
        }
        bufferIndex = index;
        return new Object[] { previous };
    }

    @Callback(direct = true, doc = "function(): number -- Returns an array of indexes of the allocated buffers")
    public synchronized Object[] buffers(Context context, Arguments args) {
        return new Object[] { videoRam.indexes() };
    }

    @Callback(direct = true,
              doc = "function([width: number, height: number]): number -- allocates a new buffer with dimensions width*height (defaults to max resolution) and appends it to the buffer list. Returns the index of the new buffer and returns nil with an error message on failure. A buffer can be allocated even when there is no screen bound to this gpu. Index 0 is always reserved for the screen and thus the lowest index of an allocated buffer is always 1.")
    public synchronized Object[] allocateBuffer(Context context, Arguments args) {
        int width = args.optInteger(0, maxWidth);
        int height = args.optInteger(1, maxHeight);
        if (width <= 0 || height <= 0) {
            return new Object[] { null, "invalid page dimensions: must be greater than zero" };
        }
        if ((long) width * height > totalVideoRam() - videoRam.usedMemory()) {
            return new Object[] { null, "not enough video memory" };
        }
        if (node() == null || node().address() == null) {
            return new Object[] { null, "graphics card appears disconnected" };
        }
        TextBufferData data = new TextBufferData(width, height, PackedColor.format(maxDepth));
        GpuTextBuffer buffer = new GpuTextBuffer(node().address(), videoRam.nextIndex(), data);
        videoRam.add(buffer);
        return new Object[] { buffer.id() };
    }

    /** Tells the screen the buffer is gone, and falls back to the screen if it was the active one. */
    private void onBufferRamDestroy(int id) {
        if (id != VideoRam.RESERVED_SCREEN_INDEX && screenInstance instanceof VideoRamRasterizer screen &&
                node() != null && node().address() != null) {
            synchronized (screen) {
                screen.removeBuffer(node().address(), id);
            }
        }
        if (id == bufferIndex) {
            bufferIndex = VideoRam.RESERVED_SCREEN_INDEX;
        }
    }

    @Callback(direct = true,
              doc = "function(index: number): boolean -- Closes buffer at `index`. Returns true if a buffer closed. If the current buffer is closed, index moves to 0")
    public synchronized Object[] freeBuffer(Context context, Arguments args) {
        int index = args.optInteger(0, bufferIndex);
        return videoRam.remove(index) == 1 ? new Object[] { true } : new Object[] { null, "no buffer at index" };
    }

    @Callback(direct = true,
              doc = "function(): number -- Closes all buffers and returns the count. If the active buffer is closed, index moves to 0")
    public synchronized Object[] freeAllBuffers(Context context, Arguments args) {
        return new Object[] { videoRam.removeAll() };
    }

    @Callback(direct = true,
              doc = "function(): number -- returns the total memory size of the gpu vram. This does not include the screen.")
    public Object[] totalMemory(Context context, Arguments args) {
        return new Object[] { totalVideoRam() };
    }

    @Callback(direct = true,
              doc = "function(): number -- returns the total free memory not allocated to buffers. This does not include the screen.")
    public synchronized Object[] freeMemory(Context context, Arguments args) {
        return new Object[] { totalVideoRam() - videoRam.usedMemory() };
    }

    @Callback(direct = true,
              doc = "function(index: number): number, number -- returns the buffer size at index. Returns the screen resolution for index 0. returns nil for invalid indexes")
    public synchronized Object[] getBufferSize(Context context, Arguments args) throws Exception {
        return buffer(args.optInteger(0, bufferIndex), s -> new Object[] { s.getWidth(), s.getHeight() });
    }

    private double bitbltBudgetCost(TextBuffer dst, TextBuffer src) {
        // Copying dirty buffers to the screen means sending them to clients, so it costs more for larger buffers.
        if (!(src instanceof GpuTextBuffer page) || dst instanceof GpuTextBuffer) {
            return 0;
        }
        if (page.isDirty()) {
            return bitbltCost() * (src.getWidth() * src.getHeight()) / (maxWidth * maxHeight);
        }
        return 0.001;
    }

    @Callback(direct = true,
              doc = "function([dst: number, col: number, row: number, width: number, height: number, src: number, fromCol: number, fromRow: number]):boolean -- bitblt from buffer to screen. All parameters are optional. Writes to `dst` page in rectangle `x, y, width, height`, defaults to the bound screen and its viewport. Reads data from `src` page at `fx, fy`, default is the active page from position 1, 1")
    public synchronized Object[] bitblt(Context context, Arguments args) throws Exception {
        int dstIndex = args.optInteger(0, VideoRam.RESERVED_SCREEN_INDEX);
        return buffer(dstIndex, dst -> {
            int col = args.optInteger(1, 1);
            int row = args.optInteger(2, 1);
            int w = args.optInteger(3, dst.getWidth());
            int h = args.optInteger(4, dst.getHeight());
            int srcIndex = args.optInteger(5, bufferIndex);
            return buffer(srcIndex, src -> {
                int fromCol = args.optInteger(6, 1);
                int fromRow = args.optInteger(7, 1);

                double budgetCost = bitbltBudgetCost(dst, src);
                double energyCost = dst instanceof GpuTextBuffer ? 0 : perCharacter(power().gpuCopyCost) / 15;
                double tierCredit = (tier + 1) * 0.5;
                double overBudget = budgetCost - tierCredit;
                if (overBudget > 0) {
                    if (!budgetExhausted) {
                        budgetExhausted = true;
                        throw new LimitReachedException();
                    }
                    // Second try: pause for whatever is more than a single tier credit over, and let it through.
                    if (overBudget > tierCredit) {
                        context.pause((overBudget - tierCredit) / tierCredit / 20);
                    }
                    budgetCost = 0;
                }
                budgetExhausted = false;

                if (!consumeCosts(dstIndex, context, budgetCost, w * h, energyCost)) {
                    return new Object[] { null, "not enough energy" };
                }
                if (dstIndex == srcIndex) {
                    dst.copy(fromCol - 1, fromRow - 1, w, h, col - fromCol, row - fromRow);
                } else if (dst instanceof TextBufferProxy dstProxy && src instanceof TextBufferProxy srcProxy) {
                    GpuTextBuffer.bitblt(dstProxy, col, row, w, h, srcProxy, fromCol, fromRow);
                } else {
                    throw new UnsupportedOperationException("buffer does not support bitblt operations");
                }
                return new Object[] { true };
            });
        });
    }

    // ----------------------------------------------------------------------- //
    // Screen

    @Callback(doc = "function(address:string[, reset:boolean=true]):boolean -- Binds the GPU to the screen with the specified address and resets screen settings if `reset` is true.")
    public synchronized Object[] bind(Context context, Arguments args) throws Exception {
        String address = args.checkString(0);
        boolean reset = args.optBoolean(1, true);
        Node node = node() == null || node().network() == null ? null : node().network().node(address);
        if (node == null) {
            return new Object[] { null, "invalid address" };
        }
        if (!(node.host() instanceof TextBuffer screen)) {
            return new Object[] { null, "not a screen" };
        }
        screenAddress = address;
        screenInstance = screen;
        return buffer(VideoRam.RESERVED_SCREEN_INDEX, s -> {
            if (reset) {
                resetScreen(s);
                if (s instanceof VideoRamRasterizer rasterizer) {
                    rasterizer.removeAllBuffers();
                }
            } else {
                // To discourage outputting "in realtime" to multiple screens using one GPU.
                context.pause(0);
            }
            return new Object[] { true };
        });
    }

    @Callback(direct = true, doc = "function():string -- Get the address of the screen the GPU is currently bound to.")
    public synchronized Object[] getScreen(Context context, Arguments args) throws Exception {
        return buffer(VideoRam.RESERVED_SCREEN_INDEX,
                s -> new Object[] { s.node() == null ? null : s.node().address() });
    }

    @Callback(direct = true,
              doc = "function():number, boolean -- Get the current background color and whether it's from the palette or not.")
    public synchronized Object[] getBackground(Context context, Arguments args) throws Exception {
        return buffer(s -> new Object[] { s.getBackgroundColor(), s.isBackgroundFromPalette() });
    }

    @Callback(direct = true,
              doc = "function(value:number[, palette:boolean]):number, number or nil -- Sets the background color to the specified value. Optionally takes an explicit palette index. Returns the old value and if it was from the palette its palette index.")
    public synchronized Object[] setBackground(Context context, Arguments args) throws Exception {
        int color = args.checkInteger(0);
        boolean palette = args.optBoolean(1, false);
        if (bufferIndex == VideoRam.RESERVED_SCREEN_INDEX) {
            context.consumeCallBudget(SET_BACKGROUND_COSTS[tier]);
        }
        return buffer(s -> {
            int oldValue = s.getBackgroundColor();
            Object[] result = s.isBackgroundFromPalette() ?
                    new Object[] { s.getPaletteColor(oldValue), oldValue } : new Object[] { oldValue, null };
            s.setBackgroundColor(color, palette);
            return result;
        });
    }

    @Callback(direct = true,
              doc = "function():number, boolean -- Get the current foreground color and whether it's from the palette or not.")
    public synchronized Object[] getForeground(Context context, Arguments args) throws Exception {
        return buffer(s -> new Object[] { s.getForegroundColor(), s.isForegroundFromPalette() });
    }

    @Callback(direct = true,
              doc = "function(value:number[, palette:boolean]):number, number or nil -- Sets the foreground color to the specified value. Optionally takes an explicit palette index. Returns the old value and if it was from the palette its palette index.")
    public synchronized Object[] setForeground(Context context, Arguments args) throws Exception {
        int color = args.checkInteger(0);
        boolean palette = args.optBoolean(1, false);
        if (bufferIndex == VideoRam.RESERVED_SCREEN_INDEX) {
            context.consumeCallBudget(SET_FOREGROUND_COSTS[tier]);
        }
        return buffer(s -> {
            int oldValue = s.getForegroundColor();
            Object[] result = s.isForegroundFromPalette() ?
                    new Object[] { s.getPaletteColor(oldValue), oldValue } : new Object[] { oldValue, null };
            s.setForegroundColor(color, palette);
            return result;
        });
    }

    @Callback(direct = true,
              doc = "function(index:number):number -- Get the palette color at the specified palette index.")
    public synchronized Object[] getPaletteColor(Context context, Arguments args) throws Exception {
        int index = args.checkInteger(0);
        return buffer(s -> {
            try {
                return new Object[] { s.getPaletteColor(index) };
            } catch (ArrayIndexOutOfBoundsException e) {
                throw new IllegalArgumentException("invalid palette index");
            }
        });
    }

    @Callback(direct = true,
              doc = "function(index:number, color:number):number -- Set the palette color at the specified palette index. Returns the previous value.")
    public synchronized Object[] setPaletteColor(Context context, Arguments args) throws Exception {
        int index = args.checkInteger(0);
        int color = args.checkInteger(1);
        if (bufferIndex == VideoRam.RESERVED_SCREEN_INDEX) {
            context.consumeCallBudget(SET_PALETTE_COLOR_COSTS[tier]);
            context.pause(0.1);
        }
        return buffer(s -> {
            try {
                int oldColor = s.getPaletteColor(index);
                s.setPaletteColor(index, color);
                return new Object[] { oldColor };
            } catch (ArrayIndexOutOfBoundsException e) {
                throw new IllegalArgumentException("invalid palette index");
            }
        });
    }

    @Callback(direct = true, doc = "function():number -- Returns the currently set color depth.")
    public synchronized Object[] getDepth(Context context, Arguments args) throws Exception {
        return buffer(s -> new Object[] { PackedColor.bits(s.getColorDepth()) });
    }

    @Callback(doc = "function(depth:number):number -- Set the color depth. Returns the previous value.")
    public synchronized Object[] setDepth(Context context, Arguments args) throws Exception {
        int depth = args.checkInteger(0);
        return buffer(s -> {
            ColorDepth oldDepth = s.getColorDepth();
            ColorDepth newDepth = switch (depth) {
                case 1 -> ColorDepth.OneBit;
                case 4 -> ColorDepth.FourBit;
                case 8 -> ColorDepth.EightBit;
                default -> null;
            };
            if (newDepth == null || newDepth.ordinal() > maxDepth.ordinal()) {
                throw new IllegalArgumentException("unsupported depth");
            }
            s.setColorDepth(newDepth);
            return new Object[] { PackedColor.bits(oldDepth) };
        });
    }

    @Callback(direct = true, doc = "function():number -- Get the maximum supported color depth.")
    public synchronized Object[] maxDepth(Context context, Arguments args) throws Exception {
        return buffer(s -> new Object[] { PackedColor.bits(supportedDepth(s)) });
    }

    @Callback(direct = true, doc = "function():number, number -- Get the current screen resolution.")
    public synchronized Object[] getResolution(Context context, Arguments args) throws Exception {
        return buffer(s -> new Object[] { s.getWidth(), s.getHeight() });
    }

    private void checkSize(int w, int h, String error) {
        // The buffer checks this again, but we need the minimum of the screen's and our maximum.
        if (w < 1 || h < 1 || w > maxWidth || h > maxHeight || w * h > maxWidth * maxHeight) {
            throw new IllegalArgumentException(error);
        }
    }

    @Callback(doc = "function(width:number, height:number):boolean -- Set the screen resolution. Returns true if the resolution changed.")
    public synchronized Object[] setResolution(Context context, Arguments args) throws Exception {
        int w = args.checkInteger(0);
        int h = args.checkInteger(1);
        checkSize(w, h, "unsupported resolution");
        return buffer(s -> new Object[] { s.setResolution(w, h) });
    }

    @Callback(direct = true, doc = "function():number, number -- Get the maximum screen resolution.")
    public synchronized Object[] maxResolution(Context context, Arguments args) throws Exception {
        return buffer(s -> new Object[] { Math.min(maxWidth, s.getMaximumWidth()),
                Math.min(maxHeight, s.getMaximumHeight()) });
    }

    @Callback(direct = true, doc = "function():number, number -- Get the current viewport resolution.")
    public synchronized Object[] getViewport(Context context, Arguments args) throws Exception {
        return buffer(s -> new Object[] { s.getViewportWidth(), s.getViewportHeight() });
    }

    @Callback(doc = "function(width:number, height:number):boolean -- Set the viewport resolution. Cannot exceed the screen resolution. Returns true if the resolution changed.")
    public synchronized Object[] setViewport(Context context, Arguments args) throws Exception {
        int w = args.checkInteger(0);
        int h = args.checkInteger(1);
        checkSize(w, h, "unsupported viewport size");
        return buffer(s -> {
            if (w > s.getWidth() || h > s.getHeight()) {
                throw new IllegalArgumentException("unsupported viewport size");
            }
            return new Object[] { s.setViewport(w, h) };
        });
    }

    @Callback(direct = true,
              doc = "function(x:number, y:number):string, number, number, number or nil, number or nil -- Get the value displayed on the screen at the specified index, as well as the foreground and background color. If the foreground or background is from the palette, returns the palette indices as fourth and fifth results, else nil, respectively.")
    public synchronized Object[] get(Context context, Arguments args) throws Exception {
        int x = args.checkInteger(0) - 1;
        int y = args.checkInteger(1) - 1;
        return buffer(s -> {
            int fgValue = s.getForegroundColor(x, y);
            boolean fgPalette = s.isForegroundFromPalette(x, y);
            int bgValue = s.getBackgroundColor(x, y);
            boolean bgPalette = s.isBackgroundFromPalette(x, y);
            return new Object[] {
                    new String(Character.toChars(s.getCodePoint(x, y))),
                    fgPalette ? s.getPaletteColor(fgValue) : fgValue,
                    bgPalette ? s.getPaletteColor(bgValue) : bgValue,
                    fgPalette ? fgValue : null,
                    bgPalette ? bgValue : null };
        });
    }

    @Callback(direct = true,
              doc = "function(x:number, y:number, value:string[, vertical:boolean]):boolean -- Plots a string value to the screen at the specified position. Optionally writes the string vertically.")
    public synchronized Object[] set(Context context, Arguments args) throws Exception {
        int x = args.checkInteger(0) - 1;
        int y = args.checkInteger(1) - 1;
        String value = args.checkString(2);
        boolean vertical = args.optBoolean(3, false);
        return buffer(s -> {
            if (!consumeCosts(bufferIndex, context, SET_COSTS[tier], value.codePointCount(0, value.length()),
                    perCharacter(power().gpuSetCost))) {
                return new Object[] { null, "not enough energy" };
            }
            s.set(x, y, value, vertical);
            return new Object[] { true };
        });
    }

    @Callback(direct = true,
              doc = "function(x:number, y:number, width:number, height:number, tx:number, ty:number):boolean -- Copies a portion of the screen from the specified location with the specified size by the specified translation.")
    public synchronized Object[] copy(Context context, Arguments args) throws Exception {
        int x = args.checkInteger(0) - 1;
        int y = args.checkInteger(1) - 1;
        int w = Math.max(0, args.checkInteger(2));
        int h = Math.max(0, args.checkInteger(3));
        int tx = args.checkInteger(4);
        int ty = args.checkInteger(5);
        return buffer(s -> {
            if (!consumeCosts(bufferIndex, context, COPY_COSTS[tier], w * h, perCharacter(power().gpuCopyCost))) {
                return new Object[] { null, "not enough energy" };
            }
            s.copy(x, y, w, h, tx, ty);
            return new Object[] { true };
        });
    }

    @Callback(direct = true,
              doc = "function(x:number, y:number, width:number, height:number, char:string):boolean -- Fills a portion of the screen at the specified position with the specified size with the specified character.")
    public synchronized Object[] fill(Context context, Arguments args) throws Exception {
        int x = args.checkInteger(0) - 1;
        int y = args.checkInteger(1) - 1;
        int w = Math.max(0, args.checkInteger(2));
        int h = Math.max(0, args.checkInteger(3));
        String value = args.checkString(4);
        if (value.codePointCount(0, value.length()) != 1) {
            throw new Exception("invalid fill value");
        }
        int c = value.codePointAt(0);
        double cost = perCharacter(c == ' ' ? power().gpuClearCost : power().gpuFillCost);
        return buffer(s -> {
            if (!consumeCosts(bufferIndex, context, FILL_COSTS[tier], w * h, cost)) {
                return new Object[] { null, "not enough energy" };
            }
            s.fill(x, y, w, h, c);
            return new Object[] { true };
        });
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void onMessage(Message message) {
        super.onMessage(message);
        if (node() == null || !node().isNeighborOf(message.source())) {
            return;
        }
        boolean stopped = message.name().equals("computer.stopped");
        if (!stopped && !message.name().equals("computer.started")) {
            return;
        }
        synchronized (this) {
            bufferIndex = VideoRam.RESERVED_SCREEN_INDEX;
            videoRam.removeAll();
            TextBuffer screen = screenInstance;
            if (stopped && screen != null) {
                synchronized (screen) {
                    showStoppedScreen(screen, message.source().host() instanceof Machine machine ?
                            machine.lastError() : null);
                }
            }
        }
    }

    /** Clears the screen when the computer stops, showing the error if it crashed. */
    private void showStoppedScreen(TextBuffer screen, @Nullable String error) {
        resetScreen(screen);
        int w = screen.getWidth();
        int h = screen.getHeight();
        if (error == null) {
            screen.fill(0, 0, w, h, ' ');
            return;
        }
        screen.setBackgroundColor(screen.getColorDepth().ordinal() > ColorDepth.OneBit.ordinal() ? 0x0000FF :
                0x000000);
        screen.fill(0, 0, w, h, ' ');
        // Wrap at whitespace so lines fit, leaving a margin.
        Pattern wrap = Pattern.compile("(.{1," + Math.max(1, w - 2) + "})\\s");
        String wrapped = wrap.matcher(error.replace("\t", "  ") + "\n")
                .replaceAll(m -> Matcher.quoteReplacement(m.group(1) + "\n"));
        String[] lines = wrapped.split("\n");
        int firstRow = Math.max(2, (h - lines.length) / 2);
        String title = "Unrecoverable Error";
        screen.set((w - title.length()) / 2, firstRow - 2, title, false);
        int maxLineLength = 0;
        for (String line : lines) {
            maxLineLength = Math.max(maxLineLength, line.length());
        }
        int col = Math.max(0, (w - maxLineLength) / 2);
        for (int i = 0; i < lines.length; i++) {
            screen.set(col, firstRow + i, lines[i], false);
        }
    }

    @Override
    public void onConnect(Node node) {
        super.onConnect(node);
        synchronized (this) {
            if (screenInstance == null && node.address() != null && node.address().equals(screenAddress) &&
                    node.host() instanceof TextBuffer screen) {
                screenInstance = screen;
            }
        }
    }

    @Override
    public void onDisconnect(Node node) {
        super.onDisconnect(node);
        synchronized (this) {
            if (node == node() || (screenAddress != null && screenAddress.equals(node.address()))) {
                screenAddress = null;
                screenInstance = null;
            }
        }
    }

    // ----------------------------------------------------------------------- //

    @Override
    public synchronized void load(CompoundTag nbt) {
        super.load(nbt);
        if (nbt.contains(TAG_SCREEN, Tag.TAG_STRING)) {
            String screen = nbt.getString(TAG_SCREEN);
            screenAddress = screen.isEmpty() ? null : screen;
            screenInstance = null;
        }
        if (nbt.contains(TAG_BUFFER_INDEX, Tag.TAG_INT)) {
            bufferIndex = nbt.getInt(TAG_BUFFER_INDEX);
        }
        videoRam.removeAll();
        String address = node() == null ? null : node().address();
        ListTag pages = nbt.getCompound(TAG_VIDEO_RAM).getList(TAG_PAGES, Tag.TAG_COMPOUND);
        for (int i = 0; i < pages.size() && address != null; i++) {
            CompoundTag page = pages.getCompound(i);
            TextBufferData data = new TextBufferData(1, 1, PackedColor.SingleBitFormat.INSTANCE);
            GpuTextBuffer buffer = new GpuTextBuffer(address, page.getInt(TAG_PAGE_INDEX), data);
            buffer.load(page.getCompound(TAG_PAGE_DATA));
            videoRam.add(buffer);
        }
        if (bufferIndex != VideoRam.RESERVED_SCREEN_INDEX && videoRam.get(bufferIndex) == null) {
            bufferIndex = VideoRam.RESERVED_SCREEN_INDEX;
        }
    }

    @Override
    public synchronized void save(CompoundTag nbt) {
        super.save(nbt);
        if (screenAddress != null) {
            nbt.putString(TAG_SCREEN, screenAddress);
        }
        nbt.putInt(TAG_BUFFER_INDEX, bufferIndex);
        ListTag pages = new ListTag();
        for (int index : videoRam.indexes()) {
            GpuTextBuffer buffer = videoRam.get(index);
            if (buffer != null) {
                CompoundTag page = new CompoundTag();
                page.putInt(TAG_PAGE_INDEX, index);
                CompoundTag data = new CompoundTag();
                buffer.save(data);
                page.put(TAG_PAGE_DATA, data);
                pages.add(page);
            }
        }
        CompoundTag videoRamNbt = new CompoundTag();
        videoRamNbt.put(TAG_PAGES, pages);
        nbt.put(TAG_VIDEO_RAM, videoRamNbt);
    }
}
