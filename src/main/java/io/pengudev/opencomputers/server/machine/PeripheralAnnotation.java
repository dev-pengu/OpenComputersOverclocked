package io.pengudev.opencomputers.server.machine;

import io.pengudev.opencomputers.api.machine.Callback;

import java.lang.annotation.Annotation;

/**
 * Synthetic {@link Callback} annotation for methods exposed through a
 * {@link io.pengudev.opencomputers.api.network.ManagedPeripheral}, which have no annotated Java method.
 */
@SuppressWarnings("ClassExplicitlyAnnotation")
public final class PeripheralAnnotation implements Callback {

    private final String name;

    public PeripheralAnnotation(String name) {
        this.name = name;
    }

    @Override
    public String value() {
        return name;
    }

    @Override
    public boolean direct() {
        return true;
    }

    @Override
    public int limit() {
        return 100;
    }

    @Override
    public String doc() {
        return "";
    }

    @Override
    public boolean getter() {
        return false;
    }

    @Override
    public boolean setter() {
        return false;
    }

    @Override
    public Class<? extends Annotation> annotationType() {
        return Callback.class;
    }
}
