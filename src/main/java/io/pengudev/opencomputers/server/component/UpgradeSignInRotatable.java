package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.api.internal.Rotatable;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

/** A sign I/O upgrade in a device that faces somewhere, like a tablet: the sign in front of it. */
public class UpgradeSignInRotatable extends UpgradeSign {

    private final Rotatable rotatable;

    public <T extends EnvironmentHost & Rotatable> UpgradeSignInRotatable(T host) {
        super(host);
        this.rotatable = host;
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network)
                .withComponent("sign", Visibility.Neighbors)
                .withConnector()
                .create());
    }

    @Callback(doc = "function():string -- Get the text on the sign in front of the host.")
    public Object[] getValue(Context context, Arguments args) {
        return getValue(findSign(rotatable.facing()));
    }

    @Callback(doc = "function(value:string):string -- Set the text on the sign in front of the host.")
    public Object[] setValue(Context context, Arguments args) {
        return setValue(findSign(rotatable.facing()), args.checkString(0));
    }
}
