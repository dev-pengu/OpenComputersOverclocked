package io.pengudev.opencomputers.integration.mekanism;

import io.pengudev.opencomputers.api.driver.NamedBlock;
import io.pengudev.opencomputers.api.driver.SidedBlock;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.machine.LimitReachedException;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.api.network.ManagedPeripheral;
import io.pengudev.opencomputers.integration.vanilla.ManagedBlockEntityEnvironment;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraftforge.server.ServerLifecycleHooks;

import mekanism.common.block.attribute.Attribute;
import mekanism.common.block.attribute.Attributes.AttributeComputerIntegration;
import mekanism.common.integration.computer.BoundMethodHolder;
import mekanism.common.integration.computer.ComputerEnergyHelper;
import mekanism.common.integration.computer.ComputerException;
import mekanism.common.integration.computer.FactoryRegistry;
import mekanism.common.integration.computer.IComputerTile;
import mekanism.common.lib.multiblock.MultiblockData;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.prefab.TileEntityMultiblock;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * Mekanism's machines, multiblock ports and transmitters: their computer methods, as Mekanism exposes them to
 * ComputerCraft (and OpenComputers 2), plus its energy helper methods. The component is named after Mekanism's
 * peripheral type in snake case, e.g. {@code induction_port}.
 */
public final class DriverComputerTile implements SidedBlock {

    @Override
    public boolean worksWith(Level level, BlockPos pos, Direction side) {
        return level.getBlockEntity(pos) instanceof IComputerTile tile && !name(tile).isEmpty();
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        return level.getBlockEntity(pos) instanceof IComputerTile tile ? new Environment(tile) : null;
    }

    /**
     * Mekanism's name for the tile, empty if it has no computer methods. Without ComputerCraft Mekanism turns its
     * computer support off, so for its machines the support is checked like it does, by the block's attribute.
     */
    static String name(IComputerTile tile) {
        if (tile instanceof TileEntityMekanism machine && !machine.hasComputerSupport()) {
            AttributeComputerIntegration integration = Attribute.has(machine.getBlockType(),
                    AttributeComputerIntegration.class) ?
                            Attribute.get(machine.getBlockState(), AttributeComputerIntegration.class) : null;
            return integration == null ? "" : integration.name();
        }
        return tile.getComputerName();
    }

    static String snakeCase(String name) {
        return name.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase(Locale.ROOT);
    }

    public static final class Environment extends ManagedBlockEntityEnvironment<IComputerTile>
                                          implements ManagedPeripheral, NamedBlock {

        private final String name;
        private @Nullable Methods methods;
        private @Nullable Object methodsKey;

        public Environment(IComputerTile tile) {
            super(tile, snakeCase(name(tile)));
            this.name = snakeCase(name(tile));
        }

        @Override
        public String preferredName() {
            return name;
        }

        @Override
        public int priority() {
            // Over the generic inventory, fluid and energy drivers matching the same block.
            return 1;
        }

        /**
         * What the methods depend on: a multiblock port has the multiblock's only while it's formed, and the
         * multiblock's data object is new each time it forms.
         */
        private Object methodsKey() {
            if (target instanceof TileEntityMultiblock<?> port && port.exposesMultiblockToComputer()) {
                MultiblockData multiblock = port.getMultiblock();
                return multiblock.isFormed() ? multiblock : Boolean.FALSE;
            }
            return Boolean.TRUE;
        }

        private synchronized Methods bound() {
            Object key = methodsKey();
            if (methods == null || key != methodsKey) {
                Methods bound = new Methods();
                FactoryRegistry.bindTo(bound, null, ComputerEnergyHelper.class);
                target.getComputerMethods(bound);
                methods = bound;
                methodsKey = key;
            }
            return methods;
        }

        @Override
        public String[] methods() {
            return bound().names();
        }

        @Override
        public Object[] invoke(String method, Context context, Arguments args) throws Exception {
            List<BoundMethodHolder.BoundMethodData<?>> overloads = bound().overloads(method);
            if (overloads.isEmpty()) {
                throw new NoSuchMethodException(method);
            }
            BoundMethodHolder.BoundMethodData<?> overload = overloads.stream()
                    .filter(candidate -> candidate.argumentNames().length == args.count()).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(String.format(Locale.ROOT,
                            "expected %s arguments, got %d", overloads.stream()
                                    .map(candidate -> String.valueOf(candidate.argumentNames().length))
                                    .distinct().reduce((a, b) -> a + " or " + b).orElse("?"),
                            args.count())));
            if (!overload.threadSafe()) {
                // Run it on the server thread: OC calls methods again from there after this.
                MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
                if (server == null || !server.isSameThread()) {
                    throw new LimitReachedException();
                }
            }
            Object result;
            try {
                result = overload.call(new OCComputerHelper(args));
            } catch (ComputerException e) {
                throw new IllegalStateException(e.getMessage(), e);
            }
            return result == null ? new Object[0] : new Object[] { result };
        }
    }

    /** The bound methods of a tile. */
    private static final class Methods extends BoundMethodHolder {

        String[] names() {
            return methods.keySet().stream().sorted().toArray(String[]::new);
        }

        List<BoundMethodData<?>> overloads(String name) {
            return methods.get(name);
        }
    }
}
