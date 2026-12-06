package io.pengudev.opencomputers.server.machine;

import io.pengudev.opencomputers.api.machine.Architecture;
import io.pengudev.opencomputers.api.machine.Machine;
import io.pengudev.opencomputers.api.machine.MachineHost;
import io.pengudev.opencomputers.api.module.MachineAPI;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Implementation of the machine API module. */
public final class MachineAPIImpl implements MachineAPI {

    public static final MachineAPIImpl INSTANCE = new MachineAPIImpl();

    // Registration order is kept, for deterministic iteration (e.g. the default architecture is the first).
    private final Set<Class<? extends Architecture>> architectures = new LinkedHashSet<>();

    private MachineAPIImpl() {}

    @Override
    public synchronized void add(Class<? extends Architecture> architecture) {
        if (architectures.contains(architecture)) {
            return;
        }
        try {
            architecture.getConstructor(Machine.class);
        } catch (NoSuchMethodException e) {
            throw new IllegalArgumentException("Architecture " + architecture.getName() +
                    " does not have the required constructor taking a Machine.", e);
        }
        architectures.add(architecture);
    }

    @Override
    public synchronized Collection<Class<? extends Architecture>> architectures() {
        return List.copyOf(architectures);
    }

    @Override
    public String getArchitectureName(Class<? extends Architecture> architecture) {
        Architecture.Name name = architecture.getAnnotation(Architecture.Name.class);
        return name != null ? name.value() : architecture.getSimpleName();
    }

    @Override
    public Machine create(MachineHost host) {
        return new MachineImpl(host);
    }
}
