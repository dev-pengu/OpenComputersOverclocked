package io.pengudev.opencomputers.common.agent;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

/**
 * An agent breaking a block over time, like players do, see {@link AgentPlayer#clickBlock}: shows the cracks
 * growing and breaks the block once done. It stops if the block goes away, the agent's computer stops, or the agent
 * flies off.
 */
public final class BlockBreaking {

    /** How far from the block's center an agent can be and keep breaking it. */
    private static final double MAX_DISTANCE_SQR = 2.5 * 2.5;

    private final AgentHost agent;
    private @Nullable BlockPos pos;
    private int breakerId;
    private int ticks;
    private int ticksTotal;
    private int lastStage = -1;

    public BlockBreaking(AgentHost agent) {
        this.agent = agent;
    }

    public void start(BlockPos pos, int ticks, int breakerId) {
        stop();
        this.pos = pos;
        this.breakerId = breakerId;
        this.ticks = 0;
        this.ticksTotal = Math.max(1, ticks);
    }

    public void stop() {
        if (pos != null && agent.level() != null) {
            agent.level().destroyBlockProgress(breakerId, pos, -1);
        }
        pos = null;
        lastStage = -1;
    }

    public void tick() {
        if (pos == null) {
            return;
        }
        Level level = agent.level();
        if (!level.isLoaded(pos) || level.getBlockState(pos).isAir() || agent.machine() == null ||
                !agent.machine().isRunning() || Vec3.atCenterOf(pos).distanceToSqr(agent.xPosition(),
                        agent.yPosition(), agent.zPosition()) > MAX_DISTANCE_SQR) {
            stop();
            return;
        }
        int stage = 10 * ticks / ticksTotal;
        if (stage >= 10) {
            BlockPos broken = pos;
            stop();
            ((AgentPlayer) agent.player()).breakBlock(broken);
            return;
        }
        ticks++;
        if (stage != lastStage) {
            lastStage = stage;
            level.destroyBlockProgress(breakerId, pos, stage);
        }
    }
}
