package io.pengudev.opencomputers.server.machine;

import io.pengudev.opencomputers.api.machine.Signal;

/** A signal queued for a machine. */
record MachineSignal(String name, Object[] args) implements Signal {}
