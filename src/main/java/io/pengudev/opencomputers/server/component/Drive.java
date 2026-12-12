package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.fs.Label;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.FileSystemConfig;
import io.pengudev.opencomputers.server.SaveHandler;
import io.pengudev.opencomputers.server.fs.FileSystemAPIImpl;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * The {@code drive} component: a hard drive or floppy in unmanaged mode, giving raw access to its sectors instead
 * of a file system.
 * <p>
 * The contents are saved to a separate file, {@code <world>/opencomputers/<address>.bin},
 * so the chunk data doesn't grow by megabytes per drive.
 */
public class Drive extends ManagedEnvironment implements DeviceInfo {

    public static final int SECTOR_SIZE = 512;

    // Call budget costs per speed, which is in [0, 5].
    private static final double[] READ_SECTOR_COSTS = { 1.0 / 10, 1.0 / 20, 1.0 / 30, 1.0 / 40, 1.0 / 50, 1.0 / 60 };
    private static final double[] WRITE_SECTOR_COSTS = { 1.0 / 5, 1.0 / 10, 1.0 / 15, 1.0 / 20, 1.0 / 25, 1.0 / 30 };
    private static final double[] READ_BYTE_COSTS = { 1.0 / 48, 1.0 / 64, 1.0 / 80, 1.0 / 96, 1.0 / 112, 1.0 / 128 };
    private static final double[] WRITE_BYTE_COSTS = { 1.0 / 24, 1.0 / 32, 1.0 / 40, 1.0 / 48, 1.0 / 56, 1.0 / 64 };

    private static final String TAG_HEAD_POS = "headPos";

    private final int capacity;
    private final int platterCount;
    private final @Nullable Label label;
    private final @Nullable EnvironmentHost host;
    private final @Nullable String sound;
    private final int speed;
    private final boolean locked;

    private final byte[] data;
    private final int sectorCount;
    private final int sectorsPerPlatter;
    private int headPos;

    private Map<String, String> deviceInfo;

    /**
     * @param capacity     the capacity in bytes
     * @param platterCount the number of platters, which determines seek times
     * @param speed        the speed, in [0, 5]
     * @param locked       whether the drive is read-only
     */
    public Drive(int capacity, int platterCount, @Nullable Label label, @Nullable EnvironmentHost host,
                 @Nullable String sound, int speed, boolean locked) {
        this.capacity = Math.max(0, capacity);
        this.platterCount = Math.max(1, platterCount);
        this.label = label;
        this.host = host;
        this.sound = sound;
        this.speed = Math.max(0, Math.min(5, speed));
        this.locked = locked;
        this.data = new byte[this.capacity];
        this.sectorCount = this.capacity / SECTOR_SIZE;
        this.sectorsPerPlatter = Math.max(1, sectorCount / this.platterCount);
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network)
                .withComponent("drive", Visibility.Neighbors)
                .withConnector()
                .create());
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        if (deviceInfo == null) {
            deviceInfo = Map.of(
                    DeviceAttribute.Class, DeviceClass.Disk,
                    DeviceAttribute.Description, "Hard disk drive",
                    DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                    DeviceAttribute.Product, "MPD" + (capacity / 1024) + "L" + platterCount,
                    DeviceAttribute.Capacity, String.valueOf((int) (capacity * 1.024)),
                    DeviceAttribute.Size, String.valueOf(capacity),
                    DeviceAttribute.Clock, ((int) (2000 / READ_SECTOR_COSTS[speed]) / 100) + "/" +
                            ((int) (2000 / WRITE_SECTOR_COSTS[speed]) / 100) + "/" +
                            ((int) (2000 / READ_BYTE_COSTS[speed]) / 100) + "/" +
                            ((int) (2000 / WRITE_BYTE_COSTS[speed]) / 100));
        }
        return deviceInfo;
    }

    // ----------------------------------------------------------------------- //

    @Callback(direct = true, doc = "function():string -- Get the current label of the drive.")
    public synchronized Object[] getLabel(Context context, Arguments args) {
        return label == null ? null : new Object[] { label.getLabel() };
    }

    @Callback(doc = "function(value:string):string -- Sets the label of the drive. Returns the new value, which may be truncated.")
    public synchronized Object[] setLabel(Context context, Arguments args) throws Exception {
        if (locked) {
            throw new Exception(ErrorMessage.READONLY_DRIVE);
        }
        if (label == null) {
            throw new Exception(ErrorMessage.DOES_NOT_SUPPORT_LABELING);
        }
        label.setLabel(args.checkAny(0) == null ? null : args.checkString(0));
        return new Object[] { label.getLabel() };
    }

    @Callback(direct = true, doc = "function():number -- Returns the total capacity of the drive, in bytes.")
    public Object[] getCapacity(Context context, Arguments args) {
        return new Object[] { capacity };
    }

    @Callback(direct = true, doc = "function():number -- Returns the size of a single sector on the drive, in bytes.")
    public Object[] getSectorSize(Context context, Arguments args) {
        return new Object[] { SECTOR_SIZE };
    }

    @Callback(direct = true, doc = "function():number -- Returns the number of platters in the drive.")
    public Object[] getPlatterCount(Context context, Arguments args) {
        return new Object[] { platterCount };
    }

    @Callback(direct = true,
              doc = "function(sector:number):string -- Read the current contents of the specified sector.")
    public synchronized Object[] readSector(Context context, Arguments args) {
        context.consumeCallBudget(READ_SECTOR_COSTS[speed]);
        int sector = moveToSector(context, validateSector(args.checkInteger(0) - 1));
        diskActivity();
        byte[] sectorData = new byte[SECTOR_SIZE];
        System.arraycopy(data, sector * SECTOR_SIZE, sectorData, 0, SECTOR_SIZE);
        return new Object[] { sectorData };
    }

    @Callback(direct = true,
              doc = "function(sector:number, value:string) -- Write the specified contents to the specified sector.")
    public synchronized Object[] writeSector(Context context, Arguments args) throws Exception {
        if (locked) {
            throw new Exception(ErrorMessage.READONLY_DRIVE);
        }
        context.consumeCallBudget(WRITE_SECTOR_COSTS[speed]);
        byte[] sectorData = args.checkByteArray(1);
        int sector = moveToSector(context, validateSector(args.checkInteger(0) - 1));
        diskActivity();
        System.arraycopy(sectorData, 0, data, sector * SECTOR_SIZE, Math.min(SECTOR_SIZE, sectorData.length));
        return null;
    }

    @Callback(direct = true, doc = "function(offset:number):number -- Read a single byte at the specified offset.")
    public synchronized Object[] readByte(Context context, Arguments args) {
        context.consumeCallBudget(READ_BYTE_COSTS[speed]);
        int offset = args.checkInteger(0) - 1;
        moveToSector(context, validateSector(offsetSector(offset)));
        diskActivity();
        return new Object[] { data[offset] };
    }

    @Callback(direct = true,
              doc = "function(offset:number, value:number) -- Write a single byte to the specified offset.")
    public synchronized Object[] writeByte(Context context, Arguments args) throws Exception {
        if (locked) {
            throw new Exception(ErrorMessage.READONLY_DRIVE);
        }
        context.consumeCallBudget(WRITE_BYTE_COSTS[speed]);
        int offset = args.checkInteger(0) - 1;
        byte value = (byte) args.checkInteger(1);
        moveToSector(context, validateSector(offsetSector(offset)));
        diskActivity();
        data[offset] = value;
        return null;
    }

    // ----------------------------------------------------------------------- //

    private int validateSector(int sector) {
        if (sector < 0 || sector >= sectorCount) {
            throw new IllegalArgumentException(ErrorMessage.INVALID_OFFSET);
        }
        return sector;
    }

    // Floored, so negative offsets map to invalid sectors instead of sector 0.
    private static int offsetSector(int offset) {
        return Math.floorDiv(offset, SECTOR_SIZE);
    }

    private int sectorToHeadPos(int sector) {
        return sector % sectorsPerPlatter;
    }

    private int moveToSector(Context context, int sector) {
        int newHeadPos = sectorToHeadPos(sector);
        if (headPos != newHeadPos) {
            FileSystemConfig config = ConfigModules.get(FileSystemConfig.class);
            if (Math.abs(headPos - newHeadPos) > config.sectorSeekThreshold) {
                context.pause(config.sectorSeekTime);
            }
            headPos = newHeadPos;
        }
        return sector;
    }

    private void diskActivity() {
        if (sound != null && host != null && node() != null) {
            FileSystemComponent.DiskActivity.report(node(), host, sound);
        }
    }

    // ----------------------------------------------------------------------- //

    /** The file the contents are saved to, or null if there is no world (or the node has no address yet). */
    protected @Nullable Path dataFile() {
        MinecraftServer server = OpenComputers.getMinecraftServer();
        String address = node() == null ? null : node().address();
        if (server == null || address == null) {
            return null;
        }
        return server.getWorldPath(LevelResource.ROOT).resolve(FileSystemAPIImpl.SAVE_FOLDER)
                .resolve(address + ".bin");
    }

    @Override
    public synchronized void load(CompoundTag nbt) {
        super.load(nbt);
        Path file = dataFile();
        if (file != null) {
            try {
                byte[] bytes = SaveHandler.INSTANCE.read(file);
                if (bytes != null) {
                    try (InputStream in = new GZIPInputStream(new ByteArrayInputStream(bytes))) {
                        in.readNBytes(data, 0, data.length);
                    }
                }
            } catch (IOException e) {
                OpenComputers.log().warn("Failed loading drive contents for '{}'.", node().address(), e);
            }
        }
        headPos = Math.max(0, Math.min(sectorToHeadPos(Math.max(0, sectorCount - 1)), nbt.getInt(TAG_HEAD_POS)));
        if (label != null) {
            label.load(nbt);
        }
    }

    @Override
    public synchronized void save(CompoundTag nbt) {
        super.save(nbt);
        Path file = dataFile();
        if (file != null) {
            try {
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                try (GZIPOutputStream out = new GZIPOutputStream(bytes)) {
                    out.write(data);
                }
                SaveHandler.INSTANCE.scheduleWrite(file, bytes.toByteArray());
            } catch (IOException e) {
                OpenComputers.log().warn("Failed saving drive contents for '{}'.", node().address(), e);
            }
        }
        nbt.putInt(TAG_HEAD_POS, headPos);
        if (label != null) {
            label.save(nbt);
        }
    }
}
