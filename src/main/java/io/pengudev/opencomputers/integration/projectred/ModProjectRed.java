package io.pengudev.opencomputers.integration.projectred;

import io.pengudev.opencomputers.common.redstone.BundledRedstone;
import io.pengudev.opencomputers.common.redstone.RedstoneSides;
import io.pengudev.opencomputers.common.tool.Wrenches;
import io.pengudev.opencomputers.integration.ContentIntegration;
import io.pengudev.opencomputers.server.driver.DriverRegistry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import mrtjp.projectred.api.IBundledTileInteraction;
import mrtjp.projectred.api.IScrewdriver;
import mrtjp.projectred.api.ITransmissionAPI;
import mrtjp.projectred.api.ProjectRedAPI;
import org.jetbrains.annotations.Nullable;

/**
 * Project Red integration: its bundled cables connect to computer cases, robots, racks, microcontrollers and
 * redstone I/O blocks, which read and emit their colors as bundled redstone, and its screwdriver works as a wrench.
 * Project Red's signals are in [0, 255] and weaken by one per cable block; OpenComputers' are in [0, 15], so 15 is
 * sent as 255 and stays 15 for 17 blocks. Any signal stays on, both ways. Bundled cables need Project Red
 * Transmission; the screwdriver is in Project Red Core.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ModProjectRed implements ContentIntegration<ModProjectRed> {

    private static final int PROJECT_RED_MAX = 255;

    private static ModProjectRed INSTANCE;

    public static ModProjectRed instance() {
        if (INSTANCE == null) {
            INSTANCE = new ModProjectRed();
        }
        return INSTANCE;
    }

    @Override
    public void registerDrivers(DriverRegistry drivers) {
        Wrenches.addType(new Screwdriver());
        ITransmissionAPI transmission = ProjectRedAPI.transmissionAPI;
        if (transmission != null) {
            BundledRedstone.addProvider((level, pos, side) -> fromProjectRed(transmission.getBundledInput(level, pos,
                    side)));
            transmission.registerBundledTileInteraction(new Emitter());
        }
    }

    static int @Nullable [] fromProjectRed(byte @Nullable [] signal) {
        if (signal == null) {
            return null;
        }
        int[] values = new int[BundledRedstone.COLORS];
        for (int color = 0; color < values.length && color < signal.length; color++) {
            values[color] = fromProjectRed(signal[color] & 0xFF);
        }
        return values;
    }

    static int fromProjectRed(int value) {
        return value <= 0 ? 0 : Math.min(BundledRedstone.MAX_SIGNAL,
                (value * BundledRedstone.MAX_SIGNAL + PROJECT_RED_MAX - 1) / PROJECT_RED_MAX);
    }

    static int toProjectRed(int value) {
        return value <= 0 ? 0 : Math.min(PROJECT_RED_MAX, value * (PROJECT_RED_MAX / BundledRedstone.MAX_SIGNAL));
    }

    /** Lets bundled cables connect to our redstone emitters and read their bundled outputs. */
    private static final class Emitter implements IBundledTileInteraction {

        @Override
        public boolean isValidInteractionFor(Level level, BlockPos pos, Direction side) {
            return level.getBlockEntity(pos) instanceof RedstoneSides.Holder;
        }

        @Override
        public boolean canConnectBundled(Level level, BlockPos pos, Direction side) {
            return true;
        }

        @Override
        public byte @Nullable [] getBundledSignal(Level level, BlockPos pos, Direction side) {
            if (!(level.getBlockEntity(pos) instanceof RedstoneSides.Holder holder)) {
                return null;
            }
            byte[] signal = new byte[BundledRedstone.COLORS];
            for (int color = 0; color < signal.length; color++) {
                signal[color] = (byte) toProjectRed(holder.redstone().emittedBundledSignal(side, color));
            }
            return signal;
        }
    }

    private static final class Screwdriver implements Wrenches.WrenchType {

        @Override
        public boolean isWrench(ItemStack stack) {
            return stack.getItem() instanceof IScrewdriver;
        }

        @Override
        public void used(Player player, InteractionHand hand, ItemStack stack, BlockPos pos) {
            if (stack.getItem() instanceof IScrewdriver screwdriver && screwdriver.canUse(player, stack)) {
                screwdriver.damageScrewdriver(player, stack);
            }
        }
    }
}
