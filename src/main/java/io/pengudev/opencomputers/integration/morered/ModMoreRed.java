package io.pengudev.opencomputers.integration.morered;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.common.redstone.BundledRedstone;
import io.pengudev.opencomputers.common.redstone.RedstoneSides;
import io.pengudev.opencomputers.common.registry.OCBlocks;
import io.pengudev.opencomputers.integration.ContentIntegration;
import io.pengudev.opencomputers.server.driver.DriverRegistry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.eventbus.api.IEventBus;

import commoble.morered.api.ChanneledPowerSupplier;
import commoble.morered.api.MoreRedAPI;
import commoble.morered.api.WireConnector;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * More Red integration: its bundled (and colored) cables connect to computer cases, robots, racks, microcontrollers
 * and redstone I/O blocks, which read and emit their channels as bundled redstone. More Red's channels are in
 * [0, 31], OpenComputers' bundled signals in [0, 15], like plain redstone: More Red gives other blocks half its
 * cables' strength too. Any signal stays on, both ways. Only loaded with More Red present.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ModMoreRed implements ContentIntegration<ModMoreRed> {

    private static final int MORE_RED_MAX = 31;
    private static final WireConnector CONNECTS = (level, pos, state, wirePos, wireState, wireFace, toWire) -> true;
    private static final Capability<ChanneledPowerSupplier> CHANNELED_POWER = MoreRedAPI.CHANNELED_POWER_CAPABILITY;

    private static ModMoreRed INSTANCE;

    public static ModMoreRed instance() {
        if (INSTANCE == null) {
            INSTANCE = new ModMoreRed();
        }
        return INSTANCE;
    }

    @Override
    public void registerDrivers(DriverRegistry drivers) {
        BundledRedstone.addProvider(ModMoreRed::bundledInput);
        Map<Block, WireConnector> connectors = MoreRedAPI.getCableConnectabilityRegistry();
        for (Supplier<? extends Block> block : List.of(OCBlocks.CASE_0, OCBlocks.CASE_1, OCBlocks.CASE_2,
                OCBlocks.CASE_3, OCBlocks.ROBOT, OCBlocks.RACK, OCBlocks.MICROCONTROLLER, OCBlocks.REDSTONE_IO)) {
            connectors.put(block.get(), CONNECTS);
        }
    }

    @Override
    public void registerEvents(IEventBus modBus, IEventBus forgeBus) {
        forgeBus.addGenericListener(BlockEntity.class, ModMoreRed::attachCapabilities);
    }

    private static int @Nullable [] bundledInput(Level level, BlockPos pos, Direction side) {
        BlockEntity neighbor = level.getBlockEntity(pos.relative(side));
        if (neighbor == null) {
            return null;
        }
        ChanneledPowerSupplier supplier = neighbor.getCapability(CHANNELED_POWER, side.getOpposite()).orElse(null);
        if (supplier == null) {
            return null;
        }
        BlockState state = level.getBlockState(pos);
        int[] values = new int[BundledRedstone.COLORS];
        for (int channel = 0; channel < values.length; channel++) {
            values[channel] = fromMoreRed(supplier.getPowerOnChannel(level, pos, state, null, channel));
        }
        return values;
    }

    private static void attachCapabilities(AttachCapabilitiesEvent<BlockEntity> event) {
        if (event.getObject() instanceof RedstoneSides.Holder holder) {
            Emitter emitter = new Emitter(holder);
            event.addCapability(Constants.resource("morered_channeled_power"), emitter);
            event.addListener(emitter::invalidate);
        }
    }

    private static final class Emitter implements ICapabilityProvider {

        private final Map<Direction, LazyOptional<ChanneledPowerSupplier>> sides = new EnumMap<>(Direction.class);

        Emitter(RedstoneSides.Holder holder) {
            for (Direction side : Direction.values()) {
                ChanneledPowerSupplier supplier = (level, wirePos, wireState, wireFace, channel) -> channel >= 0 &&
                        channel < BundledRedstone.COLORS ?
                                toMoreRed(holder.redstone().emittedBundledSignal(side, channel)) : 0;
                sides.put(side, LazyOptional.of(() -> supplier));
            }
        }

        @Override
        public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> capability, @Nullable Direction side) {
            return capability == CHANNELED_POWER && side != null ? sides.get(side).cast() : LazyOptional.empty();
        }

        void invalidate() {
            sides.values().forEach(LazyOptional::invalidate);
        }
    }

    static int toMoreRed(int value) {
        return value <= 0 ? 0 : Math.min(MORE_RED_MAX, value * 2 + 1);
    }

    static int fromMoreRed(int value) {
        return value <= 0 ? 0 : Math.min(BundledRedstone.MAX_SIGNAL, (value + 1) / 2);
    }
}
