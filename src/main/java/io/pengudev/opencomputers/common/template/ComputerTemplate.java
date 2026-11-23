package io.pengudev.opencomputers.common.template;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.driver.Item;
import io.pengudev.opencomputers.api.driver.item.Memory;
import io.pengudev.opencomputers.api.driver.item.Processor;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.machine.Architecture;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.server.driver.DriverRegistry;

import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Base of templates of devices that are computers: they need a CPU and, mostly, RAM, and their parts' complexity
 * is limited by their case's and CPU's tiers.
 */
public abstract class ComputerTemplate implements AssemblerTemplates.Template {

    public static final String PREFIX = "gui." + Constants.MOD_ID + ".assembler.";
    public static final String COLLECT_RESULT = PREFIX + "collect_result";
    public static final String COMPLEXITY = PREFIX + "complexity";
    public static final String INSERT_TEMPLATE = PREFIX + "insert_template";
    public static final String INSERT_CPU = PREFIX + "insert_cpu";
    public static final String INSERT_RAM = PREFIX + "insert_ram";
    public static final String PROGRESS = PREFIX + "progress";
    public static final String RUN = PREFIX + "run";
    public static final String WARNINGS = PREFIX + "warnings";
    public static final String WARNING = PREFIX + "warning.";

    public static final int[] COMPLEXITY_BY_TIER = { 12, 24, 32, 9001 };

    public static final String[][] ENGLISH = {
            { COLLECT_RESULT, "Collect output" },
            { COMPLEXITY, "Complexity: %s/%s" },
            { INSERT_TEMPLATE, "Insert a base part" },
            { INSERT_CPU, "Insert a CPU" },
            { INSERT_RAM, "Insert some RAM" },
            { PROGRESS, "Progress: %s%% (%s)" },
            { RUN, "Assemble" },
            { WARNINGS, "§eWarning§7: Recommended components are missing." },
            { WARNING + "bios", "BIOS" },
            { WARNING + "graphics_card", "Graphics Card" },
            { WARNING + "inventory", "Inventory Upgrade" },
            { WARNING + "keyboard", "Keyboard" },
            { WARNING + "os", "Bootable Medium" },
            { WARNING + "screen", "Screen" } };

    protected abstract Class<? extends EnvironmentHost> hostClass();

    protected abstract int caseTier(Container inventory);

    protected Map<String, Predicate<Container>> suggestedComponents() {
        return new LinkedHashMap<>();
    }

    protected @Nullable Item driverFor(ItemStack stack) {
        return stack.isEmpty() ? null : DriverRegistry.INSTANCE.driverFor(stack, hostClass());
    }

    @Override
    public AssemblerTemplates.Validation validate(Container inventory) {
        boolean hasCPU = hasCPU(inventory);
        boolean hasRAM = hasRAM(inventory);
        boolean requiresRAM = requiresRAM(inventory);
        int complexity = complexity(inventory);
        int maxComplexity = maxComplexity(inventory);
        boolean valid = caseTier(inventory) >= 0 && hasCPU && (hasRAM || !requiresRAM) &&
                complexity <= maxComplexity;
        Component progress = !hasCPU ? Component.translatable(INSERT_CPU) :
                !hasRAM && requiresRAM ? Component.translatable(INSERT_RAM) :
                        Component.translatable(COMPLEXITY, complexity, maxComplexity);
        List<Component> warnings = new ArrayList<>();
        suggestedComponents().forEach((name, check) -> {
            if (!check.test(inventory)) {
                warnings.add(Component.literal("- ").append(Component.translatable(WARNING + name)));
            }
        });
        if (!warnings.isEmpty()) {
            warnings.add(0, Component.translatable(WARNINGS));
        }
        return new AssemblerTemplates.Validation(valid, progress, warnings);
    }

    protected static List<ItemStack> parts(Container inventory) {
        List<ItemStack> result = new ArrayList<>();
        for (int slot = 1; slot < inventory.getContainerSize(); slot++) {
            if (!inventory.getItem(slot).isEmpty()) {
                result.add(inventory.getItem(slot));
            }
        }
        return result;
    }

    protected boolean exists(Container inventory, Predicate<ItemStack> predicate) {
        return parts(inventory).stream().anyMatch(predicate);
    }

    protected boolean hasCPU(Container inventory) {
        return exists(inventory, stack -> driverFor(stack) instanceof Processor);
    }

    protected boolean hasRAM(Container inventory) {
        return exists(inventory, stack -> driverFor(stack) instanceof Memory);
    }

    protected boolean requiresRAM(Container inventory) {
        return !exists(inventory, stack -> {
            if (driverFor(stack) instanceof Processor processor) {
                Class<? extends Architecture> architecture = processor.architecture(stack);
                return architecture != null &&
                        architecture.getAnnotation(Architecture.NoMemoryRequirements.class) != null;
            }
            return false;
        });
    }

    protected boolean hasSlot(Container inventory, Slot kind) {
        return exists(inventory, stack -> {
            Item driver = driverFor(stack);
            return driver != null && driver.slot(stack) == kind;
        });
    }

    protected boolean hasFileSystem(Container inventory) {
        return hasSlot(inventory, Slot.OCSlot.Floppy) || hasSlot(inventory, Slot.OCSlot.HDD);
    }

    protected int complexity(Container inventory) {
        int result = 0;
        for (ItemStack stack : parts(inventory)) {
            Item driver = driverFor(stack);
            if (driver == null || driver instanceof Processor) {
                continue;
            }
            if (driver instanceof io.pengudev.opencomputers.api.driver.item.Container) {
                result += (1 + driver.tier(stack)) * 2;
            } else if (driver.slot(stack) != Slot.OCSlot.EEPROM) {
                result += 1 + driver.tier(stack);
            }
        }
        return result;
    }

    protected int maxComplexity(Container inventory) {
        int caseTier = caseTier(inventory);
        int cpuTier = 0;
        for (ItemStack stack : parts(inventory)) {
            if (driverFor(stack) instanceof Processor processor) {
                cpuTier += processor.tier(stack);
            }
        }
        if (caseTier >= 0 && hasCPU(inventory)) {
            return COMPLEXITY_BY_TIER[Math.min(caseTier, COMPLEXITY_BY_TIER.length - 1)] -
                    (Math.min(2, caseTier) - cpuTier) * 6;
        }
        return 0;
    }
}
