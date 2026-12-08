package io.pengudev.opencomputers.server.machine;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ComputerConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.thread.SidedThreadGroups;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Runs machines: the worker thread pool executing architectures, and closing machines that are shutting down at
 * the end of each server tick (after things had a chance to save).
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@Mod.EventBusSubscriber(modid = Constants.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MachineExecutor {

    private static volatile ScheduledExecutorService pool;

    private static final Set<MachineImpl> CLOSING = new LinkedHashSet<>();

    /** Runs the task on a worker thread after the delay. */
    static void schedule(Runnable task, long delayMillis) {
        pool().schedule(task, delayMillis, TimeUnit.MILLISECONDS);
    }

    private static ScheduledExecutorService pool() {
        ScheduledExecutorService result = pool;
        if (result == null) {
            synchronized (MachineExecutor.class) {
                result = pool;
                if (result == null) {
                    result = createPool(ConfigModules.get(ComputerConfig.class).threads);
                    pool = result;
                }
            }
        }
        return result;
    }

    private static ScheduledExecutorService createPool(int threads) {
        AtomicInteger counter = new AtomicInteger(1);
        return new ScheduledThreadPoolExecutor(threads, runnable -> {
            // Workers belong to the server thread group, so they count as server side (e.g. for creating nodes).
            Thread thread = new Thread(SidedThreadGroups.SERVER, runnable,
                    "OpenComputers-Computer-" + counter.getAndIncrement());
            thread.setDaemon(true);
            thread.setPriority(Thread.MIN_PRIORITY + (Thread.NORM_PRIORITY - Thread.MIN_PRIORITY) / 2);
            return thread;
        });
    }

    // ----------------------------------------------------------------------- //

    static void scheduleClose(MachineImpl machine) {
        synchronized (CLOSING) {
            CLOSING.add(machine);
        }
    }

    static void unscheduleClose(MachineImpl machine) {
        synchronized (CLOSING) {
            CLOSING.remove(machine);
        }
    }

    /**
     * Closes machines that are shutting down. Machines normally close themselves in their update, but their host
     * may stop updating them, e.g. when it's removed.
     */
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase == TickEvent.Phase.END) {
            processScheduledCloses();
        }
    }

    static void processScheduledCloses() {
        List<MachineImpl> machines;
        synchronized (CLOSING) {
            machines = new ArrayList<>(CLOSING);
        }
        for (MachineImpl machine : machines) {
            if (!machine.tryClose()) {
                continue;
            }
            unscheduleClose(machine);
            // A machine whose host is gone won't be removed from its network by anything else.
            Level level = machine.host().level();
            BlockPos pos = BlockPos.containing(machine.host().xPosition(), machine.host().yPosition(),
                    machine.host().zPosition());
            if ((level == null || !level.isLoaded(pos)) && machine.node() != null) {
                machine.node().remove();
            }
        }
    }
}
