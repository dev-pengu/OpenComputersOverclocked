package io.pengudev.opencomputers.integration.gregtech;

import io.pengudev.opencomputers.api.driver.NamedBlock;
import io.pengudev.opencomputers.api.driver.SidedBlock;
import io.pengudev.opencomputers.integration.vanilla.ManagedBlockEntityEnvironment;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.Capability;

import org.jetbrains.annotations.Nullable;

/**
 * A GregTech block next to an adapter, driven through one of GregTech's capabilities. The capability is looked up
 * on each call, as GregTech hands out new objects for machines whose parts change (like a multiblock's).
 */
abstract class MachineEnvironment<T> extends ManagedBlockEntityEnvironment<BlockPos> implements NamedBlock {

    private final Level level;
    private final Capability<T> capability;
    private final String name;
    private final int priority;

    MachineEnvironment(Level level, BlockPos pos, Capability<T> capability, String name, int priority) {
        super(pos, name);
        this.level = level;
        this.capability = capability;
        this.name = name;
        this.priority = priority;
    }

    @Override
    public String preferredName() {
        return name;
    }

    @Override
    public int priority() {
        return priority;
    }

    /** The block's capability; fails the call when the block lost it. */
    protected T machine() {
        T value = find(level, target, capability);
        if (value == null) {
            throw new IllegalStateException("machine is gone");
        }
        return value;
    }

    static <T> @Nullable T find(Level level, BlockPos pos, Capability<T> capability) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof IMachineBlockEntity)) {
            return null;
        }
        T value = blockEntity.getCapability(capability, null).resolve().orElse(null);
        for (int i = 0; value == null && i < Direction.values().length; i++) {
            value = blockEntity.getCapability(capability, Direction.values()[i]).resolve().orElse(null);
        }
        return value;
    }

    abstract static class Driver<T> implements SidedBlock {

        private final Capability<T> capability;

        Driver(Capability<T> capability) {
            this.capability = capability;
        }

        @Override
        public boolean worksWith(Level level, BlockPos pos, Direction side) {
            return find(level, pos, capability) != null;
        }
    }
}
