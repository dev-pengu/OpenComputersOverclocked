package io.pengudev.opencomputers.integration.patchouli;

import io.pengudev.opencomputers.api.manual.ManualLocation;
import io.pengudev.opencomputers.common.facade.Facades;
import io.pengudev.opencomputers.common.manual.RegisteredManual;
import io.pengudev.opencomputers.common.recipe.RecipeSet;
import io.pengudev.opencomputers.integration.ModIntegration;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import vazkii.patchouli.api.PatchouliAPI;
import vazkii.patchouli.client.book.ClientBookRegistry;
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

    public static void setIntegrationFlags() {
        ModIntegration.initManualFlags(i -> PatchouliAPI.get().setConfigFlag(i.getManualFlag(), i.isEnabled()));
        PatchouliAPI.get().setConfigFlag(Facades.AE2_MANUAL_FLAG, Facades.ae2Replaces());
    }

    public static void open(ServerPlayer player, ResourceLocation book) {
        PatchouliAPI.get().openBookGUI(player, book);
    }

    public static void open(ServerPlayer player, ManualLocation location) {
        PatchouliAPI.get().openBookEntry(player, location.book(), location.entry(), location.page());
    }

    /**
     * Sets the manual's flags for the recipe set (see {@link RecipeSet#manualFlag}) and, if books are loaded (in a
     * world) and the flags changed, reloads them so pages depending on them show or hide. Client only.
     */
    public static void setRecipeFlags(RecipeSet active) {
        boolean changed = false;
        for (RecipeSet set : RecipeSet.values()) {
            boolean value = active.includes(set);
            changed |= PatchouliAPI.get().getConfigFlag(set.manualFlag()) != value;
            PatchouliAPI.get().setConfigFlag(set.manualFlag(), value);
        }
        // Patchouli has no API for reloading books.
        if (changed && Minecraft.getInstance().level != null) {
            ClientBookRegistry.INSTANCE.reload();
        }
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
