package io.pengudev.opencomputers.server.machine;

import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.driver.item.CallBudget;
import io.pengudev.opencomputers.api.driver.item.Processor;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.machine.Architecture;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.machine.ExecutionResult;
import io.pengudev.opencomputers.api.machine.LimitReachedException;
import io.pengudev.opencomputers.api.machine.Machine;
import io.pengudev.opencomputers.api.machine.MachineHost;
import io.pengudev.opencomputers.api.machine.Signal;
import io.pengudev.opencomputers.api.machine.Value;
import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.api.network.ComponentConnector;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.api.network.Message;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.client.ClientHooks;
import io.pengudev.opencomputers.common.blockentity.ComputerUsers;
import io.pengudev.opencomputers.common.network.NetworkService;
import io.pengudev.opencomputers.common.network.packet.BeepPacket;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ComputerConfig;
import io.pengudev.opencomputers.config.module.FileSystemConfig;
import io.pengudev.opencomputers.config.module.NetworkConfig;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.SaveHandler;
import io.pengudev.opencomputers.server.driver.DriverRegistry;
import io.pengudev.opencomputers.server.fs.FileSystemAPIImpl;
import io.pengudev.opencomputers.server.network.ComponentAwareHost;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.nbt.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * A computer: runs an {@link Architecture} (e.g. Lua) on worker threads and connects it to the component network.
 * <p>
 * The machine is a state machine driven from two sides: the host calls {@link #update()} every server tick,
 * which handles power, components, synchronized calls and state transitions; and worker threads call
 * {@link #run()} to execute the architecture whenever the machine yielded. The current state is the top of a
 * stack, so a pause can be pushed on top of any state and popped again later.
 * <p>
 * Locking: {@code this} guards execution, saving and loading; {@code state} guards the state stack. When both
 * are needed, {@code this} must be taken first.
 */
public class MachineImpl extends io.pengudev.opencomputers.api.prefab.ManagedEnvironment
                         implements Machine, Runnable, DeviceInfo, ComponentAwareHost {

    private final MachineHost host;
    private final ComponentConnector node;
    private final @Nullable ManagedEnvironment tmp;

    private volatile @Nullable Architecture architecture;

    private final Deque<MachineState> state = new ArrayDeque<>(List.of(MachineState.Stopped));

    // Address to name of the components this machine can see.
    private final Map<String, String> components = new LinkedHashMap<>();

    // Components connected since the last update; added to the list once visible. See update().
    private final Set<Component> addedComponents = new LinkedHashSet<>();

    private final Set<String> users = new LinkedHashSet<>();

    private final Deque<MachineSignal> signals = new ArrayDeque<>();

    private int maxComponents;
    private double maxCallBudget = 1.0;
    private boolean hasMemory;
    private volatile double callBudget;

    // Synchronized calls ignore the call limit, to avoid errors.
    private volatile boolean inSynchronizedCall;

    private long worldTime; // Game time of day, for os.time().
    private long uptime; // Ticks since start, for computer.uptime().
    private long cpuTotal; // Nanoseconds spent executing, for os.clock().
    private long cpuStart;
    private int remainIdle; // Ticks left to sleep before resuming.
    private int remainingPause; // Ticks left to wait before resuming.
    private long ticks; // Updates since construction, for periodic work.
    private boolean usersChanged;
    private @Nullable String message; // Error message of the last crash.
    private double cost;

    public MachineImpl(MachineHost host) {
        this.host = host;
        PowerConfig power = ConfigModules.get(PowerConfig.class);
        this.cost = power.computerCost * power.tickFrequency;
        this.node = (ComponentConnector) NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network)
                .withComponent("computer", Visibility.Neighbors)
                .withConnector(power.computerBuffer)
                .create();
        setNode(node);
        int tmpSize = ConfigModules.get(FileSystemConfig.class).tmpSize;
        this.tmp = tmpSize > 0 ? FileSystemAPIImpl.INSTANCE.asManagedEnvironment(
                FileSystemAPIImpl.INSTANCE.fromMemory(tmpSize * 1024L), "tmpfs", null, null, 5) : null;
    }

    // ----------------------------------------------------------------------- //
    // Hardware

    /**
     * What the machine's internal components provide.
     *
     * @param architecture  the architecture of the CPU, if any
     * @param maxComponents the number of components the processors support
     * @param callBudget    the direct call budget per tick
     * @param components    the components, for the architecture to compute its memory from
     */
    protected record Hardware(@Nullable Class<? extends Architecture> architecture, int maxComponents,
                              double callBudget, List<ItemStack> components) {}

    /** Determines the hardware from the host's internal components through their item drivers. */
    protected Hardware detectHardware() {
        List<ItemStack> stacks = new ArrayList<>();
        int maxComponents = 0;
        List<Double> callBudgets = new ArrayList<>();
        Class<? extends Architecture> architectureClass = null;
        for (ItemStack stack : host.internalComponents()) {
            if (stack == null) {
                continue;
            }
            stacks.add(stack);
            var driver = DriverRegistry.INSTANCE.installedDriverFor(stack, host.getClass());
            if (driver instanceof Processor processor) {
                maxComponents += processor.supportedComponents(stack);
                if (architectureClass == null && processor.slot(stack) == Slot.OCSlot.CPU) {
                    architectureClass = processor.architecture(stack);
                }
            }
            if (driver instanceof CallBudget budget) {
                callBudgets.add(budget.getCallBudget(stack));
            }
        }
        double callBudget = callBudgets.isEmpty() ? 1.0 :
                callBudgets.stream().mapToDouble(Double::doubleValue).average().orElse(1.0);
        return new Hardware(architectureClass, maxComponents, callBudget, stacks);
    }

    @Override
    public void onHostChanged() {
        Hardware hardware = detectHardware();
        maxComponents = hardware.maxComponents();
        maxCallBudget = hardware.callBudget();
        Architecture current = architecture;
        Architecture newArchitecture = null;
        if (hardware.architecture() != null) {
            if (current != null && current.getClass() == hardware.architecture()) {
                newArchitecture = current;
            } else {
                try {
                    newArchitecture = hardware.architecture().getConstructor(Machine.class).newInstance(this);
                } catch (ReflectiveOperationException | RuntimeException e) {
                    OpenComputers.log().warn("Failed instantiating a CPU architecture.", e);
                }
            }
        }
        if (newArchitecture != current) {
            // Synchronized against the worker thread, so the architecture can't change while it's executing.
            synchronized (this) {
                architecture = newArchitecture;
                if (newArchitecture != null && node != null && node.network() != null) {
                    newArchitecture.onConnect();
                }
            }
        }
        Architecture result = architecture;
        hasMemory = result != null && result.recomputeMemory(hardware.components());
    }

    /** Schedules execution of the machine on a worker thread. Overridable for tests. */
    protected void schedule(Runnable task, long delayMillis) {
        MachineExecutor.schedule(task, delayMillis);
    }

    /** Stores state that's too big for the host's NBT, such as /tmp. Overridable for tests. */
    protected SaveHandler saveHandler() {
        return SaveHandler.INSTANCE;
    }

    /** Where {@link #saveHandler()} stores this machine's state; null if the host isn't in a server level. */
    /**
     * Where external state goes, or null to keep it in the machine's NBT. Entities (drones) keep it in their NBT:
     * they're saved in entity storage, not with their chunk, so the files in their chunk's folder would be deleted
     * as orphaned whenever the chunk itself saves.
     */
    protected @Nullable SaveHandler.Location stateLocation() {
        return host instanceof net.minecraft.world.entity.Entity ? null : SaveHandler.Location.of(host);
    }

    // Names of the external state files written by the last save, and by the save in progress.
    private List<String> externalStateNames = List.of();
    private @Nullable List<String> savingExternalStateNames;

    private @Nullable String externalStateName(String suffix) {
        return node == null || node.address() == null ? null : node.address() + "_" + suffix;
    }

    /**
     * Saves state that's too big for the machine's NBT (e.g. /tmp, or a persisted Lua kernel) to a file of its own,
     * named after the machine's address and the suffix. Call while the machine saves, i.e. from
     * {@link Architecture#save}. Machines not in a level keep the data in their NBT instead.
     */
    public void saveExternalState(CompoundTag nbt, String suffix, CompoundTag data) {
        String name = externalStateName(suffix);
        SaveHandler.Location location = stateLocation();
        if (name == null || location == null) {
            nbt.put("external." + suffix, data);
            return;
        }
        saveHandler().scheduleSave(location, nbt, name, data);
        if (savingExternalStateNames != null) {
            savingExternalStateNames.add(name);
        }
    }

    /** Loads state saved with {@link #saveExternalState}; an empty tag if there is none. */
    public CompoundTag loadExternalState(CompoundTag nbt, String suffix) {
        if (nbt.contains("external." + suffix, Tag.TAG_COMPOUND)) {
            return nbt.getCompound("external." + suffix);
        }
        String name = externalStateName(suffix);
        return name == null ? new CompoundTag() : saveHandler().load(nbt, name);
    }

    // ----------------------------------------------------------------------- //
    // Properties

    @Override
    public MachineHost host() {
        return host;
    }

    @Override
    public @Nullable Architecture architecture() {
        return architecture;
    }

    @Override
    public Map<String, String> components() {
        synchronized (components) {
            return Map.copyOf(components);
        }
    }

    /** Components count as one each, file systems as a quarter, and the machine itself not at all. */
    @Override
    public int componentCount() {
        double count = 0;
        synchronized (components) {
            for (String name : components.values()) {
                count += name.equals("filesystem") ? 0.25 : 1;
            }
        }
        for (Component component : addedComponents) {
            count += component.name().equals("filesystem") ? 0.25 : 1;
        }
        return (int) (count - 1);
    }

    @Override
    public int maxComponents() {
        return maxComponents;
    }

    @Override
    public double getCostPerTick() {
        return cost / ConfigModules.get(PowerConfig.class).tickFrequency;
    }

    @Override
    public void setCostPerTick(double value) {
        cost = value * ConfigModules.get(PowerConfig.class).tickFrequency;
    }

    @Override
    public @Nullable String tmpAddress() {
        return tmp == null || tmp.node() == null ? null : tmp.node().address();
    }

    @Override
    public @Nullable String lastError() {
        return message;
    }

    @Override
    public long gameTime() {
        return worldTime;
    }

    @Override
    public double upTime() {
        // Ticks to seconds.
        return uptime / 20.0;
    }

    @Override
    public double cpuTime() {
        return (cpuTotal + (System.nanoTime() - cpuStart)) * 1e-9;
    }

    /** The current state, e.g. for showing it on clients. */
    public MachineState currentState() {
        synchronized (state) {
            return state.peek();
        }
    }

    @Override
    public @Nullable Map<String, String> getDeviceInfo() {
        return host instanceof DeviceInfo deviceInfo ? deviceInfo.getDeviceInfo() : null;
    }

    // ----------------------------------------------------------------------- //
    // Context

    @Override
    public boolean canInteract(String player) {
        if (!ConfigModules.get(ComputerConfig.class).canComputersBeOwned) {
            return true;
        }
        synchronized (users) {
            if (users.isEmpty() || users.contains(player)) {
                return true;
            }
        }
        MinecraftServer server = OpenComputers.getMinecraftServer();
        if (server == null) {
            return false;
        }
        if (server.isSingleplayer()) {
            return true;
        }
        ServerPlayer entity = server.getPlayerList().getPlayerByName(player);
        return entity != null && server.getPlayerList().isOp(entity.getGameProfile());
    }

    @Override
    public boolean isRunning() {
        synchronized (state) {
            MachineState top = state.peek();
            return top != MachineState.Stopped && top != MachineState.Stopping;
        }
    }

    @Override
    public boolean isPaused() {
        synchronized (state) {
            return state.peek() == MachineState.Paused && remainingPause > 0;
        }
    }

    /** Whether the architecture is executing on a worker thread right now. */
    public boolean isExecuting() {
        synchronized (state) {
            return state.contains(MachineState.Running);
        }
    }

    @Override
    public boolean start() {
        if (currentState() == MachineState.Stopped && node != null && node.network() != null) {
            onHostChanged();
        }
        synchronized (state) {
            switch (state.peek()) {
                case Stopped -> {
                    if (node == null || node.network() == null) {
                        return false;
                    }
                    onHostChanged();
                    processAddedComponents();
                    verifyComponents();
                    if (!ConfigModules.get(PowerConfig.class).ignorePower && node.globalBuffer() < cost) {
                        // No beep! We have no energy after all :P
                        crash("gui.Error.NoEnergy");
                        return false;
                    } else if (architecture == null || maxComponents == 0) {
                        beep("-");
                        crash("gui.Error.NoCPU");
                        return false;
                    } else if (componentCount() > maxComponents) {
                        beep("-..");
                        crash("gui.Error.ComponentOverflow");
                        return false;
                    } else if (!hasMemory) {
                        beep("-.");
                        crash("gui.Error.NoRAM");
                        return false;
                    } else if (!init()) {
                        beep("--");
                        return false;
                    }
                    switchTo(MachineState.Starting);
                    uptime = 0;
                    node.sendToReachable("computer.started");
                    return true;
                }
                case Paused -> {
                    if (remainingPause > 0) {
                        remainingPause = 0;
                        host.markDirty();
                        return true;
                    }
                    return false;
                }
                case Stopping -> {
                    switchTo(MachineState.Restarting);
                    MachineExecutor.unscheduleClose(this);
                    return true;
                }
                default -> {
                    return false;
                }
            }
        }
    }

    @Override
    public boolean pause(double seconds) {
        int ticksToPause = Math.max((int) (seconds * 20), 0);
        if (!shouldPause(currentState(), ticksToPause)) {
            return false;
        }
        // Check again once we have the locks, the state may have changed since.
        synchronized (this) {
            synchronized (state) {
                if (!shouldPause(state.peek(), ticksToPause)) {
                    return false;
                }
                if (state.peek() != MachineState.Paused) {
                    state.push(MachineState.Paused);
                }
                remainingPause = ticksToPause;
                host.markDirty();
                return true;
            }
        }
    }

    private boolean shouldPause(MachineState current, int ticksToPause) {
        return switch (current) {
            case Stopping, Stopped -> false;
            case Paused -> ticksToPause > remainingPause;
            default -> true;
        };
    }

    @Override
    public boolean stop() {
        synchronized (state) {
            MachineState top = state.peek();
            if (top == MachineState.Stopped || top == MachineState.Stopping) {
                return false;
            }
            state.push(MachineState.Stopping);
            MachineExecutor.scheduleClose(this);
            return true;
        }
    }

    @Override
    public void consumeCallBudget(double callCost) {
        Architecture current = architecture;
        if (current != null && current.isInitialized() && !inSynchronizedCall) {
            double clampedCost = Math.max(0.0, callCost);
            if (clampedCost > callBudget) {
                throw new LimitReachedException();
            }
            callBudget -= clampedCost;
        }
    }

    @Override
    public void beep(short frequency, short duration) {
        sendBeep(".", frequency, duration);
    }

    @Override
    public void beep(String pattern) {
        sendBeep(pattern, (short) 1000, (short) 200);
    }

    private void sendBeep(String pattern, short frequency, short duration) {
        Level level = host.level();
        if (level == null || level.isClientSide() || level.getServer() == null || pattern.isEmpty()) {
            return;
        }
        Vec3 position = new Vec3(host.xPosition(), host.yPosition(), host.zPosition());
        BeepPacket packet = new BeepPacket(position, pattern, frequency, duration);
        PacketDistributor.TargetPoint target = new PacketDistributor.TargetPoint(position.x, position.y,
                position.z, ConfigModules.get(NetworkConfig.class).maxNetworkClientSoundPacketDistance,
                level.dimension());
        level.getServer().execute(() -> NetworkService.sendToPlayersNearPoint(target, packet));
    }

    @Override
    public boolean crash(String message) {
        this.message = message;
        synchronized (state) {
            boolean result = stop();
            if (state.peek() == MachineState.Stopping) {
                // When crashing, make sure there's no "Running" left in the stack.
                state.clear();
                state.push(MachineState.Stopping);
            }
            return result;
        }
    }

    // ----------------------------------------------------------------------- //
    // Signals

    @Override
    public boolean signal(String name, Object... args) {
        synchronized (state) {
            MachineState top = state.peek();
            if (top == MachineState.Stopped || top == MachineState.Stopping) {
                return false;
            }
            synchronized (signals) {
                if (signals.size() >= ConfigModules.get(ComputerConfig.class).maxSignalQueueSize) {
                    return false;
                }
                Object[] converted = args == null ? new Object[0] :
                        Arrays.stream(args).map(MachineImpl::convertSignalArg).toArray();
                signals.add(new MachineSignal(name, converted));
            }
        }
        Architecture current = architecture;
        if (current != null) {
            current.onSignal();
        }
        return true;
    }

    /** Signals may only carry simple values, maps of those, and NBT tags. */
    private static @Nullable Object convertSignalArg(@Nullable Object arg) {
        if (arg instanceof Map<?, ?> map) {
            Map<Object, Object> converted = new HashMap<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                Object key = convertSimpleArg(entry.getKey());
                Object value = convertSimpleArg(entry.getValue());
                if (key != null && value != null) {
                    converted.put(key, value);
                }
            }
            return converted;
        }
        return convertSimpleArg(arg);
    }

    private static @Nullable Object convertSimpleArg(@Nullable Object arg) {
        if (arg == null || arg instanceof Boolean || arg instanceof Byte || arg instanceof Short ||
                arg instanceof Integer || arg instanceof Long || arg instanceof String || arg instanceof byte[] ||
                arg instanceof CompoundTag) {
            return arg;
        }
        if (arg instanceof Character c) {
            return (int) c;
        }
        if (arg instanceof Number number) {
            return number.doubleValue();
        }
        OpenComputers.log().warn("Trying to push signal with an unsupported argument of type {}.",
                arg.getClass().getName());
        return null;
    }

    @Override
    public @Nullable Signal popSignal() {
        MachineSignal signal;
        synchronized (signals) {
            signal = signals.poll();
        }
        return signal == null ? null : new MachineSignal(signal.name(), DriverRegistry.INSTANCE.convert(signal.args()));
    }

    // ----------------------------------------------------------------------- //
    // Invocation

    @Override
    public Map<String, Callback> methods(Object value) {
        Map<String, Callback> result = new LinkedHashMap<>();
        Callbacks.of(value).forEach((name, callback) -> result.put(name, callback.annotation()));
        return result;
    }

    @Override
    public Object[] invoke(String address, String method, Object[] args) throws Exception {
        if (node == null || node.network() == null) {
            // Not really, but it makes the architecture stop, which is what we want: we've been disconnected.
            throw new LimitReachedException();
        }
        if (node.network().node(address) instanceof Component component &&
                (component.canBeSeenFrom(node) || component == node)) {
            Callback annotation = component.annotation(method);
            if (annotation == null) {
                throw new NoSuchMethodException(method);
            }
            if (annotation.direct()) {
                consumeCallBudget(1.0 / annotation.limit());
            }
            return component.invoke(method, this, args);
        }
        throw new IllegalArgumentException("no such component");
    }

    @Override
    public Object[] invoke(Value value, String method, Object[] args) throws Exception {
        Callbacks.CallbackHandle callback = Callbacks.of(value).get(method);
        if (callback == null) {
            throw new NoSuchMethodException(method);
        }
        if (callback.annotation().direct()) {
            consumeCallBudget(1.0 / callback.annotation().limit());
        }
        return DriverRegistry.INSTANCE.convert(callback.apply(value, this, new ArgumentsImpl(args)));
    }

    // ----------------------------------------------------------------------- //
    // Users

    @Override
    public String[] users() {
        synchronized (users) {
            return users.toArray(String[]::new);
        }
    }

    @Override
    public void addUser(String name) throws Exception {
        ComputerConfig config = ConfigModules.get(ComputerConfig.class);
        synchronized (users) {
            if (users.size() >= config.maxUsers) {
                throw new Exception("too many users");
            }
            if (users.contains(name)) {
                throw new Exception("user exists");
            }
            if (name.length() > config.maxUsernameLength) {
                throw new Exception("username too long");
            }
            MinecraftServer server = OpenComputers.getMinecraftServer();
            if (server == null || server.getPlayerList().getPlayerByName(name) == null) {
                throw new Exception("player must be online");
            }
            users.add(name);
            usersChanged = true;
        }
    }

    @Override
    public boolean removeUser(String name) {
        synchronized (users) {
            boolean removed = users.remove(name);
            if (removed) {
                usersChanged = true;
            }
            return removed;
        }
    }

    // ----------------------------------------------------------------------- //
    // Callbacks

    @Callback(doc = "function():boolean -- Starts the computer. Returns true if the state changed.")
    public Object[] start(Context context, Arguments args) {
        return new Object[] { !isPaused() && start() };
    }

    @Callback(doc = "function():boolean -- Stops the computer. Returns true if the state changed.")
    public Object[] stop(Context context, Arguments args) {
        return new Object[] { stop() };
    }

    @Callback(direct = true, doc = "function():boolean -- Returns whether the computer is running.")
    public Object[] isRunning(Context context, Arguments args) {
        return new Object[] { isRunning() };
    }

    @Callback(doc = "function([frequency:string or number[, duration:number]]) -- Plays a tone, useful to alert users via audible feedback.")
    public Object[] beep(Context context, Arguments args) {
        if (args.count() == 1 && args.isString(0)) {
            beep(args.checkString(0));
        } else {
            int frequency = args.optInteger(0, 440);
            if (frequency < 20 || frequency > 2000) {
                throw new IllegalArgumentException("invalid frequency, must be in [20, 2000]");
            }
            double duration = args.optDouble(1, 0.1);
            int durationInMilliseconds = Math.max(50, Math.min(5000, (int) (duration * 1000)));
            context.pause(durationInMilliseconds / 1000.0);
            beep((short) frequency, (short) durationInMilliseconds);
        }
        return null;
    }

    @Callback(doc = "function():table -- Collect information on all connected devices.")
    public Object[] getDeviceInfo(Context context, Arguments args) {
        // Iterating all nodes is potentially expensive, and there's no practical reason to call this frequently.
        context.pause(1);
        Map<String, Map<String, String>> result = new HashMap<>();
        if (node.network() != null) {
            for (Node other : node.network().nodes()) {
                if (!(other.host() instanceof DeviceInfo deviceInfo)) {
                    continue;
                }
                boolean visible = other instanceof Component component ?
                        component.canBeSeenFrom(node) || other == node : other.canBeReachedFrom(node);
                if (visible) {
                    Map<String, String> info = deviceInfo.getDeviceInfo();
                    if (info != null) {
                        result.put(other.address(), info);
                    }
                }
            }
        }
        return new Object[] { result };
    }

    @Callback(doc = "function():table -- Returns a map of program name to disk label for known programs.")
    public Object[] getProgramLocations(Context context, Arguments args) {
        Architecture current = architecture;
        String name = current == null ? "" : MachineAPIImpl.INSTANCE.getArchitectureName(current.getClass());
        return new Object[] { ProgramLocations.getMappings(name) };
    }

    // ----------------------------------------------------------------------- //
    // Updating

    @Override
    public boolean canUpdate() {
        return true;
    }

    /** Called by the host every server tick. */
    @Override
    public void update() {
        if (currentState() == MachineState.Stopped) {
            return;
        }
        PowerConfig power = ConfigModules.get(PowerConfig.class);
        ticks++;

        // Add components connected since the last update if we can see them. This is delayed to handle components
        // with a visibility lower than their reachability: depending on the order they get connected in, they may
        // be invisible in their connect message, and only become visible through a later node-to-node connection,
        // which wouldn't trigger a connect message anymore due to the higher reachability.
        processAddedComponents();

        // Crash if too many components are connected, to avoid confusion due to components not showing up.
        if (componentCount() > maxComponents) {
            crash("gui.Error.ComponentOverflow");
        }

        // Update the world time for os.time() and uptime.
        Level level = host.level();
        if (level != null) {
            worldTime = level.getDayTime();
        }
        uptime++;

        if (remainIdle > 0) {
            remainIdle--;
        }

        // Reset the direct call budget.
        callBudget = maxCallBudget;

        // Make sure we have enough power.
        if (ticks % Math.max(1, (long) power.tickFrequency) == 0) {
            synchronized (state) {
                switch (state.peek()) {
                    case Paused, Restarting, Stopping, Stopped -> {} // No power consumption.
                    case Sleeping -> {
                        boolean idle;
                        synchronized (signals) {
                            idle = remainIdle > 0 && signals.isEmpty();
                        }
                        if (!node.tryChangeBuffer(-cost * (idle ? power.sleepCostFactor : 1))) {
                            crash("gui.Error.NoEnergy");
                        }
                    }
                    default -> {
                        if (!node.tryChangeBuffer(-cost)) {
                            crash("gui.Error.NoEnergy");
                        }
                    }
                }
            }
        }

        // Avoid spamming the user list across the network.
        if (ticks % 20 == 0 && usersChanged) {
            synchronized (users) {
                usersChanged = false;
            }
            if (host instanceof ComputerUsers.Host aware) {
                aware.onUsersChanged();
            }
        }

        // Check if we should switch states. In all these states the worker thread isn't running.
        switch (currentState()) {
            case Starting -> {
                verifyComponents();
                switchTo(MachineState.Yielded);
            }
            case Restarting -> {
                close();
                if (ConfigModules.get(ComputerConfig.class).eraseTmpOnReboot) {
                    resetTmp();
                }
                node.sendToReachable("computer.stopped");
                start();
            }
            case Sleeping -> {
                boolean wake;
                synchronized (signals) {
                    wake = remainIdle <= 0 || !signals.isEmpty();
                }
                if (wake) {
                    switchTo(MachineState.Yielded);
                }
            }
            case Paused -> {
                synchronized (state) {
                    if (remainingPause > 0) {
                        remainingPause--;
                    } else {
                        verifyComponents(); // In case we're resuming after loading.
                        state.pop();
                        switchTo(state.peek()); // Triggers execution if necessary.
                    }
                }
            }
            case SynchronizedCall -> runSynchronizedCall();
            default -> {}
        }

        // Finally check if we should stop. The state can't be locked before the lock on this, since closing may
        // have to wait for the worker thread to finish, which could deadlock depending on where it currently is.
        if (currentState() == MachineState.Stopping) {
            synchronized (this) {
                synchronized (state) {
                    tryClose();
                }
            }
        }
    }

    /** Performs a synchronized call (e.g. sending a network message) on the server thread. */
    private void runSynchronizedCall() {
        // Switch into running state, since we behave as though the call was made from the worker thread.
        switchTo(MachineState.Running);
        try {
            inSynchronizedCall = true;
            Architecture current = architecture;
            if (current != null) {
                current.runSynchronized();
            }
            inSynchronizedCall = false;
            // Check if the callback called pause() or stop().
            synchronized (state) {
                switch (state.peek()) {
                    case Running -> switchTo(MachineState.SynchronizedReturn);
                    case Paused -> {
                        state.pop(); // Paused
                        state.pop(); // Running, no switchTo to avoid scheduling execution.
                        state.push(MachineState.SynchronizedReturn);
                        state.push(MachineState.Paused);
                    }
                    case Stopping -> {
                        state.clear();
                        state.push(MachineState.Stopping);
                    }
                    default -> throw new AssertionError("Invalid state after synchronized call: " + state.peek());
                }
            }
        } catch (Throwable t) {
            if (t instanceof Error && "not enough memory".equals(t.getMessage())) {
                crash("gui.Error.OutOfMemory");
            } else {
                OpenComputers.log().warn("Faulty architecture implementation for synchronized calls.", t);
                crash("gui.Error.InternalError");
            }
        } finally {
            inSynchronizedCall = false;
        }
    }

    // ----------------------------------------------------------------------- //
    // Network

    @Override
    public void onMessage(Message message) {
        Object[] data = message.data();
        if (message.name().equals("computer.signal") && data.length > 0 && data[0] instanceof String name) {
            signal(name, withSource(message, data, 1));
        } else if (message.name().equals("computer.checked_signal") && data.length > 1 &&
                data[0] instanceof Player player && data[1] instanceof String name) {
                    if (canInteract(player.getName().getString())) {
                        signal(name, withSource(message, data, 2));
                    }
                } else
            if (message.name().equals("computer.start") && !isPaused()) {
                start();
            } else if (message.name().equals("computer.stop")) {
                stop();
            }
    }

    /** The signal arguments: the address of the message's source, followed by the remaining data. */
    private static Object[] withSource(Message message, Object[] data, int offset) {
        Object[] args = new Object[data.length - offset + 1];
        args[0] = message.source().address();
        System.arraycopy(data, offset, args, 1, data.length - offset);
        return args;
    }

    @Override
    public void onConnect(Node node) {
        if (node == this.node) {
            synchronized (components) {
                components.put(this.node.address(), this.node.name());
            }
            if (tmp != null && tmp.node() != null) {
                node.connect(tmp.node());
            }
            Architecture current = architecture;
            if (current != null) {
                current.onConnect();
            }
        } else if (node instanceof Component component) {
            addComponent(component);
        }
        // For computers, to create the components in their inventory.
        host.onMachineConnect(node);
    }

    @Override
    public void onDisconnect(Node node) {
        if (node == this.node) {
            close();
            if (tmp != null && tmp.node() != null) {
                tmp.node().remove();
            }
        } else if (node instanceof Component component) {
            removeComponent(component);
        }
        // For computers, to save the components in their inventory.
        host.onMachineDisconnect(node);
    }

    @Override
    public void addComponent(Component component) {
        boolean known;
        synchronized (components) {
            known = components.containsKey(component.address());
        }
        if (!known) {
            addedComponents.add(component);
        }
    }

    @Override
    public void removeComponent(Component component) {
        boolean removed;
        synchronized (components) {
            removed = components.remove(component.address()) != null;
        }
        if (removed) {
            signal("component_removed", component.address(), component.name());
        }
        addedComponents.remove(component);
    }

    private void processAddedComponents() {
        if (addedComponents.isEmpty()) {
            return;
        }
        for (Component component : new ArrayList<>(addedComponents)) {
            if (component.canBeSeenFrom(node)) {
                synchronized (components) {
                    components.put(component.address(), component.name());
                }
                // Skip the signal while not initialized yet, the startup script would see a duplicate otherwise.
                Architecture current = architecture;
                if (current != null && current.isInitialized()) {
                    signal("component_added", component.address(), component.name());
                }
            }
        }
        addedComponents.clear();
    }

    /** Removes components that disappeared, e.g. because they didn't save their address. */
    private void verifyComponents() {
        if (node.network() == null) {
            return;
        }
        List<Map.Entry<String, String>> invalid = new ArrayList<>();
        synchronized (components) {
            for (Map.Entry<String, String> entry : components.entrySet()) {
                if (!(node.network().node(entry.getKey()) instanceof Component component) ||
                        !component.name().equals(entry.getValue())) {
                    invalid.add(Map.entry(entry.getKey(), entry.getValue()));
                }
            }
            for (Map.Entry<String, String> entry : invalid) {
                components.remove(entry.getKey());
            }
        }
        for (Map.Entry<String, String> entry : invalid) {
            if (entry.getValue().equals("filesystem")) {
                OpenComputers.log().trace("A component of type '{}' disappeared ({})! This usually means that it " +
                        "didn't save its node.", entry.getValue(), entry.getKey());
            } else {
                OpenComputers.log().warn("A component of type '{}' disappeared ({})! This usually means that it " +
                        "didn't save its node.", entry.getValue(), entry.getKey());
            }
            signal("component_removed", entry.getKey(), entry.getValue());
        }
    }

    // ----------------------------------------------------------------------- //
    // Persistence

    @Override
    public void load(CompoundTag nbt) {
        synchronized (this) {
            synchronized (state) {
                close();
                state.clear();

                super.load(nbt);

                int[] savedState = nbt.getIntArray("state");
                // Saved top first.
                for (int i = savedState.length - 1; i >= 0; i--) {
                    state.push(MachineState.byOrdinal(savedState[i]));
                }
                if (state.isEmpty()) {
                    state.push(MachineState.Stopped);
                }
                ListTag usersNbt = nbt.getList("users", Tag.TAG_STRING);
                synchronized (users) {
                    users.clear();
                    for (int i = 0; i < usersNbt.size(); i++) {
                        users.add(usersNbt.getString(i));
                    }
                }
                message = nbt.contains("message") ? nbt.getString("message") : null;

                ListTag componentsNbt = nbt.getList("components", Tag.TAG_COMPOUND);
                synchronized (components) {
                    for (int i = 0; i < componentsNbt.size(); i++) {
                        CompoundTag componentNbt = componentsNbt.getCompound(i);
                        components.put(componentNbt.getString("address"), componentNbt.getString("name"));
                    }
                }

                // /tmp is stored in a file of its own, keeping the chunk's NBT small. Loaded after the node, whose
                // address names the file.
                if (tmp != null) {
                    tmp.load(loadExternalState(nbt, "tmp"));
                }

                if (isRunning() && init()) {
                    try {
                        architecture.load(nbt);
                        loadSignals(nbt.getList("signals", Tag.TAG_COMPOUND));
                        uptime = nbt.getLong("uptime");
                        cpuTotal = nbt.getLong("cpuTime");
                        remainingPause = nbt.getInt("remainingPause");

                        // Delay execution for a moment to allow the world around us to settle.
                        if (state.peek() != MachineState.Restarting) {
                            pause(ConfigModules.get(ComputerConfig.class).startupDelay);
                        }
                    } catch (Throwable t) {
                        OpenComputers.log().error(
                                "Unexpected error loading the state of the computer at {}. State: {}.",
                                host.machinePosition(), state.peek(), t);
                        close();
                    }
                } else {
                    // Clean up in case we got a weird state stack.
                    close();
                }
            }
        }
    }

    @Override
    public void save(CompoundTag nbt) {
        synchronized (this) {
            synchronized (state) {
                // The lock on this guarantees this never happens regularly. If something else saves while code is
                // executing (e.g. a mod saving while blocks change during a robot move), don't save at all.
                if (isExecuting()) {
                    // Keep the external state, so it isn't cleaned up as orphaned after the chunk saved.
                    SaveHandler.Location location = stateLocation();
                    if (location != null) {
                        for (String name : externalStateNames) {
                            saveHandler().retain(location, name);
                        }
                    }
                    return;
                }
                savingExternalStateNames = new ArrayList<>();

                // Make sure we don't continue running until everything has saved.
                pause(0.05);

                super.save(nbt);

                // Make sure the component list is up to date.
                processAddedComponents();

                nbt.putIntArray("state", state.stream().mapToInt(Enum::ordinal).toArray());
                ListTag usersNbt = new ListTag();
                for (String user : users()) {
                    usersNbt.add(StringTag.valueOf(user));
                }
                nbt.put("users", usersNbt);
                if (message != null) {
                    nbt.putString("message", message);
                }

                ListTag componentsNbt = new ListTag();
                for (Map.Entry<String, String> entry : components().entrySet()) {
                    CompoundTag componentNbt = new CompoundTag();
                    componentNbt.putString("address", entry.getKey());
                    componentNbt.putString("name", entry.getValue());
                    componentsNbt.add(componentNbt);
                }
                nbt.put("components", componentsNbt);

                if (tmp != null) {
                    CompoundTag tmpNbt = new CompoundTag();
                    tmp.save(tmpNbt);
                    saveExternalState(nbt, "tmp", tmpNbt);
                }

                if (state.peek() != MachineState.Stopped && architecture != null) {
                    try {
                        architecture.save(nbt);
                        nbt.put("signals", saveSignals());
                        nbt.putLong("uptime", uptime);
                        nbt.putLong("cpuTime", cpuTotal);
                        nbt.putInt("remainingPause", remainingPause);
                    } catch (Throwable t) {
                        OpenComputers.log().error("Unexpected error saving the state of the computer at {}. State: {}.",
                                host.machinePosition(), state.peek(), t);
                    }
                }
                externalStateNames = List.copyOf(savingExternalStateNames);
                savingExternalStateNames = null;
            }
        }
    }

    /** Whether the state stack contains the state, e.g. whether a synchronized call is pending. */
    public boolean stateContains(MachineState value) {
        synchronized (state) {
            return state.contains(value);
        }
    }

    private ListTag saveSignals() {
        ListTag signalsNbt = new ListTag();
        synchronized (signals) {
            for (MachineSignal signal : signals) {
                CompoundTag signalNbt = new CompoundTag();
                signalNbt.putString("name", signal.name());
                CompoundTag argsNbt = new CompoundTag();
                argsNbt.putInt("length", signal.args().length);
                for (int i = 0; i < signal.args().length; i++) {
                    argsNbt.put("arg" + i, signalArgToTag(signal.args()[i]));
                }
                signalNbt.put("args", argsNbt);
                signalsNbt.add(signalNbt);
            }
        }
        return signalsNbt;
    }

    private static Tag signalArgToTag(@Nullable Object arg) {
        if (arg instanceof Boolean b) return ByteTag.valueOf((byte) (b ? 1 : 0));
        if (arg instanceof Byte || arg instanceof Short || arg instanceof Integer || arg instanceof Long) {
            return LongTag.valueOf(((Number) arg).longValue());
        }
        if (arg instanceof Number number) return DoubleTag.valueOf(number.doubleValue());
        if (arg instanceof String s) return StringTag.valueOf(s);
        if (arg instanceof byte[] bytes) return new ByteArrayTag(bytes);
        if (arg instanceof CompoundTag tag) return tag;
        if (arg instanceof Map<?, ?> map) {
            ListTag list = new ListTag();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                list.add(StringTag.valueOf(entry.getKey().toString()));
                list.add(StringTag.valueOf(entry.getValue().toString()));
            }
            return list;
        }
        return ByteTag.valueOf((byte) -1); // nil
    }

    private void loadSignals(ListTag signalsNbt) {
        synchronized (signals) {
            for (int i = 0; i < signalsNbt.size(); i++) {
                CompoundTag signalNbt = signalsNbt.getCompound(i);
                CompoundTag argsNbt = signalNbt.getCompound("args");
                Object[] args = new Object[argsNbt.getInt("length")];
                for (int j = 0; j < args.length; j++) {
                    args[j] = signalArgFromTag(argsNbt.get("arg" + j));
                }
                signals.add(new MachineSignal(signalNbt.getString("name"), args));
            }
        }
    }

    private static @Nullable Object signalArgFromTag(@Nullable Tag tag) {
        if (tag instanceof ByteTag b) return b.getAsByte() == -1 ? null : b.getAsByte() == 1;
        if (tag instanceof LongTag l) return l.getAsLong();
        if (tag instanceof DoubleTag d) return d.getAsDouble();
        if (tag instanceof StringTag s) return s.getAsString();
        if (tag instanceof ByteArrayTag bytes) return bytes.getAsByteArray();
        if (tag instanceof ListTag list) {
            Map<String, String> map = new HashMap<>();
            for (int i = 0; i + 1 < list.size(); i += 2) {
                map.put(list.getString(i), list.getString(i + 1));
            }
            return map;
        }
        if (tag instanceof CompoundTag compound) return compound;
        return null;
    }

    // ----------------------------------------------------------------------- //
    // Lifecycle

    private boolean init() {
        onHostChanged();
        Architecture current = architecture;
        if (current == null) {
            return false;
        }
        // Reset the error state and clear left-over signals from a previous run.
        message = null;
        synchronized (signals) {
            signals.clear();
        }
        // Connect /tmp. We're not in a network yet when loading, which is why this is checked here.
        if (node.network() != null && tmp != null && tmp.node() != null) {
            node.connect(tmp.node());
        }
        try {
            return current.initialize();
        } catch (Throwable t) {
            OpenComputers.log().warn("Failed initializing computer.", t);
            close();
        }
        return false;
    }

    /** Closes the machine if it isn't executing. Returns whether it was closed. */
    boolean tryClose() {
        if (isExecuting()) {
            return false;
        }
        close();
        resetTmp();
        node.sendToReachable("computer.stopped");
        return true;
    }

    /** Wipes /tmp by removing it from the network, which closes it, and reconnecting it. */
    private void resetTmp() {
        if (tmp == null || tmp.node() == null) {
            return;
        }
        tmp.node().remove();
        if (node.network() != null) {
            node.connect(tmp.node());
        }
    }

    private void close() {
        boolean needsClose;
        synchronized (state) {
            needsClose = state.isEmpty() || state.peek() != MachineState.Stopped;
        }
        if (!needsClose) {
            return;
        }
        // Give up the state lock and take the lock on this first, to keep the lock order.
        synchronized (this) {
            synchronized (state) {
                state.clear();
                state.push(MachineState.Stopped);
                Architecture current = architecture;
                if (current != null) {
                    current.close();
                }
                synchronized (signals) {
                    signals.clear();
                }
                uptime = 0;
                cpuTotal = 0;
                cpuStart = 0;
                remainIdle = 0;
            }
        }
        // Mark the state change in the host, to send it to clients.
        host.markDirty();
    }

    private MachineState switchTo(MachineState value) {
        synchronized (state) {
            MachineState previous = state.pop();
            if (value == MachineState.Stopping || value == MachineState.Restarting) {
                state.clear();
            }
            state.push(value);
            if (value == MachineState.Yielded || value == MachineState.SynchronizedReturn) {
                remainIdle = 0;
                schedule(this, ConfigModules.get(ComputerConfig.class).executionDelay);
            }
            // Mark the state change in the host, to send it to clients.
            host.markDirty();
            return previous;
        }
    }

    private static boolean isGamePaused() {
        MinecraftServer server = OpenComputers.getMinecraftServer();
        return server != null && !server.isDedicatedServer() && ClientHooks.isGamePaused();
    }

    /** Executes the architecture until it yields. Runs on a worker thread. */
    @Override
    public void run() {
        // Cheap check first, so stale tasks don't take the lock on this.
        MachineState peeked = currentState();
        if (peeked != MachineState.Yielded && peeked != MachineState.SynchronizedReturn) {
            return;
        }
        synchronized (this) {
            boolean isSynchronizedReturn;
            synchronized (state) {
                if (state.peek() != MachineState.Yielded && state.peek() != MachineState.SynchronizedReturn) {
                    return;
                }
                // If the game appears to be paused, pause too.
                if (isGamePaused()) {
                    state.push(MachineState.Paused);
                    return;
                }
                isSynchronizedReturn = switchTo(MachineState.Running) == MachineState.SynchronizedReturn;
            }

            cpuStart = System.nanoTime();
            try {
                ExecutionResult result = architecture.runThreaded(isSynchronizedReturn);
                handleResult(result);
            } catch (Throwable t) {
                OpenComputers.log().warn("Architecture's runThreaded threw an error. This should never happen!", t);
                crash("gui.Error.InternalError");
            }
            // Keep track of the time spent executing.
            cpuTotal += System.nanoTime() - cpuStart;
        }
    }

    private void handleResult(ExecutionResult result) {
        synchronized (state) {
            // Check if someone called pause() or stop() in the meantime.
            switch (state.peek()) {
                case Running -> {
                    if (result instanceof ExecutionResult.Sleep sleep) {
                        synchronized (signals) {
                            // Check for signals right away, to allow processing more than one signal per tick.
                            if (signals.isEmpty() && sleep.ticks > 0) {
                                switchTo(MachineState.Sleeping);
                                remainIdle = sleep.ticks;
                            } else {
                                switchTo(MachineState.Yielded);
                            }
                        }
                    } else if (result instanceof ExecutionResult.SynchronizedCall) {
                        switchTo(MachineState.SynchronizedCall);
                    } else if (result instanceof ExecutionResult.Shutdown shutdown) {
                        switchTo(shutdown.reboot ? MachineState.Restarting : MachineState.Stopping);
                    } else if (result instanceof ExecutionResult.Error error) {
                        beep("--");
                        crash(error.message != null ? error.message : "unknown error");
                    }
                }
                case Paused -> {
                    state.pop(); // Paused
                    state.pop(); // Running, no switchTo to avoid scheduling execution.
                    if (result instanceof ExecutionResult.Sleep sleep) {
                        remainIdle = sleep.ticks;
                        state.push(MachineState.Sleeping);
                    } else if (result instanceof ExecutionResult.SynchronizedCall) {
                        state.push(MachineState.SynchronizedCall);
                    } else if (result instanceof ExecutionResult.Shutdown shutdown) {
                        state.push(shutdown.reboot ? MachineState.Restarting : MachineState.Stopping);
                    } else if (result instanceof ExecutionResult.Error error) {
                        crash(error.message != null ? error.message : "unknown error");
                    }
                    state.push(MachineState.Paused);
                }
                case Stopping -> {
                    state.clear();
                    state.push(MachineState.Stopping);
                }
                case Restarting -> {} // Nothing to do.
                default -> throw new AssertionError("Invalid state in executor post-processing: " + state.peek());
            }
        }
    }
}
