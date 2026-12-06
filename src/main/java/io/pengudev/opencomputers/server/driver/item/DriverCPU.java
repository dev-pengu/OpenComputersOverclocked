package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.driver.EnvironmentProvider;
import io.pengudev.opencomputers.api.driver.item.CallBudget;
import io.pengudev.opencomputers.api.driver.item.MutableProcessor;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.machine.Architecture;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.common.item.CPUItem;
import io.pengudev.opencomputers.common.item.ProcessorItem;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ComputerConfig;
import io.pengudev.opencomputers.server.component.CPU;
import io.pengudev.opencomputers.server.machine.MachineAPIImpl;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import java.util.Collection;

/**
 * The driver for CPUs. The architecture is stored in the stack's tag, by class name; without one, CPUs use the
 * first registered architecture.
 */
public class DriverCPU extends ItemDriver implements MutableProcessor, CallBudget {

    public static final DriverCPU INSTANCE = new DriverCPU();

    public static final String TAG_ARCHITECTURE_CLASS = "oc:archClass";
    public static final String TAG_ARCHITECTURE_NAME = "oc:archName";

    public static final EnvironmentProvider PROVIDER = stack -> INSTANCE.worksWith(stack) ? CPU.class : null;

    protected DriverCPU() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.getItem() instanceof CPUItem;
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host) {
        return isClient(host) ? null : new CPU(cpuTier(stack));
    }

    @Override
    public Slot slot(ItemStack stack) {
        return Slot.OCSlot.CPU;
    }

    @Override
    public int tier(ItemStack stack) {
        return cpuTier(stack);
    }

    public int cpuTier(ItemStack stack) {
        return stack.getItem() instanceof ProcessorItem processor ? processor.cpuTier() : 0;
    }

    @Override
    public int supportedComponents(ItemStack stack) {
        return ConfigModules.get(ComputerConfig.class).cpuComponentCount(cpuTier(stack));
    }

    @Override
    public Collection<Class<? extends Architecture>> allArchitectures() {
        return MachineAPIImpl.INSTANCE.architectures();
    }

    @Override
    public @Nullable Class<? extends Architecture> architecture(ItemStack stack) {
        Collection<Class<? extends Architecture>> architectures = allArchitectures();
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains(TAG_ARCHITECTURE_CLASS, Tag.TAG_STRING)) {
            String className = tag.getString(TAG_ARCHITECTURE_CLASS);
            // Only registered architectures, so stacks can't make us load arbitrary classes.
            for (Class<? extends Architecture> architecture : architectures) {
                if (architecture.getName().equals(className)) {
                    return architecture;
                }
            }
            OpenComputers.log().warn("Unknown CPU architecture '{}'. Resetting CPU to use the default.", className);
            tag.remove(TAG_ARCHITECTURE_CLASS);
            tag.remove(TAG_ARCHITECTURE_NAME);
        }
        return architectures.stream().findFirst().orElse(null);
    }

    @Override
    public void setArchitecture(ItemStack stack, Class<? extends Architecture> architecture) {
        if (!worksWith(stack)) {
            throw new IllegalArgumentException("Unsupported processor type.");
        }
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString(TAG_ARCHITECTURE_CLASS, architecture.getName());
        tag.putString(TAG_ARCHITECTURE_NAME, MachineAPIImpl.INSTANCE.getArchitectureName(architecture));
    }

    /** The name of the architecture set on the stack, if any. Works on clients, unlike {@link #architecture}. */
    public static @Nullable String architectureName(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(TAG_ARCHITECTURE_NAME, Tag.TAG_STRING) ?
                tag.getString(TAG_ARCHITECTURE_NAME) : null;
    }

    @Override
    public double getCallBudget(ItemStack stack) {
        return ConfigModules.get(ComputerConfig.class).callBudget(Math.max(0, Math.min(2, tier(stack))));
    }
}
