package io.pengudev.opencomputers.server.driver;

import io.pengudev.opencomputers.api.driver.NamedBlock;
import io.pengudev.opencomputers.api.driver.SidedBlock;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Nameable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Combines all block drivers that work with a block into one, so a block can be driven by several drivers at
 * once (e.g. an inventory driver and a mod specific one). The environments are wrapped in a single
 * {@link CompoundBlockEnvironment}.
 */
final class CompoundBlockDriver implements SidedBlock {

    private final List<SidedBlock> drivers;

    CompoundBlockDriver(List<SidedBlock> drivers) {
        this.drivers = List.copyOf(drivers);
    }

    List<SidedBlock> drivers() {
        return drivers;
    }

    @Override
    public boolean worksWith(Level level, BlockPos pos, Direction side) {
        return drivers.stream().allMatch(driver -> driver.worksWith(level, pos, side));
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        Map<String, ManagedEnvironment> environments = new LinkedHashMap<>();
        for (SidedBlock driver : drivers) {
            ManagedEnvironment environment = driver.createEnvironment(level, pos, side);
            if (environment != null) {
                environments.put(driver.getClass().getName(), environment);
            }
        }
        if (environments.isEmpty()) {
            return null;
        }
        return new CompoundBlockEnvironment(cleanName(nameFor(level, pos, environments.values())), environments);
    }

    /** The component name: the preferred name of the highest priority named environment, or the block's name. */
    private static String nameFor(Level level, BlockPos pos, Iterable<ManagedEnvironment> environments) {
        List<NamedBlock> named = new ArrayList<>();
        for (ManagedEnvironment environment : environments) {
            if (environment instanceof NamedBlock namedBlock) {
                named.add(namedBlock);
            }
        }
        NamedBlock preferred = named.stream().max(Comparator.comparingInt(NamedBlock::priority)).orElse(null);
        if (preferred != null) {
            return preferred.preferredName();
        }
        try {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity instanceof Nameable nameable &&
                    nameable.getName().getContents() instanceof TranslatableContents translatable) {
                return stripPrefix(translatable.getKey(), "container.");
            }
            ResourceLocation block = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock());
            if (block != null && !block.getPath().equals("air")) {
                return block.getPath();
            }
            if (blockEntity != null) {
                ResourceLocation type = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(blockEntity.getType());
                if (type != null) {
                    return type.getPath();
                }
            }
        } catch (RuntimeException ignored) {}
        return "component";
    }

    private static String stripPrefix(String value, String prefix) {
        return value.startsWith(prefix) ? value.substring(prefix.length()) : value;
    }

    /** Turns a name into a valid Lua identifier, e.g. {@code "mod:Some Block"} into {@code "mod_some_block"}. */
    static String cleanName(String name) {
        String safeStart = name.matches("^[^a-zA-Z_].*") ? "_" + name : name;
        String identifier = safeStart.replaceAll("[^\\w]", "_").trim();
        return identifier.isEmpty() ? "component" : identifier.toLowerCase(java.util.Locale.ROOT);
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof CompoundBlockDriver other && other.drivers.size() == drivers.size() &&
                other.drivers.containsAll(drivers);
    }

    @Override
    public int hashCode() {
        return Objects.hash(drivers.stream().map(System::identityHashCode).sorted().toArray());
    }
}
