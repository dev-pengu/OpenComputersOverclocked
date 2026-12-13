package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.Direction;

/** A sign I/O upgrade in an adapter: the signs on any of its sides. */
public class UpgradeSignInAdapter extends UpgradeSign {

    public UpgradeSignInAdapter(EnvironmentHost host) {
        super(host);
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network)
                .withComponent("sign", Visibility.Network)
                .withConnector()
                .create());
    }

    private static Direction checkSide(Arguments args) {
        int side = args.checkInteger(0);
        if (side < 0 || side > 5) {
            throw new IllegalArgumentException(ErrorMessage.INVALID_SIDE);
        }
        return Direction.from3DDataValue(side);
    }

    @Callback(doc = "function(side:number):string -- Get the text on the sign on the specified side of the adapter.")
    public Object[] getValue(Context context, Arguments args) {
        return getValue(findSign(checkSide(args)));
    }

    @Callback(doc = "function(side:number, value:string):string -- Set the text on the sign on the specified side of the adapter.")
    public Object[] setValue(Context context, Arguments args) {
        return setValue(findSign(checkSide(args)), args.checkString(1));
    }
}
