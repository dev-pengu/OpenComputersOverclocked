package io.pengudev.opencomputers.integration.cofh;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.driver.SidedBlock;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.integration.vanilla.ManagedBlockEntityEnvironment;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

import cofh.lib.api.control.IRedstoneControllable;
import cofh.lib.api.control.IRedstoneControllable.ControlMode;

import java.util.Locale;

/**
 * Redstone control of CoFH blocks (Thermal's machines, dynamos, devices, cells): whether and how they react to
 * redstone. The modes are CoFH's: DISABLED, LOW, HIGH, and the threshold ones EQUAL, UNDER, UNDER_INC, OVER,
 * OVER_INC.
 */
public final class DriverRedstoneControl implements SidedBlock {

    @Override
    public boolean worksWith(Level level, BlockPos pos, Direction side) {
        return level.getBlockEntity(pos) instanceof IRedstoneControllable control && control.isControllable();
    }

    @Override
    public ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        return new Environment((IRedstoneControllable) level.getBlockEntity(pos));
    }

    public static final class Environment extends ManagedBlockEntityEnvironment<IRedstoneControllable> {

        public Environment(IRedstoneControllable control) {
            super(control, "redstone_control");
        }

        private static ControlMode mode(Arguments args, int index) {
            if (args.isInteger(index)) {
                int ordinal = args.checkInteger(index);
                if (ordinal < 0 || ordinal >= ControlMode.VALUES.length) {
                    throw new IllegalArgumentException(ErrorMessage.INVALID_CONTROL_SETTING);
                }
                return ControlMode.VALUES[ordinal];
            }
            try {
                return ControlMode.valueOf(args.checkString(index).toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException(ErrorMessage.INVALID_CONTROL_SETTING);
            }
        }

        @Callback(doc = "function():boolean -- Returns whether the control is disabled.")
        public Object[] getControlDisable(Context context, Arguments args) {
            return new Object[] { target.getMode() == ControlMode.DISABLED };
        }

        @Callback(doc = "function():number -- Returns the control setting.")
        public Object[] getControlSetting(Context context, Arguments args) {
            return new Object[] { target.getMode().ordinal() };
        }

        @Callback(doc = "function():string -- Returns the name of the control setting.")
        public Object[] getControlSettingName(Context context, Arguments args) {
            return new Object[] { target.getMode().name() };
        }

        @Callback(doc = "function(setting:number):string -- Returns the name of the given control setting.")
        public Object[] getControlName(Context context, Arguments args) {
            return new Object[] { mode(args, 0).name() };
        }

        @Callback(doc = "function():boolean -- Returns whether the block is powered by redstone.")
        public Object[] isPowered(Context context, Arguments args) {
            return new Object[] { target.getPower() > 0 };
        }

        @Callback(doc = "function():number -- Returns the redstone power the block gets.")
        public Object[] getRedstonePower(Context context, Arguments args) {
            return new Object[] { target.getPower() };
        }

        @Callback(doc = "function():number -- Returns the threshold of the threshold settings (EQUAL, UNDER, OVER...).")
        public Object[] getThreshold(Context context, Arguments args) {
            return new Object[] { target.getThreshold() };
        }

        @Callback(doc = "function():boolean -- Disables the control.")
        public Object[] setControlDisable(Context context, Arguments args) {
            target.setControl(target.getThreshold(), ControlMode.DISABLED);
            return new Object[] { true };
        }

        @Callback(doc = "function(setting:number or string[, threshold:number]):boolean -- Sets the control setting, by number or name, and optionally the threshold (0 to 15).")
        public Object[] setControlSetting(Context context, Arguments args) {
            ControlMode mode = mode(args, 0);
            int threshold = args.optInteger(1, target.getThreshold());
            if (threshold < 0 || threshold > 15) {
                throw new IllegalArgumentException(ErrorMessage.INVALID_THRESHOLD);
            }
            target.setControl(threshold, mode);
            return new Object[] { true };
        }
    }
}
