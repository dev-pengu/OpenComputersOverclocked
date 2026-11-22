package io.pengudev.opencomputers.server.machine.lua;

import io.pengudev.opencomputers.api.driver.item.Memory;
import io.pengudev.opencomputers.api.driver.item.MutableProcessor;
import io.pengudev.opencomputers.api.driver.item.Processor;
import io.pengudev.opencomputers.api.machine.Architecture;
import io.pengudev.opencomputers.api.machine.Machine;
import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.LuaConfig;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.driver.DriverRegistry;
import io.pengudev.opencomputers.server.machine.MachineAPIImpl;

import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** Logic shared by the Lua architectures' APIs. */
public final class LuaSupport {

    private static final String KERNEL = "/assets/open_computers_rebooted/lua/machine.lua";

    private LuaSupport() {}

    /** The kernel, which loads the BIOS from the EEPROM. */
    public static InputStream kernel() {
        InputStream stream = LuaSupport.class.getResourceAsStream(KERNEL);
        if (stream == null) {
            throw new IllegalStateException("Missing Lua kernel " + KERNEL);
        }
        return stream;
    }

    /** The memory provided by the memory components, in bytes, capped by the config. */
    public static int memoryInBytes(Iterable<ItemStack> components) {
        double total = 0;
        for (ItemStack stack : components) {
            if (DriverRegistry.INSTANCE.driverFor(stack) instanceof Memory memory) {
                total += memory.amount(stack) * 1024;
            }
        }
        return (int) Math.max(0, Math.min(total, ConfigModules.get(LuaConfig.class).maxTotalRam));
    }

    /** The visible component with the address, or the machine itself; null otherwise. */
    public static @Nullable Component visibleComponent(Machine machine, String address) {
        Node node = machine.node();
        if (node == null || node.network() == null) {
            return null;
        }
        return node.network().node(address) instanceof Component component &&
                (component.canBeSeenFrom(node) || component == node) ? component : null;
    }

    public static double energy(Machine machine) {
        if (ConfigModules.get(PowerConfig.class).ignorePower) {
            return Double.POSITIVE_INFINITY;
        }
        return machine.node() instanceof Connector connector ? connector.globalBuffer() : 0;
    }

    public static double maxEnergy(Machine machine) {
        return machine.node() instanceof Connector connector ? connector.globalBufferSize() : 0;
    }

    // ----------------------------------------------------------------------- //
    // Time. Game time is in ticks, 24000 per day, so an hour is a thousand ticks. Minecraft days start at 6
    // o'clock, timestamps at 1 o'clock, hence the five hours added.

    /** {@code os.time()}: the current game time as a timestamp, in seconds. */
    public static double gameTimestamp(Machine machine) {
        return ((machine.gameTime() + 5000) * 60 * 60) / 1000.0;
    }

    /** The default time for {@code os.date()}. */
    public static double gameDateTimestamp(Machine machine) {
        return ((machine.gameTime() + 6000) * 60 * 60) / 1000.0;
    }

    // ----------------------------------------------------------------------- //
    // CPU architectures

    private record ProcessorStack(ItemStack stack, Processor processor) {}

    private static @Nullable ProcessorStack processor(Machine machine) {
        for (ItemStack stack : machine.host().internalComponents()) {
            if (stack != null && DriverRegistry.INSTANCE.driverFor(stack) instanceof Processor processor) {
                return new ProcessorStack(stack, processor);
            }
        }
        return null;
    }

    /** The names of the architectures the CPU supports. */
    public static List<String> architectures(Machine machine) {
        ProcessorStack cpu = processor(machine);
        List<String> names = new ArrayList<>();
        if (cpu == null) {
            return names;
        }
        if (cpu.processor() instanceof MutableProcessor mutable) {
            for (Class<? extends Architecture> architecture : mutable.allArchitectures()) {
                names.add(MachineAPIImpl.INSTANCE.getArchitectureName(architecture));
            }
        } else if (cpu.processor().architecture(cpu.stack()) != null) {
            names.add(MachineAPIImpl.INSTANCE.getArchitectureName(cpu.processor().architecture(cpu.stack())));
        }
        return names;
    }

    /** The name of the CPU's current architecture, or null without a CPU. */
    public static @Nullable String architecture(Machine machine) {
        ProcessorStack cpu = processor(machine);
        if (cpu == null || cpu.processor().architecture(cpu.stack()) == null) {
            return null;
        }
        return MachineAPIImpl.INSTANCE.getArchitectureName(cpu.processor().architecture(cpu.stack()));
    }

    /** The result of {@link #setArchitecture}. */
    public enum SetArchitectureResult {
        CHANGED,
        UNCHANGED,
        UNKNOWN,
        /** The CPU can't switch architectures, or there is none. */
        UNSUPPORTED
    }

    /** Switches the CPU's architecture, which takes effect when the machine restarts. */
    public static SetArchitectureResult setArchitecture(Machine machine, String name) {
        ProcessorStack cpu = processor(machine);
        if (cpu == null || !(cpu.processor() instanceof MutableProcessor mutable)) {
            return SetArchitectureResult.UNSUPPORTED;
        }
        for (Class<? extends Architecture> architecture : mutable.allArchitectures()) {
            if (MachineAPIImpl.INSTANCE.getArchitectureName(architecture).equals(name)) {
                if (architecture == mutable.architecture(cpu.stack())) {
                    return SetArchitectureResult.UNCHANGED;
                }
                mutable.setArchitecture(cpu.stack(), architecture);
                return SetArchitectureResult.CHANGED;
            }
        }
        return SetArchitectureResult.UNKNOWN;
    }
}
