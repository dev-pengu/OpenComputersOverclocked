package io.pengudev.opencomputers.integration.create.computer;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;

import net.createmod.catnip.data.Glob;
import net.createmod.catnip.data.Iterate;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CollectionTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.PacketDistributor;

import com.simibubi.create.AllPackets;
import com.simibubi.create.Create;
import com.simibubi.create.compat.computercraft.events.ComputerEvent;
import com.simibubi.create.compat.computercraft.events.SignalStateChangeEvent;
import com.simibubi.create.compat.computercraft.events.StationTrainPresenceEvent;
import com.simibubi.create.compat.computercraft.events.TrainPassEvent;
import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.graph.DiscoveredPath;
import com.simibubi.create.content.trains.graph.EdgePointType;
import com.simibubi.create.content.trains.observer.TrackObserverBlockEntity;
import com.simibubi.create.content.trains.schedule.Schedule;
import com.simibubi.create.content.trains.signal.SignalBlock;
import com.simibubi.create.content.trains.signal.SignalBlockEntity;
import com.simibubi.create.content.trains.signal.SignalBoundary;
import com.simibubi.create.content.trains.signal.SignalEdgeGroup;
import com.simibubi.create.content.trains.station.GlobalStation;
import com.simibubi.create.content.trains.station.StationBlockEntity;
import com.simibubi.create.content.trains.station.TrainEditPacket;
import com.simibubi.create.foundation.utility.StringHelper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.PatternSyntaxException;

/** Create's train signals, track observers and stations. */
final class TrainEnvironments {

    private TrainEnvironments() {}

    /** Signals {@code train_signal_state_change(address, state)}. */
    static final class Signal extends CreateEnvironment<SignalBlockEntity> {

        Signal(SignalBlockEntity blockEntity) {
            super(blockEntity, "create_signal");
        }

        private SignalBoundary signal() {
            SignalBoundary signal = target.getSignal();
            if (signal == null) {
                throw new IllegalStateException(ErrorMessage.NO_SIGNAL);
            }
            return signal;
        }

        @Callback(direct = true,
                  doc = "function():string -- Get the signal's state (RED, YELLOW, GREEN or " +
                          "INVALID).")
        public Object[] getState(Context context, Arguments args) {
            return new Object[] { target.getState().toString() };
        }

        @Callback(direct = true, doc = "function():boolean -- Get whether the signal is forced red.")
        public Object[] isForcedRed(Context context, Arguments args) {
            return new Object[] { target.getBlockState().getValue(SignalBlock.POWERED) };
        }

        @Callback(doc = "function(forced:boolean) -- Force the signal red, or release it.")
        public Object[] setForcedRed(Context context, Arguments args) {
            boolean powered = args.checkBoolean(0);
            Level level = target.getLevel();
            if (level != null) {
                level.setBlock(target.getBlockPos(), target.getBlockState().setValue(SignalBlock.POWERED, powered),
                        2);
            }
            return null;
        }

        @Callback(direct = true, doc = "function():table -- Get the names of the trains in the signal's sections.")
        public Object[] listBlockingTrainNames(Context context, Arguments args) {
            SignalBoundary signal = signal();
            List<String> names = new ArrayList<>();
            for (boolean side : Iterate.trueAndFalse) {
                Map<BlockPos, Boolean> blockEntities = signal.blockEntities.get(side);
                if (!blockEntities.containsKey(target.getBlockPos())) {
                    continue;
                }
                UUID group = signal.groups.get(side);
                SignalEdgeGroup edgeGroup = Create.RAILWAYS.signalEdgeGroups.get(group);
                if (edgeGroup != null) {
                    for (Train train : edgeGroup.trains) {
                        names.add(train.name.getString());
                    }
                }
            }
            return new Object[] { Tables.list(names) };
        }

        @Callback(direct = true,
                  doc = "function():string -- Get the signal's type (ENTRY_SIGNAL or " +
                          "CROSS_SIGNAL).")
        public Object[] getSignalType(Context context, Arguments args) {
            return new Object[] { signal().getTypeFor(target.getBlockPos()).toString() };
        }

        @Callback(doc = "function() -- Switch the signal's type.")
        public Object[] cycleSignalType(Context context, Arguments args) {
            signal().cycleSignalType(target.getBlockPos());
            return null;
        }

        @Override
        public void onComputerEvent(ComputerEvent event) {
            if (event instanceof SignalStateChangeEvent change) {
                signal("train_signal_state_change", change.state.toString());
            }
        }
    }

    /** Signals {@code train_passing(address, train)} and {@code train_passed(address, train)}. */
    static final class TrainObserver extends CreateEnvironment<TrackObserverBlockEntity> {

        TrainObserver(TrackObserverBlockEntity blockEntity) {
            super(blockEntity, "create_train_observer");
        }

        @Callback(direct = true, doc = "function():boolean -- Get whether a train is passing.")
        public Object[] isTrainPassing(Context context, Arguments args) {
            return new Object[] { passing() != null };
        }

        @Callback(direct = true, doc = "function():string -- Get the name of the passing train, nil if none.")
        public Object[] getPassingTrainName(Context context, Arguments args) {
            Train train = passing();
            return new Object[] { train == null ? null : train.name.getString() };
        }

        private Train passing() {
            UUID id = target.passingTrainUUID;
            return id == null ? null : Create.RAILWAYS.trains.get(id);
        }

        @Override
        public void onComputerEvent(ComputerEvent event) {
            if (event instanceof TrainPassEvent pass) {
                signal(pass.passing ? "train_passing" : "train_passed", pass.train.name.getString());
            }
        }
    }

    /**
     * Signals {@code train_imminent(address, train)}, {@code train_arrival(address, train)} and
     * {@code train_departure(address, train)}.
     */
    static final class Station extends CreateEnvironment<StationBlockEntity> {

        Station(StationBlockEntity blockEntity) {
            super(blockEntity, "create_station");
        }

        private GlobalStation station() {
            GlobalStation station = target.getStation();
            if (station == null) {
                throw new IllegalStateException(ErrorMessage.STATION_NOT_ON_TRACK);
            }
            return station;
        }

        private Train train() {
            Train train = station().getPresentTrain();
            if (train == null) {
                throw new IllegalStateException(ErrorMessage.NO_TRAIN_PRESENT);
            }
            return train;
        }

        @Callback(doc = "function() -- Assemble the train in assembly mode, and leave assembly mode.")
        public Object[] assemble(Context context, Arguments args) {
            if (!target.isAssembling()) {
                throw new IllegalStateException(ErrorMessage.NOT_IN_ASSEMBLY_MODE);
            }
            target.assemble(null);
            if (target.getStation() == null || target.getStation().getPresentTrain() == null) {
                throw new IllegalStateException(ErrorMessage.CANNOT_ASSEMBLE_TRAIN);
            }
            if (!target.exitAssemblyMode()) {
                throw new IllegalStateException(ErrorMessage.CANNOT_EXIT_ASSEMBLY_MODE);
            }
            return null;
        }

        @Callback(doc = "function() -- Disassemble the present train, entering assembly mode.")
        public Object[] disassemble(Context context, Arguments args) {
            if (target.isAssembling()) {
                throw new IllegalStateException(ErrorMessage.IN_ASSEMBLY_MODE);
            }
            train();
            if (!target.enterAssemblyMode(null)) {
                throw new IllegalStateException(ErrorMessage.CANNOT_DISASSEMBLE_TRAIN);
            }
            return null;
        }

        @Callback(doc = "function(assemblyMode:boolean) -- Enter or leave assembly mode.")
        public Object[] setAssemblyMode(Context context, Arguments args) {
            if (args.checkBoolean(0)) {
                if (!target.enterAssemblyMode(null)) {
                    throw new IllegalStateException(ErrorMessage.CANNOT_ENTER_ASSEMBLY_MODE);
                }
            } else if (!target.exitAssemblyMode()) {
                throw new IllegalStateException(ErrorMessage.CANNOT_EXIT_ASSEMBLY_MODE);
            }
            return null;
        }

        @Callback(direct = true, doc = "function():boolean -- Get whether the station is in assembly mode.")
        public Object[] isInAssemblyMode(Context context, Arguments args) {
            return new Object[] { target.isAssembling() };
        }

        @Callback(direct = true, doc = "function():string -- Get the station's name.")
        public Object[] getStationName(Context context, Arguments args) {
            return new Object[] { station().name };
        }

        @Callback(doc = "function(name:string) -- Set the station's name.")
        public Object[] setStationName(Context context, Arguments args) {
            if (!target.updateName(args.checkString(0))) {
                throw new IllegalStateException(ErrorMessage.CANNOT_SET_STATION_NAME);
            }
            return null;
        }

        @Callback(direct = true, doc = "function():boolean -- Get whether a train is at the station.")
        public Object[] isTrainPresent(Context context, Arguments args) {
            return new Object[] { station().getPresentTrain() != null };
        }

        @Callback(direct = true, doc = "function():boolean -- Get whether a train is about to arrive.")
        public Object[] isTrainImminent(Context context, Arguments args) {
            return new Object[] { station().getImminentTrain() != null };
        }

        @Callback(direct = true, doc = "function():boolean -- Get whether a train is on its way to the station.")
        public Object[] isTrainEnroute(Context context, Arguments args) {
            return new Object[] { station().getNearestTrain() != null };
        }

        @Callback(direct = true, doc = "function():string -- Get the name of the present train.")
        public Object[] getTrainName(Context context, Arguments args) {
            return new Object[] { train().name.getString() };
        }

        @Callback(doc = "function(name:string) -- Rename the present train.")
        public Object[] setTrainName(Context context, Arguments args) {
            Train train = train();
            String name = args.checkString(0);
            train.name = Component.literal(name);
            AllPackets.getChannel().send(PacketDistributor.ALL.noArg(),
                    new TrainEditPacket.TrainEditReturnPacket(train.id, name, train.icon.getId(),
                            train.mapColorIndex));
            return null;
        }

        @Callback(direct = true, doc = "function():boolean -- Get whether the present train has a schedule.")
        public Object[] hasSchedule(Context context, Arguments args) {
            return new Object[] { train().runtime.getSchedule() != null };
        }

        @Callback(doc = "function():table -- Get the present train's schedule.")
        public Object[] getSchedule(Context context, Arguments args) {
            Schedule schedule = train().runtime.getSchedule();
            if (schedule == null) {
                throw new IllegalStateException(ErrorMessage.NO_SCHEDULE);
            }
            return new Object[] { fromTag(null, schedule.write()) };
        }

        @Callback(doc = "function(schedule:table) -- Give the present train a schedule.")
        public Object[] setSchedule(Context context, Arguments args) {
            Train train = train();
            Schedule schedule = Schedule.fromTag((CompoundTag) toTag(null, Tables.normalize(args.checkTable(0))));
            if (schedule.entries.isEmpty()) {
                throw new IllegalArgumentException(ErrorMessage.EMPTY_SCHEDULE);
            }
            boolean autoSchedule = train.runtime.getSchedule() == null || train.runtime.isAutoSchedule;
            train.runtime.setSchedule(schedule, autoSchedule);
            return null;
        }

        @Callback(doc = "function(destination:string):boolean[, string] -- Get whether the present train can " +
                "reach a station matching the name (with * wildcards), else why: cannot-reach or no-target.")
        public Object[] canTrainReach(Context context, Arguments args) {
            Path path = findPath(args.checkString(0));
            if (path.path != null) {
                return new Object[] { true, null };
            }
            return new Object[] { false, path.anyMatch ? ErrorMessage.CANNOT_REACH : ErrorMessage.NO_TARGET };
        }

        @Callback(doc = "function(destination:string):number[, string] -- Get the present train's distance to a " +
                "station matching the name (with * wildcards), else nil and why: cannot-reach or no-target.")
        public Object[] distanceTo(Context context, Arguments args) {
            Path path = findPath(args.checkString(0));
            if (path.path != null) {
                return new Object[] { path.path.distance, null };
            }
            return new Object[] { null, path.anyMatch ? ErrorMessage.CANNOT_REACH : ErrorMessage.NO_TARGET };
        }

        private record Path(DiscoveredPath path, boolean anyMatch) {}

        private Path findPath(String destination) {
            Train train = train();
            String regex = Glob.toRegexPattern(destination, "");
            ArrayList<GlobalStation> stations = new ArrayList<>();
            try {
                for (GlobalStation station : train.graph.getPoints(EdgePointType.STATION)) {
                    if (station.name.matches(regex)) {
                        stations.add(station);
                    }
                }
            } catch (PatternSyntaxException ignored) {}
            DiscoveredPath best = stations.isEmpty() ? null : train.navigation.findPathTo(stations,
                    Double.MAX_VALUE);
            return new Path(best, !stations.isEmpty());
        }

        @Override
        public void onComputerEvent(ComputerEvent event) {
            if (event instanceof StationTrainPresenceEvent presence) {
                signal(presence.type.name, presence.train.name.getString());
            }
        }

        private static Object fromTag(String key, Tag tag) {
            byte type = tag.getId();
            if (type == Tag.TAG_BYTE) {
                return "Count".equals(key) ? ((NumericTag) tag).getAsByte() : ((NumericTag) tag).getAsByte() != 0;
            }
            if (type == Tag.TAG_SHORT || type == Tag.TAG_INT || type == Tag.TAG_LONG) {
                return ((NumericTag) tag).getAsLong();
            }
            if (type == Tag.TAG_FLOAT || type == Tag.TAG_DOUBLE) {
                return ((NumericTag) tag).getAsDouble();
            }
            if (type == Tag.TAG_STRING) {
                return tag.getAsString();
            }
            if (tag instanceof CollectionTag<?> list) {
                List<Object> values = new ArrayList<>();
                for (Tag element : list) {
                    values.add(fromTag(null, element));
                }
                return Tables.list(values);
            }
            if (tag instanceof CompoundTag compound) {
                Map<String, Object> table = new LinkedHashMap<>();
                for (String name : compound.getAllKeys()) {
                    table.put(StringHelper.camelCaseToSnakeCase(name), fromTag(name, compound.get(name)));
                }
                return table;
            }
            throw new IllegalStateException("unknown tag type " + tag.getType().getName());
        }

        private static Tag toTag(String key, Object value) {
            if (value instanceof Boolean b) {
                return ByteTag.valueOf(b);
            }
            if (value instanceof Number number && "count".equals(key)) {
                return ByteTag.valueOf(number.byteValue());
            }
            if (value instanceof Number number) {
                return number.doubleValue() == number.intValue() ? IntTag.valueOf(number.intValue()) :
                        DoubleTag.valueOf(number.doubleValue());
            }
            if (value instanceof String s) {
                return StringTag.valueOf(s);
            }
            if (value instanceof Map<?, ?> map && map.containsKey(1)) {
                ListTag list = new ListTag();
                for (int i = 1; i <= map.size(); i++) {
                    if (map.get(i) != null) {
                        list.add(toTag(null, map.get(i)));
                    }
                }
                return list;
            }
            if (value instanceof Map<?, ?> map) {
                CompoundTag compound = new CompoundTag();
                for (Map.Entry<?, ?> entry : map.entrySet()) {
                    if (!(entry.getKey() instanceof String name)) {
                        throw new IllegalArgumentException("table key is not of type string");
                    }
                    compound.put(name.equals("id") && map.containsKey("count") ? "id" :
                            StringHelper.snakeCaseToCamelCase(name), toTag(name, entry.getValue()));
                }
                return compound;
            }
            throw new IllegalArgumentException("unknown value type " +
                    (value == null ? "nil" : value.getClass().getSimpleName()));
        }
    }
}
