package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.common.redstone.WirelessRedstone;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ComputerConfig;

/**
 * The wireless methods of tier two redstone cards' {@code redstone} components, with a mod providing
 * {@link WirelessRedstone wireless redstone}: on/off signals on a numbered frequency. Input changes are signaled as
 * {@code redstone_changed} on side 6, from 0 to 1 or back.
 */
public interface WirelessRedstoneCallbacks {

    WirelessRedstoneState wireless();

    @Callback(direct = true, doc = "function():boolean -- Get the wireless redstone input.")
    default Object[] getWirelessInput(Context context, Arguments args) {
        return new Object[] { wireless().input() };
    }

    @Callback(direct = true, doc = "function():boolean -- Get the wireless redstone output.")
    default Object[] getWirelessOutput(Context context, Arguments args) {
        return new Object[] { wireless().output() };
    }

    @Callback(doc = "function(value:boolean):boolean -- Set the wireless redstone output.")
    default Object[] setWirelessOutput(Context context, Arguments args) {
        boolean old = wireless().output();
        if (wireless().setOutput(args.checkBoolean(0))) {
            double delay = ConfigModules.get(ComputerConfig.class).redstoneDelay;
            if (delay > 0) {
                context.pause(delay);
            }
        }
        return new Object[] { old };
    }

    @Callback(direct = true, doc = "function():number -- Get the currently set wireless redstone frequency.")
    default Object[] getWirelessFrequency(Context context, Arguments args) {
        return new Object[] { wireless().frequency() };
    }

    @Callback(doc = "function(frequency:number):number -- Set the wireless redstone frequency to use.")
    default Object[] setWirelessFrequency(Context context, Arguments args) {
        int old = wireless().frequency();
        int frequency = args.checkInteger(0);
        if (!WirelessRedstone.isValidFrequency(frequency)) {
            throw new IllegalArgumentException(ErrorMessage.INVALID_FREQUENCY);
        }
        if (frequency != old) {
            wireless().setFrequency(frequency);
            context.pause(0.5);
        }
        return new Object[] { old };
    }
}
