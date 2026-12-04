package io.pengudev.opencomputers.common.apidoc;

import io.pengudev.opencomputers.api.manual.ComponentDocBuilder;
import io.pengudev.opencomputers.server.machine.Callbacks;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The reference documentation of a component: what it is and how to get it, written by hand, and its methods, made
 * from the {@code @Callback}s of the classes providing it. A component name can be provided by several classes, its
 * variants, e.g. tiers of a card or the robot's and the drone's version of an upgrade; methods only some have say
 * which. Text uses the manual's markup; {@code $(l:api:<name>)} links to another component.
 */
public final class ComponentDoc {

    /** A class providing the component, and what to call it when there are several. */
    public record Variant(String label, Class<?> environment) {}

    /** Values (userdata) the component's methods return, with methods of their own. */
    public record Value(String name, String summary, Class<?> type) {

        public List<MethodDoc> methods() {
            return ComponentDoc.methods(List.of(new Variant("", type)));
        }
    }

    /**
     * An error: raised as a Lua error, or a failure returned as {@code <result>, message}.
     *
     * @param method the method causing it, or null for all of them
     * @param result what's returned before the message, e.g. {@code nil}, or null when it's raised
     */
    public record Error(@Nullable String method, String message, @Nullable String result, String when) {

        public boolean raised() {
            return result == null;
        }
    }

    /** A signal the component sends, with its arguments as {@code event.pull} returns them after the name. */
    public record Signal(String name, String arguments, String description) {}

    private final String name;
    private final String group;
    private final String summary;
    private final @Nullable String obtain;
    private final List<Variant> variants;
    private final List<Value> values;
    private final List<Signal> signals;
    private final List<Error> errors;
    private final List<String> guide;
    private final @Nullable String example;
    private volatile @Nullable List<MethodDoc> methods;

    private ComponentDoc(Builder builder) {
        this.name = builder.name;
        this.group = builder.group;
        this.summary = builder.summary;
        this.obtain = builder.obtain;
        this.variants = List.copyOf(builder.variants);
        this.values = List.copyOf(builder.values);
        this.signals = List.copyOf(builder.signals);
        this.errors = List.copyOf(builder.errors);
        this.guide = List.copyOf(builder.guide);
        this.example = builder.example;
    }

    /** The component's name, as {@code component.<name>} has it. */
    public String name() {
        return name;
    }

    public String group() {
        return group;
    }

    public String summary() {
        return summary;
    }

    /** How to get it, besides the items providing it, e.g. for blocks next to an adapter. */
    public @Nullable String obtain() {
        return obtain;
    }

    public List<Variant> variants() {
        return variants;
    }

    public List<Value> values() {
        return values;
    }

    public List<Signal> signals() {
        return signals;
    }

    public List<Error> errors() {
        return errors;
    }

    /** The errors of a method, of the component's or one of its values'. */
    public List<Error> errors(String method) {
        return errors.stream().filter(error -> method.equals(error.method())).toList();
    }

    /** Guide entries about it, {@code "<category>/<entry>"}. */
    public List<String> guide() {
        return guide;
    }

    /** A short Lua program using it. */
    public @Nullable String example() {
        return example;
    }

    /** Its methods, by name, from all its variants. */
    public List<MethodDoc> methods() {
        List<MethodDoc> methods = this.methods;
        if (methods == null) {
            this.methods = methods = methods(variants);
        }
        return methods;
    }

    private static List<MethodDoc> methods(List<Variant> variants) {
        Map<String, MethodDoc> found = new LinkedHashMap<>();
        Map<String, List<String>> having = new LinkedHashMap<>();
        for (Variant variant : variants) {
            Callbacks.fromClass(variant.environment()).forEach((name, callback) -> {
                found.putIfAbsent(name, MethodDoc.of(name, callback.annotation()));
                List<String> labels = having.computeIfAbsent(name, n -> new ArrayList<>());
                if (!labels.contains(variant.label())) {
                    labels.add(variant.label());
                }
            });
        }
        long labelled = variants.stream().map(Variant::label).distinct().count();
        List<MethodDoc> methods = new ArrayList<>();
        found.forEach((name, method) -> {
            List<String> labels = having.get(name);
            methods.add(labels.size() < labelled ? method.withVariants(labels) : method);
        });
        methods.sort(Comparator.comparing(MethodDoc::name, String.CASE_INSENSITIVE_ORDER));
        return List.copyOf(methods);
    }

    // ----------------------------------------------------------------------- //

    public static final class Builder implements ComponentDocBuilder {

        private final String group;
        private final String name;
        private final List<Variant> variants = new ArrayList<>();
        private final List<Value> values = new ArrayList<>();
        private final List<Signal> signals = new ArrayList<>();
        private final List<Error> errors = new ArrayList<>();
        private final List<String> guide = new ArrayList<>();
        private String summary = "";
        private @Nullable String obtain;
        private @Nullable String example;

        Builder(String group, String name) {
            this.group = group;
            this.name = name;
        }

        @Override
        public Builder summary(String summary) {
            this.summary = summary;
            return this;
        }

        @Override
        public Builder obtain(String obtain) {
            this.obtain = obtain;
            return this;
        }

        /** A class providing it; the only one, or one of several labelled ones. */
        @Override
        public Builder from(Class<?> environment) {
            return from("", environment);
        }

        @Override
        public Builder from(String label, Class<?> environment) {
            variants.add(new Variant(label, environment));
            return this;
        }

        @Override
        public Builder value(String name, String summary, Class<?> type) {
            values.add(new Value(name, summary, type));
            return this;
        }

        @Override
        public Builder signal(String name, String arguments, String description) {
            signals.add(new Signal(name, arguments, description));
            return this;
        }

        @Override
        public Builder raises(@Nullable String method, String message, String when) {
            errors.add(new Error(method, message, null, when));
            return this;
        }

        @Override
        public Builder fails(@Nullable String method, String message, String when) {
            return failsWith(method, "nil", message, when);
        }

        @Override
        public Builder failsWith(@Nullable String method, String result, String message, String when) {
            errors.add(new Error(method, message, result, when));
            return this;
        }

        @Override
        public Builder guide(String... entries) {
            guide.addAll(List.of(entries));
            return this;
        }

        @Override
        public Builder example(String example) {
            this.example = example;
            return this;
        }

        ComponentDoc build() {
            return new ComponentDoc(this);
        }
    }
}
