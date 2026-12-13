package io.pengudev.opencomputers.integration.appeng;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.driver.NamedBlock;
import io.pengudev.opencomputers.api.internal.Database;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.integration.vanilla.ManagedBlockEntityEnvironment;
import io.pengudev.opencomputers.util.DatabaseAccess;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import appeng.api.networking.IGrid;
import appeng.api.networking.crafting.ICraftingCPU;
import appeng.api.networking.energy.IEnergyService;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import it.unimi.dsi.fastutil.objects.Object2LongMap;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Access to the AE2 network of a block next to an adapter (a controller, interface or pattern provider): its CPUs,
 * stored items and fluids, recipes to request crafting with, and power.
 */
public abstract class NetworkControl extends ManagedBlockEntityEnvironment<BlockPos> implements NamedBlock {

    protected final Level level;
    private final String name;

    protected NetworkControl(Level level, BlockPos pos, String name) {
        super(pos, name);
        this.level = level;
        this.name = name;
    }

    @Override
    public String preferredName() {
        return name;
    }

    protected IGrid grid() {
        return AEUtil.grid(level, target);
    }

    @Callback(doc = "function():table -- Get a list of tables representing the available CPUs in the network.")
    public Object[] getCpus(Context context, Arguments args) {
        List<Map<String, Object>> cpus = new ArrayList<>();
        for (ICraftingCPU cpu : grid().getCraftingService().getCpus()) {
            Map<String, Object> entry = new HashMap<>();
            entry.put("name", cpu.getName() == null ? "" : cpu.getName().getString());
            entry.put("storage", cpu.getAvailableStorage());
            entry.put("coprocessors", cpu.getCoProcessors());
            entry.put("busy", cpu.isBusy());
            cpus.add(entry);
        }
        return new Object[] { cpus };
    }

    @Callback(doc = "function([filter:table]):table -- Get a list of known recipes (for items, fluids and others). These can be used to issue crafting requests.")
    public Object[] getCraftables(Context context, Arguments args) {
        Map<?, ?> filter = args.optTable(0, Map.of());
        IGrid grid = grid();
        Set<AEKey> craftables = grid.getCraftingService().getCraftables(key -> true);
        List<Object> result = new ArrayList<>();
        for (AEKey key : craftables) {
            if (filter.isEmpty() || AEUtil.matches(AEUtil.convert(key, 0), filter)) {
                result.add(new Craftable(level, target, key));
            }
        }
        return new Object[] { result };
    }

    @Callback(doc = "function([filter:table]):table -- Get a list of the stored items in the network.")
    public Object[] getItemsInNetwork(Context context, Arguments args) {
        Map<?, ?> filter = args.optTable(0, Map.of());
        return new Object[] { stored(AEItemKey.class, filter) };
    }

    @Callback(doc = "function([filter:table]):table -- Get a list of the stored fluids in the network.")
    public Object[] getFluidsInNetwork(Context context, Arguments args) {
        Map<?, ?> filter = args.optTable(0, Map.of());
        return new Object[] { stored(AEFluidKey.class, filter) };
    }

    private List<Map<Object, Object>> stored(Class<? extends AEKey> type, Map<?, ?> filter) {
        IGrid grid = grid();
        List<Map<Object, Object>> result = new ArrayList<>();
        for (Object2LongMap.Entry<AEKey> entry : grid.getStorageService().getCachedInventory()) {
            if (type.isInstance(entry.getKey())) {
                Map<Object, Object> stack = AEUtil.convert(entry.getKey(), entry.getLongValue());
                stack.put("isCraftable", grid.getCraftingService().isCraftable(entry.getKey()));
                if (AEUtil.matches(stack, filter)) {
                    result.add(stack);
                }
            }
        }
        return result;
    }

    @Callback(doc = "function(filter:table, dbAddress:string[, startSlot:number[, count:number]]):boolean -- Store items in the network matching the specified filter in the database with the specified address.")
    public Object[] store(Context context, Arguments args) {
        Map<?, ?> filter = args.checkTable(0);
        Database database = DatabaseAccess.database(node(), args.checkString(1));
        int slot = args.optInteger(2, 1) - 1;
        if (slot < 0 || slot >= database.size()) {
            throw new IllegalArgumentException(ErrorMessage.INVALID_SLOT);
        }
        int count = args.optInteger(3, Integer.MAX_VALUE);
        for (Object2LongMap.Entry<AEKey> entry : grid().getStorageService().getCachedInventory()) {
            if (count <= 0) {
                break;
            }
            if (entry.getKey() instanceof AEItemKey item &&
                    AEUtil.matches(AEUtil.convert(item, entry.getLongValue()), filter)) {
                while (slot < database.size() && database.getStackInSlot(slot) != null &&
                        !database.getStackInSlot(slot).isEmpty()) {
                    slot++;
                }
                if (slot >= database.size()) {
                    break;
                }
                database.setStackInSlot(slot, item.toStack());
                count--;
            }
        }
        return new Object[] { true };
    }

    private IEnergyService energy() {
        return grid().getEnergyService();
    }

    @Callback(doc = "function():number -- Get the average power injection into the network.")
    public Object[] getAvgPowerInjection(Context context, Arguments args) {
        return new Object[] { energy().getAvgPowerInjection() };
    }

    @Callback(doc = "function():number -- Get the average power usage of the network.")
    public Object[] getAvgPowerUsage(Context context, Arguments args) {
        return new Object[] { energy().getAvgPowerUsage() };
    }

    @Callback(doc = "function():number -- Get the idle power usage of the network.")
    public Object[] getIdlePowerUsage(Context context, Arguments args) {
        return new Object[] { energy().getIdlePowerUsage() };
    }

    @Callback(doc = "function():number -- Get the maximum stored power in the network.")
    public Object[] getMaxStoredPower(Context context, Arguments args) {
        return new Object[] { energy().getMaxStoredPower() };
    }

    @Callback(doc = "function():number -- Get the stored power in the network.")
    public Object[] getStoredPower(Context context, Arguments args) {
        return new Object[] { energy().getStoredPower() };
    }
}
