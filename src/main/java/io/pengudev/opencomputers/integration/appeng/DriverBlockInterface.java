package io.pengudev.opencomputers.integration.appeng;

import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.api.prefab.DriverSidedBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

import appeng.helpers.InterfaceLogicHost;
import appeng.helpers.externalstorage.GenericStackInv;

/**
 * ME interface blocks (AE2's and ExtendedAE's): their network, and the config of what they keep in stock. Crafting
 * with patterns is the pattern providers' (see {@link DriverBlockPatternProvider}).
 */
public final class DriverBlockInterface extends DriverSidedBlockEntity {

    @Override
    public Class<?> getBlockEntityClass() {
        return InterfaceLogicHost.class;
    }

    @Override
    public ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        return new Environment(level, pos);
    }

    public static final class Environment extends NetworkControl {

        public Environment(Level level, BlockPos pos) {
            super(level, pos, "me_interface");
        }

        @Override
        public int priority() {
            return 5;
        }

        private GenericStackInv config() {
            if (!(level.getBlockEntity(target) instanceof InterfaceLogicHost host)) {
                throw new IllegalStateException("no interface");
            }
            return host.getConfig();
        }

        @Callback(doc = "function([slot:number]):table -- Get the configuration of the interface.")
        public Object[] getInterfaceConfiguration(Context context, Arguments args) {
            return AEUtil.getConfig(config(), args, 0);
        }

        @Callback(doc = "function([slot:number][, database:address, entry:number[, size:number]]):boolean -- Configure the interface.")
        public Object[] setInterfaceConfiguration(Context context, Arguments args) {
            Object[] result = AEUtil.setConfig(node(), config(), args, 0);
            context.pause(0.5);
            return result;
        }
    }
}
