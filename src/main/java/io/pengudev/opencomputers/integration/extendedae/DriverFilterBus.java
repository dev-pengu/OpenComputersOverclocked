package io.pengudev.opencomputers.integration.extendedae;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.integration.appeng.AEUtil;
import io.pengudev.opencomputers.integration.appeng.PartEnvironment;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

import com.glodblock.github.extendedae.common.parts.PartModExportBus;
import com.glodblock.github.extendedae.common.parts.PartModStorageBus;
import com.glodblock.github.extendedae.common.parts.PartTagExportBus;
import com.glodblock.github.extendedae.common.parts.PartTagStorageBus;

/**
 * ExtendedAE's tag and mod export and storage buses, which filter by an expression instead of config slots: their
 * expressions. (Its other parts and blocks build on AE2's, so the AE2 drivers cover them.)
 */
public final class DriverFilterBus extends PartEnvironment.Driver {

    public DriverFilterBus() {
        super(Object.class);
    }

    @Override
    public boolean worksWith(Level level, BlockPos pos, Direction side) {
        return AEUtil.hasPart(level, pos, PartTagExportBus.class) ||
                AEUtil.hasPart(level, pos, PartTagStorageBus.class) ||
                AEUtil.hasPart(level, pos, PartModExportBus.class) ||
                AEUtil.hasPart(level, pos, PartModStorageBus.class);
    }

    @Override
    public ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        return new Environment(level, pos);
    }

    public static final class Environment extends PartEnvironment {

        public Environment(Level level, BlockPos pos) {
            super(level, pos, "me_filter_bus", 1);
        }

        @Callback(doc = "function(side:number[, blacklist:boolean]):string -- Get the tag expression of the tag bus on the specified side (the whitelist, or the blacklist).")
        public Object[] getTagFilter(Context context, Arguments args) {
            Object part = part(args, 0, Object.class);
            boolean whitelist = !args.optBoolean(1, false);
            if (part instanceof PartTagExportBus bus) {
                return new Object[] { bus.getTagFilter(whitelist) };
            }
            if (part instanceof PartTagStorageBus bus) {
                return new Object[] { bus.getTagFilter(whitelist) };
            }
            throw new IllegalArgumentException(ErrorMessage.NO_TAG_BUS);
        }

        @Callback(doc = "function(side:number, expression:string[, blacklist:boolean]):boolean -- Set the tag expression of the tag bus on the specified side (the whitelist, or the blacklist).")
        public Object[] setTagFilter(Context context, Arguments args) {
            Object part = part(args, 0, Object.class);
            String expression = args.checkString(1);
            boolean whitelist = !args.optBoolean(2, false);
            if (part instanceof PartTagExportBus bus) {
                bus.setTagFilter(expression, whitelist);
            } else if (part instanceof PartTagStorageBus bus) {
                bus.setTagFilter(expression, whitelist);
            } else {
                throw new IllegalArgumentException(ErrorMessage.NO_TAG_BUS);
            }
            context.pause(0.5);
            return new Object[] { true };
        }

        @Callback(doc = "function(side:number):string -- Get the mod expression of the mod bus on the specified side.")
        public Object[] getModFilter(Context context, Arguments args) {
            Object part = part(args, 0, Object.class);
            if (part instanceof PartModExportBus bus) {
                return new Object[] { bus.getModNameFilter() };
            }
            if (part instanceof PartModStorageBus bus) {
                return new Object[] { bus.getModNameFilter() };
            }
            throw new IllegalArgumentException(ErrorMessage.NO_MOD_BUS);
        }

        @Callback(doc = "function(side:number, expression:string):boolean -- Set the mod expression of the mod bus on the specified side.")
        public Object[] setModFilter(Context context, Arguments args) {
            Object part = part(args, 0, Object.class);
            String expression = args.checkString(1);
            if (part instanceof PartModExportBus bus) {
                bus.setModNameFilter(expression);
            } else if (part instanceof PartModStorageBus bus) {
                bus.setModNameFilter(expression);
            } else {
                throw new IllegalArgumentException(ErrorMessage.NO_MOD_BUS);
            }
            context.pause(0.5);
            return new Object[] { true };
        }
    }
}
