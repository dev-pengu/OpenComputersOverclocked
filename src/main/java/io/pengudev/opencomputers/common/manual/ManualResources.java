package io.pengudev.opencomputers.common.manual;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.OpenComputers;

import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.world.flag.FeatureFlagSet;

import com.google.common.base.Suppliers;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * A resource pack, made in memory, with the manuals' categories and entries, where Patchouli looks for them, and
 * the lang entries for their text. It's always on and hidden from the pack list. Its files are made the first time
 * they're asked for, but not before {@link #ready}: Patchouli reads the pack during the first resource reload, which
 * runs alongside mod loading, and the manuals can only be built once items are registered and other mods have added
 * their content.
 */
public final class ManualResources implements PackResources {

    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    private static final CountDownLatch READY = new CountDownLatch(1);
    private static final long READY_TIMEOUT_SECONDS = 120;
    private static final String PATCHOULI_ROOT = "patchouli_books/";
    private static final String LANG_ROOT = "lang/";

    private final String id;
    private final List<RegisteredManual> manuals;
    private final Supplier<Map<ResourceLocation, byte[]>> files;

    private ManualResources(String id, List<RegisteredManual> manuals) {
        this.id = id;
        this.manuals = List.copyOf(manuals);
        this.files = Suppliers.memoize(this::makeFiles);
    }

    /** The pack, for {@code AddPackFindersEvent} of client resources. */
    public static Pack pack(String modId, List<RegisteredManual> manuals) {
        String id = modId + ":manuals";
        int format = SharedConstants.getCurrentVersion().getPackVersion(PackType.CLIENT_RESOURCES);
        return Pack.create(id, Component.literal("Manuals"), true, packId -> new ManualResources(id, manuals),
                new Pack.Info(Component.literal("In-game manuals"), format, format, FeatureFlagSet.of(), true),
                PackType.CLIENT_RESOURCES, Pack.Position.TOP, false, PackSource.BUILT_IN);
    }

    /** Lets the manuals be built: items are registered, and mods have had their chance to add content. */
    public static void ready() {
        READY.countDown();
    }

    private Map<ResourceLocation, byte[]> makeFiles() {
        Map<ResourceLocation, byte[]> files = new HashMap<>();
        Map<String, JsonObject> lang = new HashMap<>();
        for (RegisteredManual manual : manuals) {
            ManualFiles manualFiles = manual.files();
            manualFiles.assets().forEach((location, json) -> files.put(location, bytes(json)));
            JsonObject translations = lang.computeIfAbsent(manual.id().getNamespace(), namespace -> new JsonObject());
            manualFiles.translations().forEach(translations::addProperty);
        }
        lang.forEach((namespace, json) -> files.put(Constants.resource(namespace, "lang/en_us.json"), bytes(json)));
        return Map.copyOf(files);
    }

    private static byte[] bytes(JsonObject json) {
        return GSON.toJson(json).getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public @Nullable IoSupplier<InputStream> getRootResource(String... elements) {
        return null;
    }

    @Override
    public @Nullable IoSupplier<InputStream> getResource(PackType type, ResourceLocation location) {
        Map<ResourceLocation, byte[]> files = type == PackType.CLIENT_RESOURCES ? filesFor(location.getPath()) : null;
        byte[] bytes = files == null ? null : files.get(location);
        return bytes == null ? null : () -> new ByteArrayInputStream(bytes);
    }

    @Override
    public void listResources(PackType type, String namespace, String path, ResourceOutput output) {
        String prefix = path.endsWith("/") ? path : path + "/";
        Map<ResourceLocation, byte[]> files = type == PackType.CLIENT_RESOURCES ? filesFor(prefix) : null;
        if (files == null) {
            return;
        }
        files.forEach((location, bytes) -> {
            if (location.getNamespace().equals(namespace) && location.getPath().startsWith(prefix)) {
                output.accept(location, () -> new ByteArrayInputStream(bytes));
            }
        });
    }

    /**
     * The files, if the path may be one of them, else null without building anything. Everything asks every pack
     * for its files, starting on the render thread before mod loading is done, so only Patchouli's requests wait
     * for {@link #ready}: Patchouli makes them on a background thread. Lang files are only asked for once mod
     * loading is done, so they're served once ready, and not waited for.
     */
    private @Nullable Map<ResourceLocation, byte[]> filesFor(String path) {
        if (path.startsWith(PATCHOULI_ROOT)) {
            awaitReady();
            return files.get();
        }
        if (path.startsWith(LANG_ROOT) && READY.getCount() == 0) {
            return files.get();
        }
        return null;
    }

    private static void awaitReady() {
        try {
            if (!READY.await(READY_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                OpenComputers.log().warn("Manuals still weren't ready after {}s; building them anyway",
                        READY_TIMEOUT_SECONDS);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public Set<String> getNamespaces(PackType type) {
        return type != PackType.CLIENT_RESOURCES ? Set.of() :
                manuals.stream().map(manual -> manual.id().getNamespace()).collect(Collectors.toSet());
    }

    @Override
    public <T> @Nullable T getMetadataSection(MetadataSectionSerializer<T> serializer) {
        return null;
    }

    @Override
    public String packId() {
        return id;
    }

    @Override
    public boolean isBuiltin() {
        return true;
    }

    @Override
    public void close() {}
}
