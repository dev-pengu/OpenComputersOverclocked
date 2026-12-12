package io.pengudev.opencomputers.util;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.internal.Database;
import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.api.network.Node;

/** Finds database components by address, for the components that use them, like geolyzers. */
public final class DatabaseAccess {

    private DatabaseAccess() {}

    public static Database database(Node node, String address) {
        Node other = node.network() == null ? null : node.network().node(address);
        if (!(other instanceof Component component) || !component.canBeReachedFrom(node)) {
            throw new IllegalArgumentException(ErrorMessage.NO_SUCH_COMPONENT);
        }
        if (!(component.host() instanceof Database database)) {
            throw new IllegalArgumentException(ErrorMessage.NOT_A_DATABASE);
        }
        return database;
    }
}
