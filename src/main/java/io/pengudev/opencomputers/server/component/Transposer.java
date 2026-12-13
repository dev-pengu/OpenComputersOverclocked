package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ComputerConfig;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.util.WorldInventories;

import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraftforge.fluids.capability.IFluidHandler;

import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * The {@code transposer} component: inspects the inventories and tanks around it, and moves items and fluids
 * between them. Sides are the world's directions. As an upgrade, it's only for the computer it's in.
 */
public class Transposer extends WorldInventoryAnalytics implements WorldTankAnalytics, DeviceInfo {

    private static final Map<String, String> DEVICE_INFO = Map.of(
            DeviceAttribute.Class, DeviceClass.Generic,
            DeviceAttribute.Description, "Transposer",
            DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
            DeviceAttribute.Product, "TP4k-iX");

    private final Runnable onTransfer;

    /**
     * @param upgrade    whether it's an upgrade, only visible to its computer
     * @param onTransfer called after each transfer, e.g. for the block's activity lights
     */
    public Transposer(EnvironmentHost host, boolean upgrade, Runnable onTransfer) {
        super(host);
        this.onTransfer = onTransfer;
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network)
                .withComponent("transposer", upgrade ? Visibility.Neighbors : Visibility.Network)
                .withConnector()
                .create());
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return DEVICE_INFO;
    }

    // ----------------------------------------------------------------------- //
    // Transfers

    /** The energy for a transfer; null if there was enough, else the error. */
    private @Nullable Object[] payForTransfer() {
        if (!((Connector) node()).tryChangeBuffer(-ConfigModules.get(PowerConfig.class).transposerCost)) {
            return new Object[] { null, ErrorMessage.NOT_ENOUGH_ENERGY };
        }
        onTransfer.run();
        return null;
    }

    @Callback(doc = "function(sourceSide:number, sinkSide:number[, count:number[, sourceSlot:number[, sinkSlot:number]]]):number -- Transfer some items between two inventories.")
    public Object[] transferItem(Context context, Arguments args) throws Exception {
        Direction sourceSide = checkSide(args, 0);
        Direction sinkSide = checkSide(args, 1);
        int count = args.count() > 2 && args.checkAny(2) != null ? Math.max(0, Math.min(64, args.checkInteger(2))) :
                64;
        Object[] error = payForTransfer();
        if (error != null) {
            return error;
        }
        Level level = level();
        WorldInventories.Source source = WorldInventories.inventoryAt(level, position().relative(sourceSide),
                sourceSide.getOpposite());
        WorldInventories.Source sink = WorldInventories.inventoryAt(level, position().relative(sinkSide),
                sinkSide.getOpposite());
        if (args.count() > 3) {
            if (source == null || sink == null) {
                throw new IllegalArgumentException(ErrorMessage.NO_INVENTORY);
            }
            int sourceSlot = checkSlot(source.inventory(), args, 3);
            int sinkSlot = args.count() > 4 && args.checkAny(4) != null ? checkSlot(sink.inventory(), args, 4) : -1;
            return new Object[] { WorldInventories.transfer(source.inventory(), sourceSlot, sink.inventory(),
                    sinkSlot, count) };
        }
        if (source == null || sink == null) {
            return NO_INVENTORY;
        }
        return new Object[] { WorldInventories.transfer(source.inventory(), sink.inventory(), count) };
    }

    /** Note that the source tank is a 0-based index, unlike other tank arguments, as in the original. */
    @Callback(doc = "function(sourceSide:number, sinkSide:number[, count:number [, sourceTank:number]]):boolean, number -- Transfer some fluid between two tanks. Returns operation result and filled amount")
    public Object[] transferFluid(Context context, Arguments args) throws Exception {
        Direction sourceSide = checkSide(args, 0);
        Direction sinkSide = checkSide(args, 1);
        int count = args.count() > 2 && args.checkAny(2) != null ? Math.max(0, args.checkInteger(2)) : 1000;
        int sourceTank = args.optInteger(3, -1);
        Object[] error = payForTransfer();
        if (error != null) {
            return error;
        }
        Level level = level();
        IFluidHandler source = WorldInventories.fluidHandlerAt(level, position().relative(sourceSide),
                sourceSide.getOpposite());
        IFluidHandler sink = WorldInventories.fluidHandlerAt(level, position().relative(sinkSide),
                sinkSide.getOpposite());
        int moved = source == null || sink == null ? 0 :
                WorldInventories.transferFluid(source, sink, count, sourceTank);
        if (moved > 0) {
            context.pause(moved / (double) ConfigModules.get(ComputerConfig.class).transposerFluidTransferRate);
        }
        return new Object[] { moved > 0, moved };
    }
}
