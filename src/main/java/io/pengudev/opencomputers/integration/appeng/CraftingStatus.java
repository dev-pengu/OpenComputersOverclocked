package io.pengudev.opencomputers.integration.appeng;

import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.prefab.AbstractValue;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.Level;

import appeng.api.networking.crafting.ICraftingLink;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * The status of a crafting request, from {@link Craftable#request}: running while its job is on one of the network's
 * CPUs (by the job's ID, so it keeps working after a reload), then done or canceled. After a reload, a job that
 * was canceled while the status wasn't loaded counts as done.
 */
public final class CraftingStatus extends AbstractValue {

    private @Nullable Level level;
    private BlockPos pos = BlockPos.ZERO;

    private volatile boolean computing = true;
    private volatile boolean failed;
    private volatile String reason = "no link";
    private volatile @Nullable UUID job;
    private volatile @Nullable ICraftingLink link;
    private volatile @Nullable Boolean ended;

    public CraftingStatus() {}

    CraftingStatus(Level level, BlockPos pos) {
        this.level = level;
        this.pos = pos;
    }

    void submitted(@Nullable ICraftingLink value) {
        link = value;
        job = value == null ? null : value.getCraftingID();
        if (value == null) {
            ended = false;
        }
        computing = false;
    }

    void fail(String why) {
        failed = true;
        reason = "request failed (" + why + ")";
        computing = false;
    }

    private @Nullable Boolean ended() {
        if (ended != null || job == null || level == null) {
            return ended;
        }
        if (AEUtil.node(level, pos) == null) {
            return null;
        }
        if (CraftingJobs.running(AEUtil.grid(level, pos)).contains(job)) {
            return null;
        }
        ICraftingLink current = link;
        ended = current != null && current.isCanceled();
        return ended;
    }

    @Callback(doc = "function():boolean -- Get whether the crafting request has been canceled.")
    public Object[] isCanceled(Context context, Arguments args) {
        if (computing) {
            return new Object[] { false, "computing" };
        }
        if (failed) {
            return new Object[] { true, reason };
        }
        Boolean canceled = ended();
        return new Object[] { canceled != null && canceled };
    }

    @Callback(doc = "function():boolean -- Get whether the crafting request is done.")
    public Object[] isDone(Context context, Arguments args) {
        if (computing) {
            return new Object[] { false, "computing" };
        }
        if (failed) {
            return new Object[] { false, reason };
        }
        Boolean canceled = ended();
        return new Object[] { canceled != null && !canceled };
    }

    @Override
    public void load(CompoundTag nbt) {
        super.load(nbt);
        pos = NbtUtils.readBlockPos(nbt.getCompound("pos"));
        level = AEUtil.level(nbt.getString("dimension"));
        failed = nbt.getBoolean("failed");
        reason = nbt.getString("reason");
        job = nbt.hasUUID("job") ? nbt.getUUID("job") : null;
        ended = nbt.contains("ended") ? nbt.getBoolean("ended") : null;
        computing = false;
    }

    @Override
    public void save(CompoundTag nbt) {
        super.save(nbt);
        nbt.put("pos", NbtUtils.writeBlockPos(pos));
        if (level != null) {
            nbt.putString("dimension", level.dimension().location().toString());
        }
        boolean saveFailed = failed || computing;
        nbt.putBoolean("failed", saveFailed);
        nbt.putString("reason", computing ? "request failed (interrupted while computing)" : reason);
        UUID id = job;
        if (id != null) {
            nbt.putUUID("job", id);
        }
        Boolean end = ended;
        if (end != null) {
            nbt.putBoolean("ended", end);
        } else if (id == null && !saveFailed) {
            nbt.putBoolean("ended", false);
        }
    }
}
