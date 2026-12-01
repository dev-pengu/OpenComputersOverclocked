package io.pengudev.opencomputers.integration.appeng;

import io.pengudev.opencomputers.api.driver.NamedBlock;
import io.pengudev.opencomputers.api.driver.SidedBlock;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.integration.vanilla.ManagedBlockEntityEnvironment;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Parts on an AE2 cable bus next to an adapter, addressed by the side of the cable they're on (global, 0 to 5).
 * Each kind of part has its own driver; a bus with several kinds has all their methods.
 */
public abstract class PartEnvironment extends ManagedBlockEntityEnvironment<BlockPos> implements NamedBlock {

    protected final Level level;
    private final String name;
    private final int priority;

    protected PartEnvironment(Level level, BlockPos pos, String name, int priority) {
        super(pos, name);
        this.level = level;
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

    protected <T> T part(Arguments args, int index, Class<T> type) {
        return AEUtil.checkPart(level, target, args, index, type);
    }

    public abstract static class Driver implements SidedBlock {

        private final Class<?> type;

        protected Driver(Class<?> type) {
            this.type = type;
        }

        @Override
        public boolean worksWith(Level level, BlockPos pos, Direction side) {
            return AEUtil.hasPart(level, pos, type);
        }
    }
}
