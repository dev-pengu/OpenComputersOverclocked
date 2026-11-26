package io.pengudev.opencomputers.integration.patchouli;

import io.pengudev.opencomputers.api.manual.ManualLocation;
import io.pengudev.opencomputers.common.manual.RegisteredManual;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import vazkii.patchouli.api.PatchouliAPI;
import vazkii.patchouli.common.book.BookRegistry;
import vazkii.patchouli.xplat.IXplatAbstractions;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

public final class PatchouliIntegration {

    private PatchouliIntegration() {}

    /**
     * Adds a manual's book to Patchouli, as if its {@code book.json} were in the mod's files. Patchouli has no API for
     * this, so it goes through its book registry; the entries come from {@code ManualResources}.
     */
    public static void load(RegisteredManual manual) {
        byte[] json = manual.files().book().toString().getBytes(StandardCharsets.UTF_8);
        BookRegistry.INSTANCE.loadBook(IXplatAbstractions.INSTANCE.getModContainer(manual.id().getNamespace()),
                manual.id(), new ByteArrayInputStream(json), false);
    }

    public static void open(ServerPlayer player, ResourceLocation book) {
        PatchouliAPI.get().openBookGUI(player, book);
    }

    public static void open(ServerPlayer player, ManualLocation location) {
        PatchouliAPI.get().openBookEntry(player, location.book(), location.entry(), location.page());
    }

    /** Opens a book on the client, for the local player. */
    public static void openClient(ResourceLocation book) {
        PatchouliAPI.get().openBookGUI(book);
    }

    /** Opens a book at a location on the client, for the local player. */
    public static void openClient(ManualLocation location) {
        PatchouliAPI.get().openBookEntry(location.book(), location.entry(), location.page());
    }
}
