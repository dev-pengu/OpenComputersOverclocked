package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.event.FileSystemAccessEvent;
import io.pengudev.opencomputers.api.fs.FileSystem;
import io.pengudev.opencomputers.api.fs.Handle;
import io.pengudev.opencomputers.api.fs.Label;
import io.pengudev.opencomputers.api.fs.Mode;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.common.network.packet.FileSystemActivityPacket;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.FileSystemConfig;
import io.pengudev.opencomputers.config.module.NetworkConfig;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.network.PacketDistributor;

import org.jetbrains.annotations.Nullable;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.*;

/**
 * The {@code filesystem} component: makes a {@link FileSystem} available to computers. Created
 * through {@link io.pengudev.opencomputers.api.module.FileSystemAPI#asManagedEnvironment}.
 *
 * <p>
 * File handles are owned by the computer that opened them, and closed when that computer stops
 * or disconnects. All operations synchronize on the file system, which buffered file systems also
 * hold while saving.
 */
public class FileSystemComponent extends ManagedEnvironment implements DeviceInfo {

    // Call budget costs per speed tier: faster drives allow more operations per tick.
    private static final double[] READ_COSTS = {
            1.0 / 1, 1.0 / 4, 1.0 / 7, 1.0 / 10, 1.0 / 13, 1.0 / 15
    };
    private static final double[] SEEK_COSTS = {
            1.0 / 1, 1.0 / 4, 1.0 / 7, 1.0 / 10, 1.0 / 13, 1.0 / 15
    };
    private static final double[] WRITE_COSTS = {
            1.0 / 1, 1.0 / 2, 1.0 / 3, 1.0 / 4, 1.0 / 5, 1.0 / 6
    };

    private final FileSystem fileSystem;
    private final @Nullable Label label;
    private final @Nullable EnvironmentHost host;
    private final @Nullable String sound;
    private final int speed;

    /** Handles opened by each computer, by the address of the computer's node. */
    private final Map<String, Set<Integer>> owners = new HashMap<>();

    private Map<String, String> deviceInfo;

    /**
     * @param speed the speed tier, in [0, 5]; see {@link #READ_COSTS}
     */
    public FileSystemComponent(
                               FileSystem fileSystem,
                               @Nullable Label label,
                               @Nullable EnvironmentHost host,
                               @Nullable String sound,
                               int speed) {
        this.fileSystem = fileSystem;
        this.label = label;
        this.host = host;
        this.sound = sound;
        this.speed = Math.max(0, Math.min(5, speed));
        setNode(
                NetworkAPIImpl.INSTANCE
                        .newNode(this, Visibility.Network)
                        .withComponent("filesystem", Visibility.Neighbors)
                        .withConnector()
                        .create());
    }

    public FileSystem fileSystem() {
        return fileSystem;
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        if (deviceInfo == null) {
            long space = fileSystem.spaceTotal();
            deviceInfo = Map.of(
                    DeviceAttribute.Class,
                    DeviceClass.Volume,
                    DeviceAttribute.Description,
                    "Filesystem",
                    DeviceAttribute.Vendor,
                    Constants.DeviceInfo.DEFAULT_VENDOR,
                    DeviceAttribute.Product,
                    "MPFS.21.6",
                    DeviceAttribute.Capacity,
                    String.valueOf((int) (space * 1.024)),
                    DeviceAttribute.Size,
                    String.valueOf(space),
                    DeviceAttribute.Clock,
                    ((int) (2000 / READ_COSTS[speed]) / 100) + "/" + ((int) (2000 / SEEK_COSTS[speed]) / 100) + "/" +
                            ((int) (2000 / WRITE_COSTS[speed]) / 100));
        }
        return deviceInfo;
    }

    // ----------------------------------------------------------------------- //

    @Callback(direct = true, doc = "function():string -- Get the current label of the drive.")
    public Object[] getLabel(Context context, Arguments args) {
        synchronized (fileSystem) {
            return label == null ? null : new Object[] { label.getLabel() };
        }
    }

    @Callback(
              doc = "function(value:string):string -- Sets the label of the drive. Returns the new value, which may be truncated.")
    public Object[] setLabel(Context context, Arguments args) throws Exception {
        synchronized (fileSystem) {
            if (label == null) {
                throw new Exception(ErrorMessage.DOES_NOT_SUPPORT_LABELING);
            }
            label.setLabel(args.checkAny(0) == null ? null : args.checkString(0));
            return new Object[] { label.getLabel() };
        }
    }

    @Callback(
              direct = true,
              doc = "function():boolean -- Returns whether the file system is read-only.")
    public Object[] isReadOnly(Context context, Arguments args) {
        synchronized (fileSystem) {
            return new Object[] { fileSystem.isReadOnly() };
        }
    }

    @Callback(
              direct = true,
              doc = "function():number -- The overall capacity of the file system, in bytes.")
    public Object[] spaceTotal(Context context, Arguments args) {
        synchronized (fileSystem) {
            long space = fileSystem.spaceTotal();
            return new Object[] { space < 0 ? Double.POSITIVE_INFINITY : (Object) space };
        }
    }

    @Callback(
              direct = true,
              doc = "function():number -- The currently used capacity of the file system, in bytes.")
    public Object[] spaceUsed(Context context, Arguments args) {
        synchronized (fileSystem) {
            return new Object[] { fileSystem.spaceUsed() };
        }
    }

    @Callback(
              direct = true,
              doc = "function(path:string):boolean -- Returns whether an object exists at the specified absolute path in the file system.")
    public Object[] exists(Context context, Arguments args) throws IOException {
        synchronized (fileSystem) {
            diskActivity();
            return new Object[] { fileSystem.exists(clean(args.checkString(0))) };
        }
    }

    @Callback(
              direct = true,
              doc = "function(path:string):number -- Returns the size of the object at the specified absolute path in the file system.")
    public Object[] size(Context context, Arguments args) throws IOException {
        synchronized (fileSystem) {
            diskActivity();
            return new Object[] { fileSystem.size(clean(args.checkString(0))) };
        }
    }

    @Callback(
              direct = true,
              doc = "function(path:string):boolean -- Returns whether the object at the specified absolute path in the file system is a directory.")
    public Object[] isDirectory(Context context, Arguments args) throws IOException {
        synchronized (fileSystem) {
            diskActivity();
            return new Object[] { fileSystem.isDirectory(clean(args.checkString(0))) };
        }
    }

    @Callback(
              direct = true,
              doc = "function(path:string):number -- Returns the (real world) timestamp of when the object at the specified absolute path in the file system was modified.")
    public Object[] lastModified(Context context, Arguments args) throws IOException {
        synchronized (fileSystem) {
            diskActivity();
            return new Object[] { fileSystem.lastModified(clean(args.checkString(0))) };
        }
    }

    @Callback(
              doc = "function(path:string):table -- Returns a list of names of objects in the directory at the specified absolute path in the file system.")
    public Object[] list(Context context, Arguments args) throws IOException {
        synchronized (fileSystem) {
            String[] list = fileSystem.list(clean(args.checkString(0)));
            if (list == null) {
                return null;
            }
            diskActivity();
            return new Object[] { list };
        }
    }

    @Callback(
              doc = "function(path:string):boolean -- Creates a directory at the specified absolute path in the file system. Creates parent directories, if necessary.")
    public Object[] makeDirectory(Context context, Arguments args) throws IOException {
        synchronized (fileSystem) {
            boolean success = makeDirectories(clean(args.checkString(0)));
            diskActivity();
            return new Object[] { success };
        }
    }

    private boolean makeDirectories(String path) {
        if (fileSystem.exists(path)) {
            return false;
        }
        if (fileSystem.makeDirectory(path)) {
            return true;
        }
        int slash = path.lastIndexOf('/');
        String parent = slash < 0 ? "" : path.substring(0, slash);
        return !parent.isEmpty() && makeDirectories(parent) && fileSystem.makeDirectory(path);
    }

    @Callback(
              doc = "function(path:string):boolean -- Removes the object at the specified absolute path in the file system.")
    public Object[] remove(Context context, Arguments args) throws IOException {
        synchronized (fileSystem) {
            boolean success = removeRecursively(clean(args.checkString(0)));
            diskActivity();
            return new Object[] { success };
        }
    }

    private boolean removeRecursively(String path) {
        if (fileSystem.isDirectory(path)) {
            String[] children = fileSystem.list(path);
            if (children != null) {
                for (String child : children) {
                    if (!removeRecursively(path + "/" + child)) {
                        return false;
                    }
                }
            }
        }
        return fileSystem.delete(path);
    }

    @Callback(
              doc = "function(from:string, to:string):boolean -- Renames/moves an object from the first specified absolute path in the file system to the second.")
    public Object[] rename(Context context, Arguments args) throws IOException {
        synchronized (fileSystem) {
            boolean success = fileSystem.rename(clean(args.checkString(0)), clean(args.checkString(1)));
            diskActivity();
            return new Object[] { success };
        }
    }

    @Callback(
              direct = true,
              doc = "function(handle:userdata) -- Closes an open file descriptor with the specified handle.")
    public Object[] close(Context context, Arguments args) throws IOException {
        synchronized (fileSystem) {
            close(context, checkHandle(args, 0));
            return null;
        }
    }

    @Callback(
              direct = true,
              limit = 4,
              doc = "function(path:string[, mode:string='r']):userdata -- Opens a new file descriptor and returns its handle.")
    public Object[] open(Context context, Arguments args) throws IOException {
        synchronized (fileSystem) {
            String owner = context.node().address();
            Set<Integer> handles = owners.get(owner);
            if (handles != null && handles.size() >= ConfigModules.get(FileSystemConfig.class).maxHandles) {
                throw new IOException(ErrorMessage.TOO_MANY_OPEN_HANDLES);
            }
            String path = args.checkString(0);
            Mode mode = parseMode(args.optString(1, "r"));
            int handle = fileSystem.open(clean(path), mode);
            if (handle > 0) {
                owners.computeIfAbsent(owner, key -> new HashSet<>()).add(handle);
            }
            diskActivity();
            return new Object[] { new HandleValue(node().address(), handle) };
        }
    }

    @Callback(
              direct = true,
              limit = 15,
              doc = "function(handle:userdata, count:number):string or nil -- Reads up to the specified amount of data from an open file descriptor with the specified handle. Returns nil when EOF is reached.")
    public Object[] read(Context context, Arguments args) throws IOException {
        synchronized (fileSystem) {
            context.consumeCallBudget(READ_COSTS[speed]);
            int handle = checkHandle(args, 0);
            // Limit the size of the read buffer to avoid crazy allocations.
            int count = Math.min(
                    ConfigModules.get(FileSystemConfig.class).maxReadBuffer,
                    Math.max(0, args.checkInteger(1)));
            checkOwner(context.node().address(), handle);
            Handle file = fileSystem.getHandle(handle);
            if (file == null) {
                throw new IOException(ErrorMessage.BAD_FILE_DESCRIPTOR);
            }
            byte[] buffer = new byte[count];
            int read = file.read(buffer);
            if (read < 0) {
                return new Object[] { null };
            }
            byte[] bytes = read == buffer.length ? buffer : Arrays.copyOf(buffer, read);
            if (!tryConsumeEnergy(
                    ConfigModules.get(PowerConfig.class).hddReadCost / 1024 * bytes.length)) {
                throw new IOException(ErrorMessage.NOT_ENOUGH_ENERGY);
            }
            diskActivity();
            return new Object[] { bytes };
        }
    }

    @Callback(
              direct = true,
              doc = "function(handle:userdata, whence:string, offset:number):number -- Seeks in an open file descriptor with the specified handle. Returns the new pointer position.")
    public Object[] seek(Context context, Arguments args) throws IOException {
        synchronized (fileSystem) {
            context.consumeCallBudget(SEEK_COSTS[speed]);
            int handle = checkHandle(args, 0);
            String whence = args.checkString(1);
            int offset = args.checkInteger(2);
            checkOwner(context.node().address(), handle);
            Handle file = fileSystem.getHandle(handle);
            if (file == null) {
                throw new IOException(ErrorMessage.BAD_FILE_DESCRIPTOR);
            }
            switch (whence) {
                case "cur" -> file.seek(file.position() + offset);
                case "set" -> file.seek(offset);
                case "end" -> file.seek(file.length() + offset);
                default -> throw new IllegalArgumentException(ErrorMessage.INVALID_MODE);
            }
            return new Object[] { file.position() };
        }
    }

    @Callback(
              direct = true,
              doc = "function(handle:userdata, value:string):boolean -- Writes the specified data to an open file descriptor with the specified handle.")
    public Object[] write(Context context, Arguments args) throws IOException {
        synchronized (fileSystem) {
            context.consumeCallBudget(WRITE_COSTS[speed]);
            int handle = checkHandle(args, 0);
            byte[] value = args.checkByteArray(1);
            if (!tryConsumeEnergy(
                    ConfigModules.get(PowerConfig.class).hddWriteCost / 1024 * value.length)) {
                throw new IOException(ErrorMessage.NOT_ENOUGH_ENERGY);
            }
            checkOwner(context.node().address(), handle);
            Handle file = fileSystem.getHandle(handle);
            if (file == null) {
                throw new IOException(ErrorMessage.BAD_FILE_DESCRIPTOR);
            }
            file.write(value);
            diskActivity();
            return new Object[] { true };
        }
    }

    // ----------------------------------------------------------------------- //

    private boolean tryConsumeEnergy(double amount) {
        return !(node() instanceof Connector connector) || connector.tryChangeBuffer(-amount);
    }

    /**
     * Accepts a handle as a number, a table with a {@code handle} field, or a {@link HandleValue}.
     */
    private static int checkHandle(Arguments args, int index) throws IOException {
        if (args.isInteger(index)) {
            return args.checkInteger(index);
        }
        if (args.isTable(index)) {
            if (args.checkTable(index).get("handle") instanceof Number handle) {
                return handle.intValue();
            }
            throw new IOException(ErrorMessage.BAD_FILE_DESCRIPTOR);
        }
        if (args.checkAny(index) instanceof HandleValue handle) {
            return handle.handle();
        }
        throw new IOException(ErrorMessage.BAD_FILE_DESCRIPTOR);
    }

    /** Closes a handle opened by the context's computer. */
    void close(Context context, int handle) throws IOException {
        synchronized (fileSystem) {
            Handle file = fileSystem.getHandle(handle);
            Set<Integer> handles = owners.get(context.node().address());
            if (file == null || handles == null || !handles.remove(handle)) {
                throw new IOException(ErrorMessage.BAD_FILE_DESCRIPTOR);
            }
            file.close();
        }
    }

    private void checkOwner(String owner, int handle) throws IOException {
        Set<Integer> handles = owners.get(owner);
        if (handles == null || !handles.contains(handle)) {
            throw new IOException(ErrorMessage.BAD_FILE_DESCRIPTOR);
        }
    }

    private void closeHandles(@Nullable Set<Integer> handles) {
        if (handles == null) {
            return;
        }
        for (int handle : handles) {
            Handle file = fileSystem.getHandle(handle);
            if (file != null) {
                file.close();
            }
        }
        handles.clear();
    }

    /**
     * Normalizes a path from user code ({@code /a/./b/../c} to {@code a/c}). Paths may not leave the
     * root of the file system.
     */
    static String clean(String path) throws FileNotFoundException {
        String result = com.google.common.io.Files.simplifyPath(path);
        if (result.startsWith("../") || result.equals("..")) {
            throw new FileNotFoundException(path);
        }
        if (result.startsWith("/")) {
            result = result.substring(1);
        }
        return result.equals(".") ? "" : result;
    }

    private static Mode parseMode(String value) {
        return switch (value) {
            case "r", "rb" -> Mode.Read;
            case "w", "wb" -> Mode.Write;
            case "a", "ab" -> Mode.Append;
            default -> throw new IllegalArgumentException(ErrorMessage.UNSUPPORTED_MODE);
        };
    }

    private void diskActivity() {
        if (sound != null && host != null && node() != null) {
            DiskActivity.report(node(), host, sound);
        }
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void onMessage(Message message) {
        synchronized (fileSystem) {
            super.onMessage(message);
            if (message.name().equals("computer.stopped") || message.name().equals("computer.started")) {
                closeHandles(owners.get(message.source().address()));
            }
        }
    }

    @Override
    public void onDisconnect(Node node) {
        synchronized (fileSystem) {
            super.onDisconnect(node);
            if (node == node()) {
                fileSystem.close();
            } else {
                closeHandles(owners.remove(node.address()));
            }
        }
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void load(CompoundTag nbt) {
        super.load(nbt);
        ListTag ownersNbt = nbt.getList("owners", Tag.TAG_COMPOUND);
        synchronized (fileSystem) {
            for (int i = 0; i < ownersNbt.size(); i++) {
                CompoundTag ownerNbt = ownersNbt.getCompound(i);
                String address = ownerNbt.getString("address");
                if (!address.isEmpty()) {
                    Set<Integer> handles = new HashSet<>();
                    for (int handle : ownerNbt.getIntArray("handles")) {
                        handles.add(handle);
                    }
                    owners.put(address, handles);
                }
            }
        }
        if (label != null) {
            label.load(nbt);
        }
        fileSystem.load(nbt.getCompound("fs"));
    }

    // Clients never get the owners and file system state: block entities send items through ClientItemData.
    @Override
    public void save(CompoundTag nbt) {
        synchronized (fileSystem) {
            super.save(nbt);
            if (label != null) {
                label.save(nbt);
            }
            ListTag ownersNbt = new ListTag();
            for (Map.Entry<String, Set<Integer>> entry : owners.entrySet()) {
                CompoundTag ownerNbt = new CompoundTag();
                ownerNbt.putString("address", entry.getKey());
                ownerNbt.put(
                        "handles",
                        new IntArrayTag(entry.getValue().stream().mapToInt(Integer::intValue).toArray()));
                ownersNbt.add(ownerNbt);
            }
            nbt.put("owners", ownersNbt);
            CompoundTag fsNbt = new CompoundTag();
            fileSystem.save(fsNbt);
            nbt.put("fs", fsNbt);
        }
    }

    // ----------------------------------------------------------------------- //

    /**
     * Reports disk activity, throttled per file system and sound: posts a {@link
     * FileSystemAccessEvent.Server}, and unless it was canceled, tells nearby players to play the
     * sound.
     */
    static final class DiskActivity {

        private static final Map<Node, Map<String, Long>> NEXT_REPORT = new WeakHashMap<>();

        private DiskActivity() {}

        static void report(Node node, EnvironmentHost host, String sound) {
            int delay = ConfigModules.get(FileSystemConfig.class).diskActivitySoundDelay;
            ResourceLocation soundId = ResourceLocation.tryParse(sound);
            if (delay < 0 || soundId == null || host.level() == null) {
                return;
            }
            long now = System.currentTimeMillis();
            synchronized (NEXT_REPORT) {
                Long next = NEXT_REPORT.computeIfAbsent(node, key -> new HashMap<>()).get(sound);
                if (next != null && next > now) {
                    return;
                }
            }
            // Servers report as their rack, which lights up the right one.
            EnvironmentHost reporter = host instanceof io.pengudev.opencomputers.api.internal.Server server &&
                    server.rack() instanceof BlockEntity ? server.rack() :
                            host instanceof DiskDriveMountable drive ? drive.rack() : host;
            FileSystemAccessEvent event = reporter instanceof BlockEntity blockEntity ?
                    new FileSystemAccessEvent.Server(soundId, blockEntity, node) : new FileSystemAccessEvent.Server(
                            soundId,
                            host.level(),
                            host.xPosition(),
                            host.yPosition(),
                            host.zPosition(),
                            node);
            if (MinecraftForge.EVENT_BUS.post(event)) {
                return;
            }
            synchronized (NEXT_REPORT) {
                NEXT_REPORT.computeIfAbsent(node, key -> new HashMap<>()).put(sound, now + delay);
            }
            BlockPos pos = event.getBlockEntity() == null ? null : event.getBlockEntity().getBlockPos();
            ResourceKey<Level> dimension = event.getLevel().dimension();
            NetworkService.sendToPlayersNearPoint(
                    new PacketDistributor.TargetPoint(
                            event.getX(),
                            event.getY(),
                            event.getZ(),
                            ConfigModules.get(NetworkConfig.class).maxNetworkClientSoundPacketDistance,
                            dimension),
                    new FileSystemActivityPacket(
                            event.getSound(),
                            event.getData(),
                            dimension.location(),
                            pos,
                            event.getX(),
                            event.getY(),
                            event.getZ()));
        }
    }
}
