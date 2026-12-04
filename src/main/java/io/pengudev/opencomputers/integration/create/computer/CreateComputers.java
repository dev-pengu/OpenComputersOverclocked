package io.pengudev.opencomputers.integration.create.computer;

import io.pengudev.opencomputers.api.driver.SidedBlock;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.integration.ModIntegration;
import io.pengudev.opencomputers.integration.computercraft.PeripheralExclusions;
import io.pengudev.opencomputers.server.driver.DriverRegistry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import com.simibubi.create.AllDisplaySources;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.compat.computercraft.AbstractComputerBehaviour;
import com.simibubi.create.compat.computercraft.ComputerCraftProxy;
import com.simibubi.create.content.contraptions.chassis.StickerBlockEntity;
import com.simibubi.create.content.kinetics.gauge.SpeedGaugeBlockEntity;
import com.simibubi.create.content.kinetics.gauge.StressGaugeBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.content.kinetics.speedController.SpeedControllerBlockEntity;
import com.simibubi.create.content.kinetics.transmission.sequencer.SequencedGearshiftBlockEntity;
import com.simibubi.create.content.logistics.packagePort.frogport.FrogportBlockEntity;
import com.simibubi.create.content.logistics.packagePort.postbox.PostboxBlockEntity;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.redstoneRequester.RedstoneRequesterBlockEntity;
import com.simibubi.create.content.logistics.stockTicker.StockTickerBlockEntity;
import com.simibubi.create.content.logistics.tableCloth.TableClothBlockEntity;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity;
import com.simibubi.create.content.redstone.nixieTube.NixieTubeBlockEntity;
import com.simibubi.create.content.trains.observer.TrackObserverBlockEntity;
import com.simibubi.create.content.trains.signal.SignalBlockEntity;
import com.simibubi.create.content.trains.station.StationBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Field;
import java.util.List;
import java.util.function.Function;

/**
 * Create's blocks with computer support (gauges, speed controllers, stations, display links, stock tickers, ...)
 * are components next to adapters, with the methods and events Create gives ComputerCraft, whether CC is installed
 * or not.
 * <p>
 * Create gives its blocks their computer behaviour from a factory, which is a fallback doing nothing without CC.
 * The factory is replaced by one giving {@link OCComputerBehaviour}s, wrapping what Create's would have given, so
 * CC computers still get their peripherals. With CC, its peripherals of these blocks are left out of adapters, as
 * they would duplicate the components.
 */
public final class CreateComputers {

    private CreateComputers() {}

    public static void register(DriverRegistry drivers) {
        installBehaviourFactory();
        CreateComponentDocs.register();
        drivers.add(new Driver());
        DisplaySource computer = AllDisplaySources.COMPUTER.get();
        DisplaySource.BY_BLOCK_ENTITY.add(OCBlockEntities.ADAPTER.get(), computer);
        DisplaySource.BY_BLOCK_ENTITY.add(OCBlockEntities.CASE.get(), computer);
        DisplaySource.BY_BLOCK_ENTITY.add(OCBlockEntities.MICROCONTROLLER.get(), computer);
        DisplaySource.BY_BLOCK_ENTITY.add(OCBlockEntities.RACK.get(), computer);
        if (ModIntegration.COMPUTERCRAFT.isLoaded()) {
            PeripheralExclusions.add(blockEntity -> type(blockEntity) != null);
        }
    }

    @SuppressWarnings("unchecked")
    private static void installBehaviourFactory() {
        try {
            Field computerFactory = ComputerCraftProxy.class.getDeclaredField("computerFactory");
            Field fallbackFactory = ComputerCraftProxy.class.getDeclaredField("fallbackFactory");
            computerFactory.setAccessible(true);
            fallbackFactory.setAccessible(true);
            var cc = (Function<SmartBlockEntity, ? extends AbstractComputerBehaviour>) computerFactory.get(null);
            Function<SmartBlockEntity, ? extends AbstractComputerBehaviour> wrapped = cc;
            if (cc == null) {
                computerFactory.set(null,
                        (Function<SmartBlockEntity, AbstractComputerBehaviour>) blockEntity -> new OCComputerBehaviour(
                                blockEntity, null));
            } else {
                computerFactory.set(null,
                        (Function<SmartBlockEntity, AbstractComputerBehaviour>) blockEntity -> new OCComputerBehaviour(
                                blockEntity, wrapped.apply(blockEntity)));
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Create's computer behaviour factory changed", e);
        }
    }

    private static final List<Type<?>> TYPES = List.of(
            new Type<>(SpeedControllerBlockEntity.class, KineticEnvironments.SpeedController::new),
            new Type<>(CreativeMotorBlockEntity.class, KineticEnvironments.CreativeMotor::new),
            new Type<>(SpeedGaugeBlockEntity.class, KineticEnvironments.Speedometer::new),
            new Type<>(StressGaugeBlockEntity.class, KineticEnvironments.Stressometer::new),
            new Type<>(SequencedGearshiftBlockEntity.class, KineticEnvironments.SequencedGearshift::new),
            new Type<>(StickerBlockEntity.class, KineticEnvironments.Sticker::new),
            new Type<>(NixieTubeBlockEntity.class, DisplayEnvironments.NixieTube::new),
            new Type<>(DisplayLinkBlockEntity.class, DisplayEnvironments.DisplayLink::new),
            new Type<>(SignalBlockEntity.class, TrainEnvironments.Signal::new),
            new Type<>(TrackObserverBlockEntity.class, TrainEnvironments.TrainObserver::new),
            new Type<>(StationBlockEntity.class, TrainEnvironments.Station::new),
            new Type<>(FrogportBlockEntity.class,
                    be -> new LogisticsEnvironments.PackagePort(be, "create_frogport")),
            new Type<>(PostboxBlockEntity.class, be -> new LogisticsEnvironments.PackagePort(be, "create_postbox")),
            new Type<>(PackagerBlockEntity.class, LogisticsEnvironments.Packager::new),
            new Type<>(StockTickerBlockEntity.class, LogisticsEnvironments.StockTicker::new),
            new Type<>(RedstoneRequesterBlockEntity.class, LogisticsEnvironments.RedstoneRequester::new),
            new Type<>(TableClothBlockEntity.class, LogisticsEnvironments.TableClothShop::new));

    private record Type<T extends SmartBlockEntity>(Class<T> type, Function<T, ManagedEnvironment> factory) {

        ManagedEnvironment create(BlockEntity blockEntity) {
            return factory.apply(type.cast(blockEntity));
        }
    }

    static @Nullable Type<?> type(BlockEntity blockEntity) {
        if (!(blockEntity instanceof SmartBlockEntity smart) ||
                !(BlockEntityBehaviour.get(smart, AbstractComputerBehaviour.TYPE) instanceof OCComputerBehaviour)) {
            return null;
        }
        for (Type<?> type : TYPES) {
            if (type.type().isInstance(blockEntity)) {
                return type;
            }
        }
        return null;
    }

    private static final class Driver implements SidedBlock {

        @Override
        public boolean worksWith(Level level, BlockPos pos, Direction side) {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            return blockEntity != null && type(blockEntity) != null;
        }

        @Override
        public @Nullable ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            Type<?> type = blockEntity == null ? null : type(blockEntity);
            return type == null ? null : type.create(blockEntity);
        }
    }
}
