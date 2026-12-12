package io.pengudev.opencomputers.integration.appeng;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.prefab.AbstractValue;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;

import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.crafting.CalculationStrategy;
import appeng.api.networking.crafting.ICraftingCPU;
import appeng.api.networking.crafting.ICraftingLink;
import appeng.api.networking.crafting.ICraftingPlan;
import appeng.api.networking.crafting.ICraftingSimulationRequester;
import appeng.api.networking.crafting.ICraftingSubmitResult;
import appeng.api.networking.security.IActionHost;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import org.jetbrains.annotations.Nullable;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;

/**
 * A recipe known to an AE2 network, from {@code getCraftables}: requests crafting what it makes, on the network of
 * the block it came from. Crafted things go into the network's storage.
 * <p>
 * Requests are submitted without a requester, like a player's from a terminal: AE2 cancels a requested job whose
 * requester doesn't come back after a reload, and OC's values can't be AE2 requesters that come back (they aren't
 * grid node services, and the computer may be off). Their status follows the job on its CPU instead.
 */
public final class Craftable extends AbstractValue {

    private @Nullable Level level;
    private BlockPos pos = BlockPos.ZERO;
    private @Nullable AEKey key;

    public Craftable() {}

    Craftable(Level level, BlockPos pos, AEKey key) {
        this.level = level;
        this.pos = pos;
        this.key = key;
    }

    @Callback(doc = "function():table -- Returns the item stack (or fluid) representation of the crafting result.")
    public Object[] getItemStack(Context context, Arguments args) {
        return new Object[] { key == null ? null : AEUtil.convert(key, 1) };
    }

    @Callback(doc = "function([amount:int[, prioritizePower:boolean[, cpuName:string]]]):userdata -- Requests the item to be crafted, returning an object that allows tracking the crafting status.")
    public Object[] request(Context context, Arguments args) {
        if (level == null || key == null) {
            return new Object[] { null, ErrorMessage.NO_NETWORK };
        }
        IGrid grid = AEUtil.grid(level, pos);
        long amount = Math.max(1, args.optInteger(0, 1));
        boolean prioritizePower = args.optBoolean(1, true);
        String cpuName = args.optString(2, "");
        ICraftingCPU cpu = null;
        if (!cpuName.isEmpty()) {
            for (ICraftingCPU candidate : grid.getCraftingService().getCpus()) {
                if (candidate.getName() != null && cpuName.equals(candidate.getName().getString())) {
                    cpu = candidate;
                }
            }
            if (cpu == null) {
                return new Object[] { null, ErrorMessage.NO_SUCH_CPU };
            }
        }

        IGridNode node = AEUtil.node(level, pos);
        IActionHost host = () -> node;
        IActionSource source = IActionSource.ofMachine(host);
        ICraftingSimulationRequester requester = new ICraftingSimulationRequester() {

            @Override
            public IActionSource getActionSource() {
                return source;
            }

            @Override
            public IGridNode getGridNode() {
                return node;
            }
        };
        Future<ICraftingPlan> calculation = grid.getCraftingService().beginCraftingCalculation(level, requester, key,
                amount, CalculationStrategy.REPORT_MISSING_ITEMS);
        CraftingStatus status = new CraftingStatus(level, pos);
        MinecraftServer server = level.getServer();
        ICraftingCPU target = cpu;
        CompletableFuture.runAsync(() -> {
            try {
                ICraftingPlan plan = calculation.get();
                server.execute(() -> submit(plan, target, prioritizePower, source, status));
            } catch (Exception e) {
                OpenComputers.log().debug("Error calculating an AE2 crafting job.", e);
                status.fail(e.toString());
            }
        });
        return new Object[] { status };
    }

    private void submit(ICraftingPlan plan, @Nullable ICraftingCPU cpu, boolean prioritizePower, IActionSource source,
                        CraftingStatus status) {
        if (plan.simulation()) {
            status.fail("missing resources");
            return;
        }
        try {
            IGrid grid = AEUtil.grid(level, pos);
            Set<UUID> before = CraftingJobs.running(grid);
            ICraftingSubmitResult result = grid.getCraftingService().submitJob(plan, null, cpu, prioritizePower,
                    source);
            if (!result.successful()) {
                status.fail(String.valueOf(result.errorCode()).toLowerCase());
                return;
            }
            for (ICraftingCPU candidate : grid.getCraftingService().getCpus()) {
                ICraftingLink link = CraftingJobs.link(candidate);
                if (link != null && !before.contains(link.getCraftingID())) {
                    status.submitted(link);
                    return;
                }
            }
            status.submitted(null);
        } catch (IllegalStateException e) {
            status.fail(e.getMessage());
        }
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void load(CompoundTag nbt) {
        super.load(nbt);
        key = nbt.contains("key") ? AEKey.fromTagGeneric(nbt.getCompound("key")) : null;
        pos = NbtUtils.readBlockPos(nbt.getCompound("pos"));
        level = AEUtil.level(nbt.getString("dimension"));
    }

    @Override
    public void save(CompoundTag nbt) {
        super.save(nbt);
        if (key != null) {
            nbt.put("key", key.toTagGeneric());
        }
        nbt.put("pos", NbtUtils.writeBlockPos(pos));
        if (level != null) {
            nbt.putString("dimension", level.dimension().location().toString());
        }
    }
}
