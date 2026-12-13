package io.pengudev.opencomputers.common.blockentity;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Analyzable;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.SidedEnvironment;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.BlockEntityEnvironment;
import io.pengudev.opencomputers.common.block.HologramBlock;
import io.pengudev.opencomputers.common.hologram.HologramVolume;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.common.network.packet.HologramStatePacket;
import io.pengudev.opencomputers.common.network.packet.HologramVolumePacket;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.HologramConfig;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import org.jetbrains.annotations.Nullable;

import java.util.BitSet;
import java.util.Map;

public class HologramBlockEntity extends BlockEntityEnvironment implements SidedEnvironment, Analyzable, DeviceInfo {

    private static final int[][] DEFAULT_PALETTES = { { 0x00FF00 }, { 0xFF0000, 0x00FF00, 0x0000FF } };

    private static final String TAG_VOLUME = "oc:volume";
    private static final String TAG_COLORS = "oc:colors";
    private static final String TAG_SCALE = "oc:scale";
    private static final String TAG_OFFSET_X = "oc:offsetX";
    private static final String TAG_OFFSET_Y = "oc:offsetY";
    private static final String TAG_OFFSET_Z = "oc:offsetZ";
    private static final String TAG_ROTATION = "oc:rotation";
    private static final String TAG_ROTATION_SPEED = "oc:rotationSpeed";
    private static final String TAG_POWERED = "oc:hasPower";

    private final int tier;
    private final HologramVolume volume = new HologramVolume();
    private final int[] palette;

    private double scale = 1;
    private double translationX;
    private double translationY;
    private double translationZ;
    private final float[] rotation = new float[4];
    private final float[] rotationSpeed = new float[4];
    private boolean hasPower = true;

    private boolean stateDirty;
    /** Client side: bumped whenever the voxels or palette change, so the renderer knows to rebuild its mesh. */
    private int version;

    public HologramBlockEntity(BlockPos pos, BlockState state) {
        super(OCBlockEntities.HOLOGRAM.get(), pos, state);
        tier = state.getBlock() instanceof HologramBlock block ? block.tier() : 0;
        palette = DEFAULT_PALETTES[Math.min(tier, DEFAULT_PALETTES.length - 1)].clone();
        node = NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network)
                .withComponent("hologram")
                .withConnector()
                .create();
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return Map.of(
                DeviceAttribute.Class, DeviceClass.Display,
                DeviceAttribute.Description, "Holographic projector",
                DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                DeviceAttribute.Product, "VirtualViewer H1-" + (tier + 1),
                DeviceAttribute.Capacity, String.valueOf(HologramVolume.COLUMNS * HologramVolume.HEIGHT),
                DeviceAttribute.Width, String.valueOf(palette.length));
    }

    @Override
    public @Nullable Node sidedNode(Direction side) {
        return side == Direction.DOWN ? node : null;
    }

    @Override
    public boolean canConnect(Direction side) {
        return side == Direction.DOWN;
    }

    @Override
    public Node[] onAnalyze(ItemStack analyzer, UseOnContext context) {
        return new Node[] { node };
    }

    // ----------------------------------------------------------------------- //

    public int tier() {
        return tier;
    }

    public HologramVolume volume() {
        return volume;
    }

    public int color(int value) {
        return palette[value - 1];
    }

    public int version() {
        return version;
    }

    public double scale() {
        return scale;
    }

    public double translationX() {
        return translationX;
    }

    public double translationY() {
        return translationY;
    }

    public double translationZ() {
        return translationZ;
    }

    public float[] rotation() {
        return rotation;
    }

    public float[] rotationSpeed() {
        return rotationSpeed;
    }

    public boolean hasPower() {
        return hasPower;
    }

    public Direction facing() {
        return getBlockState().hasProperty(HologramBlock.FACING) ? getBlockState().getValue(HologramBlock.FACING) :
                Direction.SOUTH;
    }

    @Override
    public AABB getRenderBoundingBox() {
        double halfWidth = 1.5 * scale;
        double x = Math.abs(translationX * 3 * scale) + halfWidth;
        double z = Math.abs(translationZ * 3 * scale) + halfWidth;
        double y = (translationY * 2 + 2) * scale + 0.5;
        double radius = Math.sqrt(x * x + y * y + z * z);
        return new AABB(worldPosition).inflate(radius);
    }

    // ----------------------------------------------------------------------- //

    @Callback(doc = "function() -- Clears the hologram.")
    public synchronized Object[] clear(Context context, Arguments args) {
        volume.clear();
        return null;
    }

    @Callback(direct = true,
              doc = "function(x:number, y:number, z:number):number -- Returns the value for the " +
                      "specified voxel.")
    public synchronized Object[] get(Context context, Arguments args) {
        return new Object[] { volume.get(checkX(args, 0), checkY(args, 1), checkZ(args, 2)) };
    }

    @Callback(direct = true,
              limit = 256,
              doc = "function(x:number, y:number, z:number, value:number or " +
                      "boolean) -- Set the value for the specified voxel.")
    public synchronized Object[] set(Context context, Arguments args) {
        int x = checkX(args, 0);
        int y = checkY(args, 1);
        int z = checkZ(args, 2);
        volume.set(x, y, z, checkValue(args, 3));
        return null;
    }

    @Callback(direct = true,
              limit = 128,
              doc = "function(x:number, z:number[, minY:number], maxY:number, " +
                      "value:number or boolean) -- Fills an interval of a column with the specified value.")
    public synchronized Object[] fill(Context context, Arguments args) {
        int x = checkX(args, 0);
        int z = checkZ(args, 1);
        int minY;
        int maxY;
        int value;
        if (args.count() > 4) {
            minY = clampY(args.checkInteger(2));
            maxY = clampY(args.checkInteger(3));
            value = checkValue(args, 4);
        } else {
            minY = 1;
            maxY = clampY(args.checkInteger(2));
            value = checkValue(args, 3);
        }
        if (minY > maxY) {
            throw new IllegalArgumentException(ErrorMessage.INTERVAL_IS_EMPTY);
        }
        int mask = (0xFFFFFFFF >>> (31 - (maxY - minY))) << (minY - 1);
        volume.fill(HologramVolume.column(x, z), mask, value);
        return null;
    }

    private static int clampY(int y) {
        return Math.min(HologramVolume.HEIGHT, Math.max(1, y));
    }

    @Callback(doc = "function(data:string) -- Set the raw buffer to the specified byte array, where each byte " +
            "represents a voxel color. Nesting is x,z,y.")
    public Object[] setRaw(Context context, Arguments args) {
        byte[] data = args.checkByteArray(0);
        int width = HologramVolume.WIDTH;
        int height = HologramVolume.HEIGHT;
        synchronized (this) {
            for (int x = 0; x < width; x++) {
                for (int z = 0; z < width; z++) {
                    int offset = z * height + x * height * width;
                    if (data.length < offset + height) {
                        continue;
                    }
                    int low = 0;
                    int high = 0;
                    for (int y = 0; y < height; y++) {
                        int value = data[offset + y];
                        low |= (value & 1) << y;
                        high |= ((value & 3) >>> 1) << y;
                    }
                    volume.setColumn(HologramVolume.column(x, z), low, high);
                }
            }
        }
        context.pause(ConfigModules.get(HologramConfig.class).setRawDelay);
        return null;
    }

    @Callback(doc = "function(x:number, z:number, sx:number, sz:number, tx:number, tz:number) -- Copies an area " +
            "of columns by the specified translation.")
    public Object[] copy(Context context, Arguments args) {
        int x = checkX(args, 0);
        int z = checkZ(args, 1);
        int w = args.checkInteger(2);
        int h = args.checkInteger(3);
        int tx = args.checkInteger(4);
        int tz = args.checkInteger(5);
        if (w <= 0 || h <= 0 || tx == 0 && tz == 0) {
            return null;
        }
        int width = HologramVolume.WIDTH;
        int fromX = Math.max(0, x + tx);
        int untilX = Math.min(width, x + tx + w);
        int fromZ = Math.max(0, z + tz);
        int untilZ = Math.min(width, z + tz + h);
        int area = Math.max(0, untilX - fromX) * Math.max(0, untilZ - fromZ);
        synchronized (this) {
            int[] lows = new int[area];
            int[] highs = new int[area];
            boolean[] present = new boolean[area];
            int i = 0;
            for (int nz = fromZ; nz < untilZ; nz++) {
                for (int nx = fromX; nx < untilX; nx++, i++) {
                    int ox = nx - tx;
                    int oz = nz - tz;
                    if (ox >= 0 && ox < width && oz >= 0 && oz < width) {
                        int column = HologramVolume.column(ox, oz);
                        lows[i] = volume.low(column);
                        highs[i] = volume.high(column);
                        present[i] = true;
                    }
                }
            }
            i = 0;
            for (int nz = fromZ; nz < untilZ; nz++) {
                for (int nx = fromX; nx < untilX; nx++, i++) {
                    if (present[i]) {
                        volume.setColumn(HologramVolume.column(nx, nz), lows[i], highs[i]);
                    }
                }
            }
        }
        context.pause(Math.max(0, area / (double) HologramVolume.COLUMNS - 0.25));
        return null;
    }

    @Callback(direct = true, doc = "function():number -- Returns the render scale of the hologram.")
    public Object[] getScale(Context context, Arguments args) {
        return new Object[] { scale };
    }

    @Callback(doc = "function(value:number) -- Set the render scale. A larger scale consumes more energy.")
    public synchronized Object[] setScale(Context context, Arguments args) {
        double max = ConfigModules.get(HologramConfig.class).maxScale(tier);
        scale = Math.max(1 / 3.0, Math.min(max, args.checkDouble(0)));
        stateDirty = true;
        return null;
    }

    @Callback(direct = true,
              doc = "function():number, number, number -- Returns the relative render projection " +
                      "offsets of the hologram.")
    public Object[] getTranslation(Context context, Arguments args) {
        return new Object[] { translationX, translationY, translationZ };
    }

    @Callback(doc = "function(tx:number, ty:number, tz:number) -- Sets the relative render projection offsets of " +
            "the hologram.")
    public synchronized Object[] setTranslation(Context context, Arguments args) {
        double max = ConfigModules.get(HologramConfig.class).maxTranslation(tier);
        double x = args.checkDouble(0);
        double y = args.checkDouble(1);
        double z = args.checkDouble(2);
        translationX = Math.max(-max, Math.min(max, x));
        translationY = Math.max(0, Math.min(max * 2, y));
        translationZ = Math.max(-max, Math.min(max, z));
        stateDirty = true;
        return null;
    }

    @Callback(direct = true, doc = "function():number -- The color depth supported by the hologram.")
    public Object[] maxDepth(Context context, Arguments args) {
        return new Object[] { tier + 1 };
    }

    @Callback(doc = "function(index:number):number -- Get the color defined for the specified value.")
    public synchronized Object[] getPaletteColor(Context context, Arguments args) {
        return new Object[] { palette[checkPaletteIndex(args)] };
    }

    @Callback(doc = "function(index:number, value:number):number -- Set the color defined for the specified value.")
    public synchronized Object[] setPaletteColor(Context context, Arguments args) {
        int index = checkPaletteIndex(args);
        int value = args.checkInteger(1) & 0xFFFFFF;
        int old = palette[index];
        palette[index] = value;
        stateDirty = true;
        return new Object[] { old };
    }

    @Callback(doc = "function(angle:number, x:number, y:number, z:number):boolean -- Set the base rotation of the " +
            "displayed hologram.")
    public synchronized Object[] setRotation(Context context, Arguments args) {
        if (tier == 0) {
            return new Object[] { null, ErrorMessage.NOT_SUPPORTED };
        }
        rotation[0] = (float) (args.checkDouble(0) % 360);
        rotation[1] = (float) args.checkDouble(1);
        rotation[2] = (float) args.checkDouble(2);
        rotation[3] = (float) args.checkDouble(3);
        stateDirty = true;
        return new Object[] { true };
    }

    @Callback(doc = "function(speed:number, x:number, y:number, z:number):boolean -- Set the rotation speed of " +
            "the displayed hologram.")
    public synchronized Object[] setRotationSpeed(Context context, Arguments args) {
        if (tier == 0) {
            return new Object[] { null, ErrorMessage.NOT_SUPPORTED };
        }
        rotationSpeed[0] = (float) Math.max(-360 * 4, Math.min(360 * 4, args.checkDouble(0)));
        rotationSpeed[1] = (float) args.checkDouble(1);
        rotationSpeed[2] = (float) args.checkDouble(2);
        rotationSpeed[3] = (float) args.checkDouble(3);
        stateDirty = true;
        return new Object[] { true };
    }

    @Callback(direct = true, doc = "function():number, number, number -- Get the dimension of the x,y,z axes.")
    public Object[] getDimensions(Context context, Arguments args) {
        return new Object[] { HologramVolume.WIDTH, HologramVolume.HEIGHT, HologramVolume.WIDTH };
    }

    private static int checkX(Arguments args, int index) {
        return checkCoordinate(args, index, HologramVolume.WIDTH, "x");
    }

    private static int checkY(Arguments args, int index) {
        return checkCoordinate(args, index, HologramVolume.HEIGHT, "y");
    }

    private static int checkZ(Arguments args, int index) {
        return checkCoordinate(args, index, HologramVolume.WIDTH, "z");
    }

    private static int checkCoordinate(Arguments args, int index, int size, String name) {
        int value = args.checkInteger(index) - 1;
        if (value < 0 || value >= size) {
            throw new ArrayIndexOutOfBoundsException(name);
        }
        return value;
    }

    private int checkValue(Arguments args, int index) {
        int value = args.isBoolean(index) ? (args.checkBoolean(index) ? 1 : 0) : args.checkInteger(index);
        if (value < 0 || value > palette.length) {
            throw new IllegalArgumentException("invalid value");
        }
        return value;
    }

    private int checkPaletteIndex(Arguments args) {
        int index = args.checkInteger(0);
        if (index < 1 || index > palette.length) {
            throw new ArrayIndexOutOfBoundsException();
        }
        return index - 1;
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void serverTick() {
        super.serverTick();
        PowerConfig power = ConfigModules.get(PowerConfig.class);
        long frequency = (long) power.tickFrequency;
        if (level.getGameTime() % frequency == 0) {
            double cost;
            synchronized (this) {
                cost = ConfigModules.get(HologramConfig.class).cost * volume.litRatio() * scale * frequency;
            }
            boolean powered = cost <= 0 || power.ignorePower ||
                    node instanceof Connector connector && connector.tryChangeBuffer(-cost);
            if (powered != hasPower) {
                hasPower = powered;
                stateDirty = true;
            }
        }
        HologramVolumePacket voxels = null;
        HologramStatePacket state = null;
        synchronized (this) {
            if (!volume.dirty().isEmpty()) {
                voxels = volumePacket();
                volume.clearDirty();
                setChanged();
            }
            if (stateDirty) {
                state = new HologramStatePacket(worldPosition, saveState(new CompoundTag()));
                stateDirty = false;
                setChanged();
            }
        }
        if (voxels != null) {
            NetworkService.sendToAllPlayersTrackingChunk(level.getChunkAt(worldPosition), voxels);
        }
        if (state != null) {
            NetworkService.sendToAllPlayersTrackingChunk(level.getChunkAt(worldPosition), state);
        }
    }

    /**
     * The changed columns, or, when more changed than there are lit columns, a reset with the lit columns only, so
     * clearing it or redrawing all of it sends as little as possible.
     */
    private HologramVolumePacket volumePacket() {
        BitSet dirty = volume.dirty();
        int lit = (int) Math.round(volume.litRatio() * HologramVolume.COLUMNS);
        boolean reset = dirty.cardinality() > lit;
        BitSet columns = dirty;
        if (reset) {
            columns = new BitSet(HologramVolume.COLUMNS);
            for (int column = 0; column < HologramVolume.COLUMNS; column++) {
                if (volume.solid(column) != 0) {
                    columns.set(column);
                }
            }
        }
        int count = columns.cardinality();
        int[] indices = new int[count];
        int[] lows = new int[count];
        int[] highs = new int[count];
        int i = 0;
        for (int column = columns.nextSetBit(0); column >= 0; column = columns.nextSetBit(column + 1), i++) {
            indices[i] = column;
            lows[i] = volume.low(column);
            highs[i] = volume.high(column);
        }
        return new HologramVolumePacket(worldPosition, reset, indices, lows, highs);
    }

    public synchronized void applyVolume(HologramVolumePacket packet) {
        if (packet.reset()) {
            volume.clear();
        }
        for (int i = 0; i < packet.columns().length; i++) {
            if (packet.columns()[i] < HologramVolume.COLUMNS) {
                volume.setColumn(packet.columns()[i], packet.lows()[i], packet.highs()[i]);
            }
        }
        volume.clearDirty();
        version++;
    }

    public synchronized void applyState(CompoundTag tag) {
        int[] colors = palette.clone();
        loadState(tag);
        if (!java.util.Arrays.equals(colors, palette)) {
            version++;
        }
    }

    // ----------------------------------------------------------------------- //

    private CompoundTag saveState(CompoundTag tag) {
        tag.putIntArray(TAG_COLORS, palette.clone());
        tag.putDouble(TAG_SCALE, scale);
        tag.putDouble(TAG_OFFSET_X, translationX);
        tag.putDouble(TAG_OFFSET_Y, translationY);
        tag.putDouble(TAG_OFFSET_Z, translationZ);
        tag.put(TAG_ROTATION, floats(rotation));
        tag.put(TAG_ROTATION_SPEED, floats(rotationSpeed));
        tag.putBoolean(TAG_POWERED, hasPower);
        return tag;
    }

    private void loadState(CompoundTag tag) {
        int[] colors = tag.getIntArray(TAG_COLORS);
        System.arraycopy(colors, 0, palette, 0, Math.min(colors.length, palette.length));
        scale = tag.contains(TAG_SCALE) ? tag.getDouble(TAG_SCALE) : 1;
        translationX = tag.getDouble(TAG_OFFSET_X);
        translationY = tag.getDouble(TAG_OFFSET_Y);
        translationZ = tag.getDouble(TAG_OFFSET_Z);
        readFloats(tag.getList(TAG_ROTATION, net.minecraft.nbt.Tag.TAG_FLOAT), rotation);
        readFloats(tag.getList(TAG_ROTATION_SPEED, net.minecraft.nbt.Tag.TAG_FLOAT), rotationSpeed);
        hasPower = !tag.contains(TAG_POWERED) || tag.getBoolean(TAG_POWERED);
    }

    private static net.minecraft.nbt.ListTag floats(float[] values) {
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
        for (float value : values) {
            list.add(net.minecraft.nbt.FloatTag.valueOf(value));
        }
        return list;
    }

    private static void readFloats(net.minecraft.nbt.ListTag list, float[] into) {
        for (int i = 0; i < into.length; i++) {
            into[i] = i < list.size() ? list.getFloat(i) : 0;
        }
    }

    @Override
    public synchronized void load(CompoundTag tag) {
        super.load(tag);
        volume.load(tag.getIntArray(TAG_VOLUME));
        volume.clearDirty();
        loadState(tag);
        version++;
    }

    @Override
    protected synchronized void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putIntArray(TAG_VOLUME, volume.toArray());
        saveState(tag);
    }

    @Override
    public synchronized CompoundTag getUpdateTag() {
        CompoundTag tag = saveState(new CompoundTag());
        tag.putIntArray(TAG_VOLUME, volume.toArray());
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        synchronized (this) {
            volume.load(tag.getIntArray(TAG_VOLUME));
            volume.clearDirty();
            loadState(tag);
            version++;
        }
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet) {
        handleUpdateTag(packet.getTag() == null ? new CompoundTag() : packet.getTag());
    }
}
