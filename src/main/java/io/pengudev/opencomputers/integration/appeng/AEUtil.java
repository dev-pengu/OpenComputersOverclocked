package io.pengudev.opencomputers.integration.appeng;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.internal.Database;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.server.driver.DriverRegistry;
import io.pengudev.opencomputers.util.DatabaseAccess;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import appeng.api.networking.GridHelper;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IInWorldGridNodeHost;
import appeng.api.parts.IPart;
import appeng.api.parts.IPartHost;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.helpers.externalstorage.GenericStackInv;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/** Shared parts of the AE2 drivers: finding grids and parts, converting AE2's stacks, config slots. */
public final class AEUtil {

    private AEUtil() {}

    static IGrid grid(Level level, BlockPos pos) {
        IGridNode node = node(level, pos);
        IGrid grid = node == null ? null : node.getGrid();
        if (grid == null) {
            throw new IllegalStateException(ErrorMessage.NOT_CONNECTED_TO_NETWORK);
        }
        return grid;
    }

    static @Nullable IGridNode node(Level level, BlockPos pos) {
        if (!level.isLoaded(pos)) {
            return null;
        }
        IInWorldGridNodeHost host = GridHelper.getNodeHost(level, pos);
        if (host == null) {
            return null;
        }
        IGridNode node = host.getGridNode(null);
        for (Direction side : Direction.values()) {
            if (node == null) {
                node = host.getGridNode(side);
            }
        }
        return node;
    }

    static @Nullable Level level(String dimension) {
        net.minecraft.server.MinecraftServer server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        net.minecraft.resources.ResourceLocation id = net.minecraft.resources.ResourceLocation.tryParse(dimension);
        return server == null || id == null ? null : server.getLevel(net.minecraft.resources.ResourceKey.create(
                net.minecraft.core.registries.Registries.DIMENSION, id));
    }

    public static boolean hasPart(Level level, BlockPos pos, Class<?> type) {
        if (!(level.getBlockEntity(pos) instanceof IPartHost host)) {
            return false;
        }
        for (Direction side : Direction.values()) {
            if (type.isInstance(host.getPart(side))) {
                return true;
            }
        }
        return false;
    }

    public static <T> T checkPart(Level level, BlockPos pos, Arguments args, int index, Class<T> type) {
        Direction side = checkSide(args, index);
        IPart part = level.getBlockEntity(pos) instanceof IPartHost host ? host.getPart(side) : null;
        if (!type.isInstance(part)) {
            throw new IllegalArgumentException(ErrorMessage.NO_MATCHING_PART);
        }
        return type.cast(part);
    }

    public static Direction checkSide(Arguments args, int index) {
        int side = args.checkInteger(index);
        if (side < 0 || side > 5) {
            throw new IllegalArgumentException(ErrorMessage.INVALID_SIDE);
        }
        return Direction.from3DDataValue(side);
    }

    // ----------------------------------------------------------------------- //

    /**
     * An AE2 stack as a table: items and fluids like other item stacks and fluids (with their amount as
     * {@code size} or {@code amount}), anything else (like other mods' chemicals) by name, label and size.
     */
    static Map<Object, Object> convert(AEKey key, long amount) {
        Map<Object, Object> result = new HashMap<>();
        if (key instanceof AEItemKey item) {
            putAll(result, DriverRegistry.INSTANCE.convert(item.toStack()));
            result.put("size", amount);
        } else if (key instanceof AEFluidKey fluid) {
            putAll(result, DriverRegistry.INSTANCE.convert(fluid.toStack((int) Math.min(Integer.MAX_VALUE, amount))));
            result.put("amount", amount);
        } else {
            result.put("name", key.getId().toString());
            result.put("label", key.getDisplayName().getString());
            result.put("size", amount);
        }
        return result;
    }

    static @Nullable Map<Object, Object> convert(@Nullable GenericStack stack) {
        return stack == null ? null : convert(stack.what(), stack.amount());
    }

    private static void putAll(Map<Object, Object> into, @Nullable Object converted) {
        if (converted instanceof Map<?, ?> map) {
            map.forEach(into::put);
        }
    }

    static boolean matches(Map<Object, Object> stack, Map<?, ?> filter) {
        for (Map.Entry<?, ?> entry : filter.entrySet()) {
            Object value = stack.get(entry.getKey() instanceof byte[] bytes ? new String(bytes) : entry.getKey());
            Object expected = entry.getValue() instanceof byte[] bytes ? new String(bytes) : entry.getValue();
            if (value == null) {
                return false;
            }
            if (expected instanceof Number number && value instanceof Number actual) {
                if (number.longValue() != actual.longValue()) {
                    return false;
                }
            } else if (!String.valueOf(expected).equals(String.valueOf(value))) {
                return false;
            }
        }
        return true;
    }

    // ----------------------------------------------------------------------- //

    /** {@code [slot:number]}: a config slot (1-based) at the index, the first if omitted. */
    static int optConfigSlot(GenericStackInv config, Arguments args, int index) {
        if (args.count() <= index || args.isString(index)) {
            return 0;
        }
        int slot = args.checkInteger(index) - 1;
        if (slot < 0 || slot >= config.size()) {
            throw new IllegalArgumentException(ErrorMessage.INVALID_SLOT);
        }
        return slot;
    }

    /** {@code function(...[slot:number]):table}: a config slot's stack. */
    static Object[] getConfig(GenericStackInv config, Arguments args, int index) {
        return new Object[] { convert(config.getStack(optConfigSlot(config, args, index))) };
    }

    /**
     * {@code function(...[slot:number][, database:address, entry:number[, size:number]]):boolean}: sets a config slot
     * to a database entry, or clears it without one.
     */
    static Object[] setConfig(Node node, GenericStackInv config, Arguments args, int index) {
        int slot = optConfigSlot(config, args, index);
        int at = args.count() > index && !args.isString(index) ? index + 1 : index;
        GenericStack stack = null;
        if (args.count() > at) {
            Database database = DatabaseAccess.database(node, args.checkString(at));
            int entry = args.checkInteger(at + 1) - 1;
            if (entry < 0 || entry >= database.size()) {
                throw new IllegalArgumentException(ErrorMessage.INVALID_DATABASE_ENTRY);
            }
            ItemStack item = database.getStackInSlot(entry);
            long size = args.optInteger(at + 2, 1);
            if (item != null && !item.isEmpty() && size > 0) {
                stack = new GenericStack(AEItemKey.of(item), size);
            }
        }
        if (stack != null && !config.isAllowed(stack)) {
            throw new IllegalArgumentException(ErrorMessage.NOT_ALLOWED_IN_SLOT);
        }
        config.setStack(slot, stack);
        return new Object[] { true };
    }
}
