package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ComputerConfig;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.SaveHandler;
import io.pengudev.opencomputers.server.component.gpu.GpuTextBuffer;
import io.pengudev.opencomputers.server.component.gpu.TextBufferProxy;
import io.pengudev.opencomputers.server.component.gpu.VideoRamRasterizer;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.util.PackedColor;
import io.pengudev.opencomputers.util.ScreenTiers;
import io.pengudev.opencomputers.util.TextBufferData;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;

import io.netty.buffer.Unpooled;
import lombok.Setter;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The {@code screen} component: the text buffer of a screen, which graphics cards draw to.
 * <p>
 * On the server, every change is recorded as an operation, and the host sends the operations recorded each tick to
 * clients ({@link #takePendingOperations()}), which {@link #applyOperations apply} them to their copy. Clients get
 * the initial state through {@link #saveClientState}. Video memory is only known on the server: copying it to the
 * screen sends the changed area.
 * <p>
 * Graphics cards lock the buffer while drawing, so all changes and the recording synchronize on it.
 */
public class ScreenTextBuffer extends ManagedEnvironment implements TextBufferProxy, VideoRamRasterizer, DeviceInfo {

    // Operations sent to clients.
    private static final int OP_COLOR = 0;
    private static final int OP_COPY = 1;
    private static final int OP_DEPTH = 2;
    private static final int OP_FILL = 3;
    private static final int OP_PALETTE = 4;
    private static final int OP_RESOLUTION = 5;
    private static final int OP_VIEWPORT = 6;
    private static final int OP_SET = 7;
    private static final int OP_REGION = 8;
    private static final int OP_POWER = 9;
    private static final int OP_TOUCH_MODE = 10;
    private static final int OP_HAS_POWER = 11;

    private static final String TAG_IS_ON = "oc:isOn";
    private static final String TAG_HAS_POWER = "oc:hasPower";
    private static final String TAG_MAX_WIDTH = "oc:maxWidth";
    private static final String TAG_MAX_HEIGHT = "oc:maxHeight";
    private static final String TAG_PRECISE = "oc:precise";
    private static final String TAG_INVERT_TOUCH_MODE = "oc:invertTouchMode";
    private static final String TAG_VIEWPORT_WIDTH = "oc:viewportWidth";
    private static final String TAG_VIEWPORT_HEIGHT = "oc:viewportHeight";
    private static final String TAG_BUFFER = "buffer";

    private final EnvironmentHost host;
    private final int tier;
    private final TextBufferData data;
    private int maxWidth;
    private int maxHeight;
    private ColorDepth maxDepth;
    private int viewportWidth;
    private int viewportHeight;
    private double aspectWidth = 1;
    private double aspectHeight = 1;
    private boolean isDisplaying = true;
    private boolean precisionMode;
    private boolean invertTouchMode;
    private double energyCostPerTick = ConfigModules.get(PowerConfig.class).screenCost;
    private double fullyLitCost;
    private boolean hasPower = true;
    private double relativeLitArea = -1;
    private int ticksUntilCharge;
    private boolean renderingEnabled = true;

    private @Nullable FriendlyByteBuf pending;

    /**
     * The nodes keyboards are attached to: the screen's own, or those of all blocks of a multi-block screen.
     * -- SETTER --
     * Sets the nodes keyboards are attached to, for multi-block screens.
     */
    @Setter
    private Supplier<Iterable<Node>> inputNodes = () -> node() == null ? List.of() : List.of(node());

    private Map<String, String> deviceInfo;

    /**
     * @param tier the screen's tier, in [0, 2]
     */
    public ScreenTextBuffer(EnvironmentHost host, int tier) {
        this.host = host;
        this.tier = tier;
        this.maxWidth = ScreenTiers.maxWidth(tier);
        this.maxHeight = ScreenTiers.maxHeight(tier);
        this.maxDepth = ScreenTiers.maxDepth(tier);
        this.data = new TextBufferData(maxWidth, maxHeight, PackedColor.format(maxDepth));
        this.viewportWidth = maxWidth;
        this.viewportHeight = maxHeight;
        this.fullyLitCost = computeFullyLitCost();
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network)
                .withComponent("screen")
                .withConnector()
                .create());
    }

    public int tier() {
        return tier;
    }

    @Override
    public TextBufferData data() {
        return data;
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        if (deviceInfo == null) {
            deviceInfo = Map.of(
                    DeviceAttribute.Class, DeviceClass.Display,
                    DeviceAttribute.Description, "Text buffer",
                    DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                    DeviceAttribute.Product, "Text Screen V0",
                    DeviceAttribute.Capacity, String.valueOf(maxWidth * maxHeight),
                    DeviceAttribute.Width, String.valueOf(PackedColor.bits(maxDepth)));
        }
        return deviceInfo;
    }

    // ----------------------------------------------------------------------- //
    // Recording operations for clients

    /** Operations are only recorded on the server. Protected for tests, which have no level. */
    protected boolean isRecording() {
        return host.level() != null && !host.level().isClientSide();
    }

    private @Nullable FriendlyByteBuf record(int op) {
        if (!isRecording()) {
            return null;
        }
        if (pending == null) {
            pending = new FriendlyByteBuf(Unpooled.buffer());
        }
        pending.writeVarInt(op);
        // Something changed, which may change how much of the screen is lit.
        relativeLitArea = -1;
        // Not marking the host dirty here: this runs on executor threads. The host does when it takes these.
        return pending;
    }

    /** The operations recorded since the last call, or null if there were none. */
    public synchronized byte @Nullable [] takePendingOperations() {
        if (pending == null) {
            return null;
        }
        byte[] result = new byte[pending.readableBytes()];
        pending.readBytes(result);
        pending.release();
        pending = null;
        return result;
    }

    /** Applies operations recorded on the server to this (client side) buffer. */
    public synchronized void applyOperations(byte[] operations) {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.wrappedBuffer(operations));
        while (buffer.isReadable()) {
            switch (buffer.readVarInt()) {
                case OP_COLOR -> {
                    data.setForeground(new PackedColor.Color(buffer.readInt(), buffer.readBoolean()));
                    data.setBackground(new PackedColor.Color(buffer.readInt(), buffer.readBoolean()));
                }
                case OP_COPY -> data.copy(buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(),
                        buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt());
                case OP_DEPTH -> data.setFormat(PackedColor.format(ColorDepth.values()[buffer.readVarInt()]));
                case OP_FILL -> data.fill(buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(),
                        buffer.readVarInt(), buffer.readVarInt());
                case OP_PALETTE -> {
                    int index = buffer.readVarInt();
                    int color = buffer.readInt();
                    if (data.format() instanceof PackedColor.MutablePaletteFormat palette &&
                            index >= 0 && index < palette.paletteSize()) {
                        palette.set(index, color);
                    }
                }
                case OP_RESOLUTION -> data.setSize(buffer.readVarInt(), buffer.readVarInt());
                case OP_VIEWPORT -> {
                    viewportWidth = buffer.readVarInt();
                    viewportHeight = buffer.readVarInt();
                }
                case OP_SET -> data.set(buffer.readVarInt(), buffer.readVarInt(), buffer.readUtf(),
                        buffer.readBoolean());
                case OP_REGION -> readRegion(buffer);
                case OP_POWER -> isDisplaying = buffer.readBoolean();
                case OP_HAS_POWER -> hasPower = buffer.readBoolean();
                case OP_TOUCH_MODE -> invertTouchMode = buffer.readBoolean();
                default -> throw new IllegalStateException("unknown text buffer operation");
            }
        }
    }

    /** Records the characters and colors of an area, after changes that are easier to send than to replay. */
    private void recordRegion(int col, int row, int w, int h) {
        int x0 = Math.max(0, col);
        int y0 = Math.max(0, row);
        int x1 = Math.min(data.width(), col + w);
        int y1 = Math.min(data.height(), row + h);
        if (x1 <= x0 || y1 <= y0) {
            return;
        }
        FriendlyByteBuf buffer = record(OP_REGION);
        if (buffer == null) {
            return;
        }
        buffer.writeVarInt(x0);
        buffer.writeVarInt(y0);
        buffer.writeVarInt(x1 - x0);
        buffer.writeVarInt(y1 - y0);
        for (int y = y0; y < y1; y++) {
            for (int x = x0; x < x1; x++) {
                buffer.writeVarInt(data.buffer()[y][x]);
                buffer.writeShort(data.color()[y][x]);
            }
        }
    }

    private void readRegion(FriendlyByteBuf buffer) {
        int x0 = buffer.readVarInt();
        int y0 = buffer.readVarInt();
        int w = buffer.readVarInt();
        int h = buffer.readVarInt();
        for (int y = y0; y < y0 + h; y++) {
            for (int x = x0; x < x0 + w; x++) {
                int c = buffer.readVarInt();
                short color = buffer.readShort();
                if (y < data.height() && x < data.width()) {
                    data.buffer()[y][x] = c;
                    data.color()[y][x] = color;
                }
            }
        }
    }

    // ----------------------------------------------------------------------- //
    // Drawing hooks: record what changed

    @Override
    public synchronized void onBufferColorChange() {
        FriendlyByteBuf buffer = record(OP_COLOR);
        if (buffer != null) {
            buffer.writeInt(data.foreground().value());
            buffer.writeBoolean(data.foreground().isPalette());
            buffer.writeInt(data.background().value());
            buffer.writeBoolean(data.background().isPalette());
        }
    }

    @Override
    public synchronized void onBufferCopy(int col, int row, int w, int h, int tx, int ty) {
        FriendlyByteBuf buffer = record(OP_COPY);
        if (buffer != null) {
            buffer.writeVarInt(col);
            buffer.writeVarInt(row);
            buffer.writeVarInt(w);
            buffer.writeVarInt(h);
            buffer.writeVarInt(tx);
            buffer.writeVarInt(ty);
        }
    }

    @Override
    public synchronized void onBufferFill(int col, int row, int w, int h, int c) {
        FriendlyByteBuf buffer = record(OP_FILL);
        if (buffer != null) {
            buffer.writeVarInt(col);
            buffer.writeVarInt(row);
            buffer.writeVarInt(w);
            buffer.writeVarInt(h);
            buffer.writeVarInt(c);
        }
    }

    @Override
    public synchronized void onBufferPaletteChange(int index) {
        FriendlyByteBuf buffer = record(OP_PALETTE);
        if (buffer != null) {
            buffer.writeVarInt(index);
            buffer.writeInt(getPaletteColor(index));
        }
    }

    @Override
    public synchronized void onBufferSet(int col, int row, String s, boolean vertical) {
        FriendlyByteBuf buffer = record(OP_SET);
        if (buffer != null) {
            buffer.writeVarInt(col);
            buffer.writeVarInt(row);
            buffer.writeUtf(s);
            buffer.writeBoolean(vertical);
        }
    }

    @Override
    public synchronized boolean setColorDepth(ColorDepth depth) {
        boolean changed = TextBufferProxy.super.setColorDepth(depth);
        // Always send: the palette is reset either way.
        FriendlyByteBuf buffer = record(OP_DEPTH);
        if (buffer != null) {
            buffer.writeVarInt(depth.ordinal());
        }
        return changed;
    }

    @Override
    public synchronized void rawSetText(int col, int row, int[][] text) {
        TextBufferProxy.super.rawSetText(col, row, text);
        recordRegion(col, row, maxLength(text), text.length);
    }

    @Override
    public synchronized void rawSetForeground(int col, int row, int[][] color) {
        TextBufferProxy.super.rawSetForeground(col, row, color);
        recordRegion(col, row, maxLength(color), color.length);
    }

    @Override
    public synchronized void rawSetBackground(int col, int row, int[][] color) {
        TextBufferProxy.super.rawSetBackground(col, row, color);
        recordRegion(col, row, maxLength(color), color.length);
    }

    private static int maxLength(int[][] lines) {
        int result = 0;
        for (int[] line : lines) {
            result = Math.max(result, line.length);
        }
        return result;
    }

    // ----------------------------------------------------------------------- //
    // Video memory: clients get the result of copies, not the buffers themselves.

    @Override
    public boolean addBuffer(GpuTextBuffer buffer) {
        return false;
    }

    @Override
    public boolean removeBuffer(String owner, int id) {
        return false;
    }

    @Override
    public int removeAllBuffers() {
        return 0;
    }

    @Override
    public boolean loadBuffer(String owner, int id, CompoundTag nbt) {
        return false;
    }

    @Override
    public synchronized void onBufferBitBlt(int col, int row, int w, int h, GpuTextBuffer buffer, int fromCol,
                                            int fromRow) {
        recordRegion(col - 1, row - 1, w, h);
    }

    // ----------------------------------------------------------------------- //
    // Callbacks

    @Callback(direct = true, doc = "function():boolean -- Returns whether the screen is currently on.")
    public Object[] isOn(Context context, Arguments args) {
        return new Object[] { isDisplaying };
    }

    @Callback(doc = "function():boolean -- Turns the screen on. Returns whether the state changed, and whether it is now on.")
    public Object[] turnOn(Context context, Arguments args) {
        boolean old = isDisplaying;
        setPowerState(true);
        return new Object[] { isDisplaying != old, isDisplaying };
    }

    @Callback(doc = "function():boolean -- Turns off the screen. Returns whether the state changed, and whether it is now on.")
    public Object[] turnOff(Context context, Arguments args) {
        boolean old = isDisplaying;
        setPowerState(false);
        return new Object[] { isDisplaying != old, isDisplaying };
    }

    @Callback(direct = true,
              doc = "function():number, number -- The aspect ratio of the screen. For multi-block screens this is the number of blocks, horizontal and vertical.")
    public synchronized Object[] getAspectRatio(Context context, Arguments args) {
        return new Object[] { aspectWidth, aspectHeight };
    }

    @Callback(doc = "function():table -- The list of keyboards attached to the screen.")
    public Object[] getKeyboards(Context context, Arguments args) {
        context.pause(0.25);
        List<String> keyboards = new ArrayList<>();
        for (Node input : inputNodes.get()) {
            for (Node neighbor : input.neighbors()) {
                if (neighbor.host() instanceof io.pengudev.opencomputers.api.internal.Keyboard &&
                        !keyboards.contains(neighbor.address())) {
                    keyboards.add(neighbor.address());
                }
            }
        }
        return new Object[] { keyboards.toArray(new String[0]) };
    }

    /**
     * Whether using the screen in the world while sneaking opens its interface, and using it normally touches it,
     * instead of the other way around.
     */
    public synchronized boolean isTouchModeInverted() {
        return invertTouchMode;
    }

    @Callback(direct = true,
              doc = "function():boolean -- Whether touch mode is inverted (sneak-activate opens GUI, instead of normal activate).")
    public Object[] isTouchModeInverted(Context context, Arguments args) {
        return new Object[] { isTouchModeInverted() };
    }

    @Callback(doc = "function(value:boolean):boolean -- Sets whether to invert touch mode (sneak-activate opens GUI, instead of normal activate).")
    public synchronized Object[] setTouchModeInverted(Context context, Arguments args) {
        boolean old = invertTouchMode;
        invertTouchMode = args.checkBoolean(0);
        if (invertTouchMode != old) {
            FriendlyByteBuf buffer = record(OP_TOUCH_MODE);
            if (buffer != null) {
                buffer.writeBoolean(invertTouchMode);
            }
        }
        return new Object[] { old };
    }

    @Callback(direct = true,
              doc = "function():boolean -- Returns whether the screen is in high precision mode (sub-pixel mouse event positions).")
    public Object[] isPrecise(Context context, Arguments args) {
        return new Object[] { precisionMode };
    }

    @Callback(doc = "function(enabled:boolean):boolean -- Set whether to use high precision mode (sub-pixel mouse event positions).")
    public Object[] setPrecise(Context context, Arguments args) {
        // Tier 3 screens only.
        if (maxDepth != ScreenTiers.maxDepth(2)) {
            return new Object[] { null, "unsupported operation" };
        }
        boolean old = precisionMode;
        precisionMode = args.checkBoolean(0);
        return new Object[] { old };
    }

    // ----------------------------------------------------------------------- //
    // TextBuffer

    @Override
    public synchronized void setEnergyCostPerTick(double value) {
        energyCostPerTick = value;
        fullyLitCost = computeFullyLitCost();
    }

    @Override
    public synchronized double getEnergyCostPerTick() {
        return energyCostPerTick;
    }

    /** The cost scales with the maximum resolution: higher tiers have more characters to light. */
    private double computeFullyLitCost() {
        return energyCostPerTick * maxWidth * maxHeight / ScreenTiers.basicScreenPixels();
    }

    @Override
    public synchronized void setPowerState(boolean value) {
        if (isDisplaying != value) {
            isDisplaying = value;
            FriendlyByteBuf buffer = record(OP_POWER);
            if (buffer != null) {
                buffer.writeBoolean(value);
            }
            if (value && isRecording()) {
                setHasPower(consume(fullyLitCost * ticksPerCharge()));
            }
        }
    }

    /** Whether the screen shows its text: it's on, and has the energy for it. */
    public synchronized boolean isVisible() {
        return isDisplaying && hasPower;
    }

    // ----------------------------------------------------------------------- //
    // Energy

    @Override
    public boolean canUpdate() {
        return true;
    }

    @Override
    public synchronized void update() {
        if (!isDisplaying || --ticksUntilCharge > 0) {
            return;
        }
        int ticks = ticksPerCharge();
        ticksUntilCharge = ticks;
        if (relativeLitArea < 0) {
            relativeLitArea = computeRelativeLitArea();
        }
        setHasPower(consume(relativeLitArea * fullyLitCost * ticks));
    }

    private static int ticksPerCharge() {
        return Math.max(1, (int) ConfigModules.get(PowerConfig.class).tickFrequency);
    }

    private boolean consume(double energy) {
        return energy <= 0 || !(node() instanceof Connector connector) || connector.tryChangeBuffer(-energy);
    }

    private void setHasPower(boolean value) {
        if (hasPower != value) {
            hasPower = value;
            FriendlyByteBuf buffer = record(OP_HAS_POWER);
            if (buffer != null) {
                buffer.writeBoolean(value);
            }
        }
    }

    private double computeRelativeLitArea() {
        int width = Math.min(viewportWidth, data.width());
        int height = Math.min(viewportHeight, data.height());
        int lit = 0;
        for (int y = 0; y < height; y++) {
            int[] line = data.buffer()[y];
            short[] colors = data.color()[y];
            for (int x = 0; x < width; x++) {
                int background = PackedColor.unpackBackground(colors[x], data.format());
                int foreground = PackedColor.unpackForeground(colors[x], data.format());
                boolean isLit = switch (line[x]) {
                    case ' ' -> background != 0;
                    case 0x2588 -> foreground != 0;
                    default -> foreground != 0 || background != 0;
                };
                if (isLit) {
                    lit++;
                }
            }
        }
        return width * height == 0 ? 0 : lit / (double) (width * height);
    }

    @Override
    public boolean getPowerState() {
        return isDisplaying;
    }

    @Override
    public void setMaximumResolution(int width, int height) {
        if (width < 1 || height < 1) {
            throw new IllegalArgumentException("width and height must be larger or equal to one");
        }
        maxWidth = width;
        maxHeight = height;
        fullyLitCost = computeFullyLitCost();
    }

    @Override
    public int getMaximumWidth() {
        return maxWidth;
    }

    @Override
    public int getMaximumHeight() {
        return maxHeight;
    }

    @Override
    public synchronized void setAspectRatio(double width, double height) {
        aspectWidth = width;
        aspectHeight = height;
    }

    @Override
    public synchronized double getAspectRatio() {
        return aspectWidth / aspectHeight;
    }

    @Override
    public synchronized boolean setResolution(int w, int h) {
        if (w < 1 || h < 1 || w > maxWidth || h > maxHeight || w * h > maxWidth * maxHeight) {
            throw new IllegalArgumentException("unsupported resolution");
        }
        FriendlyByteBuf buffer = record(OP_RESOLUTION);
        if (buffer != null) {
            buffer.writeVarInt(w);
            buffer.writeVarInt(h);
        }
        boolean sizeChanged = data.setSize(w, h);
        boolean viewportChanged = setViewport(w, h);
        if (sizeChanged && !viewportChanged) {
            signalResized(w, h);
        }
        return sizeChanged || viewportChanged;
    }

    @Override
    public synchronized boolean setViewport(int w, int h) {
        if (w < 1 || h < 1 || w > data.width() || h > data.height()) {
            throw new IllegalArgumentException("unsupported viewport resolution");
        }
        FriendlyByteBuf buffer = record(OP_VIEWPORT);
        if (buffer != null) {
            buffer.writeVarInt(w);
            buffer.writeVarInt(h);
        }
        if (w == viewportWidth && h == viewportHeight) {
            return false;
        }
        viewportWidth = w;
        viewportHeight = h;
        signalResized(w, h);
        return true;
    }

    private void signalResized(int w, int h) {
        if (node() != null && isRecording()) {
            node().sendToReachable("computer.signal", "screen_resized", w, h);
        }
    }

    @Override
    public synchronized int getViewportWidth() {
        return viewportWidth;
    }

    @Override
    public synchronized int getViewportHeight() {
        return viewportHeight;
    }

    @Override
    public void setMaximumColorDepth(ColorDepth depth) {
        maxDepth = depth;
    }

    @Override
    public ColorDepth getMaximumColorDepth() {
        return maxDepth;
    }

    @Override
    public boolean renderText() {
        return isVisible();
    }

    @Override
    public int renderWidth() {
        return viewportWidth * 8;
    }

    @Override
    public int renderHeight() {
        return viewportHeight * 16;
    }

    @Override
    public void setRenderingEnabled(boolean enabled) {
        renderingEnabled = enabled;
    }

    @Override
    public boolean isRenderingEnabled() {
        return renderingEnabled;
    }

    // ----------------------------------------------------------------------- //
    // Input from players, on the server

    @Override
    public void keyDown(char character, int code, Player player) {
        sendToKeyboards("keyboard.keyDown", player, character, code);
    }

    @Override
    public void keyUp(char character, int code, Player player) {
        sendToKeyboards("keyboard.keyUp", player, character, code);
    }

    @Override
    public void clipboard(String value, Player player) {
        sendToKeyboards("keyboard.clipboard", player, value);
    }

    @Override
    public void mouseDown(double x, double y, int button, Player player) {
        sendMouseEvent(player, "touch", x, y, button);
    }

    @Override
    public void mouseDrag(double x, double y, int button, Player player) {
        sendMouseEvent(player, "drag", x, y, button);
    }

    @Override
    public void mouseUp(double x, double y, int button, Player player) {
        sendMouseEvent(player, "drop", x, y, button);
    }

    @Override
    public void mouseScroll(double x, double y, int delta, Player player) {
        sendMouseEvent(player, "scroll", x, y, delta);
    }

    private void sendToKeyboards(String name, Object... values) {
        for (Node input : inputNodes.get()) {
            input.sendToNeighbors(name, values);
        }
    }

    private void sendMouseEvent(Player player, String name, double x, double y, int data) {
        if (node() == null) {
            return;
        }
        List<Object> args = new ArrayList<>();
        args.add(player);
        args.add(name);
        if (precisionMode) {
            args.add(x);
            args.add(y);
        } else {
            args.add((int) x + 1);
            args.add((int) y + 1);
        }
        args.add(data);
        if (ConfigModules.get(ComputerConfig.class).inputUsername) {
            args.add(player.getName().getString());
        }
        node().sendToReachable("computer.checked_signal", args.toArray());
    }

    // ----------------------------------------------------------------------- //

    private CompoundTag saveSettings(CompoundTag nbt) {
        nbt.putBoolean(TAG_IS_ON, isDisplaying);
        nbt.putBoolean(TAG_HAS_POWER, hasPower);
        nbt.putInt(TAG_MAX_WIDTH, maxWidth);
        nbt.putInt(TAG_MAX_HEIGHT, maxHeight);
        nbt.putBoolean(TAG_PRECISE, precisionMode);
        nbt.putBoolean(TAG_INVERT_TOUCH_MODE, invertTouchMode);
        nbt.putInt(TAG_VIEWPORT_WIDTH, viewportWidth);
        nbt.putInt(TAG_VIEWPORT_HEIGHT, viewportHeight);
        return nbt;
    }

    private void loadSettings(CompoundTag nbt) {
        if (nbt.contains(TAG_IS_ON)) {
            isDisplaying = nbt.getBoolean(TAG_IS_ON);
        }
        if (nbt.contains(TAG_HAS_POWER)) {
            hasPower = nbt.getBoolean(TAG_HAS_POWER);
        }
        if (nbt.contains(TAG_MAX_WIDTH) && nbt.contains(TAG_MAX_HEIGHT)) {
            maxWidth = Math.max(1, nbt.getInt(TAG_MAX_WIDTH));
            maxHeight = Math.max(1, nbt.getInt(TAG_MAX_HEIGHT));
            fullyLitCost = computeFullyLitCost();
        }
        precisionMode = nbt.getBoolean(TAG_PRECISE);
        invertTouchMode = nbt.getBoolean(TAG_INVERT_TOUCH_MODE);
        if (nbt.contains(TAG_VIEWPORT_WIDTH)) {
            viewportWidth = Math.max(1, Math.min(data.width(), nbt.getInt(TAG_VIEWPORT_WIDTH)));
            viewportHeight = Math.max(1, Math.min(data.height(), nbt.getInt(TAG_VIEWPORT_HEIGHT)));
        } else {
            viewportWidth = data.width();
            viewportHeight = data.height();
        }
    }

    public synchronized CompoundTag saveClientState() {
        CompoundTag nbt = saveSettings(new CompoundTag());
        CompoundTag buffer = new CompoundTag();
        data.save(buffer);
        nbt.put(TAG_BUFFER, buffer);
        return nbt;
    }

    public synchronized void loadClientState(CompoundTag nbt) {
        data.load(nbt.getCompound(TAG_BUFFER));
        loadSettings(nbt);
    }

    /** The name of the file the buffer is saved to, so chunks don't grow by the screen's contents. */
    private @Nullable String externalName() {
        return node() == null || node().address() == null ? null : node().address() + "_buffer";
    }

    @Override
    public synchronized void load(CompoundTag nbt) {
        super.load(nbt);
        String name = externalName();
        if (name != null) {
            CompoundTag buffer = SaveHandler.INSTANCE.load(nbt, name);
            if (!buffer.isEmpty()) {
                data.load(buffer);
            }
        }
        loadSettings(nbt);
    }

    @Override
    public synchronized void save(CompoundTag nbt) {
        super.save(nbt);
        String name = externalName();
        SaveHandler.Location location = SaveHandler.Location.of(host);
        if (name != null && location != null) {
            CompoundTag buffer = new CompoundTag();
            data.save(buffer);
            SaveHandler.INSTANCE.scheduleSave(location, nbt, name, buffer);
        }
        saveSettings(nbt);
    }
}
