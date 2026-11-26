package io.pengudev.opencomputers.common.manual;

import io.pengudev.opencomputers.api.manual.ManualContentBuilder;

import net.minecraft.resources.ResourceLocation;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * A manual registered with {@code OCRegistrate#manual}: its definition, content others add to it, and the book and
 * Patchouli files built from them on first use. Content can only be added until then.
 */
public final class RegisteredManual implements Supplier<ManualBook> {

    private final ResourceLocation id;
    private final Consumer<ManualBook.Builder> definition;
    private final List<Consumer<ManualContentBuilder>> contents = new ArrayList<>();
    private volatile @Nullable ManualBook book;
    private volatile @Nullable ManualFiles files;

    public RegisteredManual(ResourceLocation id, Consumer<ManualBook.Builder> definition) {
        this.id = id;
        this.definition = definition;
    }

    public ResourceLocation id() {
        return id;
    }

    /** Adds content, applied after the definition, in the order added; throws once the book is built. */
    public synchronized void addContent(Consumer<ManualContentBuilder> content) {
        if (book != null) {
            throw new IllegalStateException("The " + id + " manual is already built; add content during mod " +
                    "construction or common setup");
        }
        contents.add(content);
    }

    /** The book, built and checked on first use; throws listing its problems if it has any. */
    @Override
    public ManualBook get() {
        ManualBook book = this.book;
        if (book == null) {
            synchronized (this) {
                book = this.book;
                if (book == null) {
                    ManualBook.Builder builder = ManualBook.builder(id);
                    definition.accept(builder);
                    contents.forEach(content -> content.accept(builder));
                    this.book = book = builder.build();
                }
            }
        }
        return book;
    }

    /** The book as Patchouli's files, made on first use. */
    public ManualFiles files() {
        ManualFiles files = this.files;
        if (files == null) {
            synchronized (this) {
                files = this.files;
                if (files == null) {
                    this.files = files = ManualFiles.of(get());
                }
            }
        }
        return files;
    }
}
