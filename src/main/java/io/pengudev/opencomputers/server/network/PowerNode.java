package io.pengudev.opencomputers.server.network;

/** A node with an energy buffer, i.e. a connector or component connector. */
interface PowerNode {

    PowerBuffer power();
}
