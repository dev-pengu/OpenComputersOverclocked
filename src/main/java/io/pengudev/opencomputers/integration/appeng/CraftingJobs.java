package io.pengudev.opencomputers.integration.appeng;

import appeng.api.networking.IGrid;
import appeng.api.networking.crafting.ICraftingCPU;
import appeng.api.networking.crafting.ICraftingLink;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Finds crafting jobs on a network's CPUs by their link's ID. AE2's API doesn't expose that, so this is the one
 * place using AE2 internals ({@code CraftingCPUCluster}); {@code AppEngGameTests} catches changes to them.
 */
final class CraftingJobs {

    private CraftingJobs() {}

    /** The IDs of the jobs running on the network's CPUs. Server thread. */
    static Set<UUID> running(IGrid grid) {
        Set<UUID> ids = new HashSet<>();
        for (ICraftingCPU cpu : grid.getCraftingService().getCpus()) {
            ICraftingLink link = link(cpu);
            if (link != null) {
                ids.add(link.getCraftingID());
            }
        }
        return ids;
    }

    /** The link of the job the CPU runs, or null. */
    static @Nullable ICraftingLink link(ICraftingCPU cpu) {
        return cpu instanceof CraftingCPUCluster cluster ? cluster.craftingLogic.getLastLink() : null;
    }
}
